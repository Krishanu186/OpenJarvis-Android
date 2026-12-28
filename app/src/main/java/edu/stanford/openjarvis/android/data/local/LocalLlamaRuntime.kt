package edu.stanford.openjarvis.android.data.local

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

interface TokenCallback {
    fun onToken(token: String)
}

/**
 * Thread-safe Kotlin bridge to the embedded llama.cpp ARM64 JNI library (`libopenjarvis_llama.so`).
 * Also supports connecting to an optional Termux `llama-server` on `http://127.0.0.1:8080`.
 * Never silently falls back to cloud AI on failure.
 */
class LocalLlamaRuntime {

    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    val isNativeAvailable: Boolean
    val nativeLoadMessage: String

    init {
        var loaded = false
        var msg = ""
        try {
            System.loadLibrary("openjarvis_llama")
            nativeInit()
            loaded = true
            msg = "Embedded llama.cpp runtime ready (${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"})"
        } catch (e: UnsatisfiedLinkError) {
            msg = "Embedded libopenjarvis_llama.so is not bundled in this build (${e.message ?: "missing native lib"}). Use the GitHub Actions ARM64 build or connect to Termux llama-server."
        } catch (e: Throwable) {
            msg = "Native runtime init failed: ${e.message ?: e::class.java.simpleName}"
        }
        isNativeAvailable = loaded
        nativeLoadMessage = msg
    }

    private external fun nativeInit()
    private external fun nativeLoadModel(path: String, nCtx: Int, nThreads: Int): Boolean
    private external fun nativeUnloadModel()
    private external fun nativeStop()
    private external fun nativeIsLoaded(): Boolean
    private external fun nativeSystemInfo(): String
    private external fun nativeLastError(): String
    private external fun nativeGenerate(
        prompt: String,
        maxTokens: Int,
        temperature: Float,
        callback: TokenCallback,
    ): Int

    fun systemInfo(): String =
        if (isNativeAvailable) runCatching { nativeSystemInfo() }.getOrDefault("llama.cpp CPU")
        else "Unavailable"

    fun isModelLoaded(): Boolean =
        isNativeAvailable && runCatching { nativeIsLoaded() }.getOrDefault(false)

    suspend fun loadModel(file: File, contextSize: Int, threads: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isNativeAvailable) return@withContext Result.failure(IllegalStateException(nativeLoadMessage))
            if (!file.exists()) return@withContext Result.failure(IOException("Model file not found: ${file.absolutePath}"))
            mutex.withLock {
                val ok = nativeLoadModel(file.absolutePath, contextSize, threads)
                if (ok) Result.success(Unit)
                else Result.failure(IOException(nativeLastError().ifBlank { "Failed to load model into llama.cpp." }))
            }
        }

    suspend fun unloadModel() = withContext(Dispatchers.IO) {
        if (!isNativeAvailable) return@withContext
        nativeStop()
        mutex.withLock {
            nativeUnloadModel()
        }
    }

    fun stopGeneration() {
        if (isNativeAvailable) runCatching { nativeStop() }
    }

    /**
     * Streams tokens from the loaded on-device llama.cpp model using Qwen2.5 ChatML formatting.
     */
    fun generateChatStream(
        messages: List<Pair<String, String>>,
        maxTokens: Int = 512,
        temperature: Float = 0.7f,
    ): Flow<String> = callbackFlow {
        if (!isNativeAvailable) {
            close(IllegalStateException(nativeLoadMessage))
            return@callbackFlow
        }
        if (!isModelLoaded()) {
            close(IllegalStateException("No local model is loaded. Go to Local AI and tap Load Model first."))
            return@callbackFlow
        }

        val prompt = formatQwenChatMl(messages)
        val job = launch(Dispatchers.IO) {
            mutex.withLock {
                val rc = nativeGenerate(
                    prompt = prompt,
                    maxTokens = maxTokens,
                    temperature = temperature,
                    callback = object : TokenCallback {
                        override fun onToken(token: String) {
                            trySend(token)
                        }
                    },
                )
                if (rc < 0) {
                    close(IOException(nativeLastError().ifBlank { "Local inference error (code $rc)" }))
                } else {
                    close()
                }
            }
        }

        awaitClose {
            nativeStop()
            job.cancel()
        }
    }

    // ── Optional Termux `llama-server` loopback bridge ────────────────────

    suspend fun checkTermuxServerHealth(baseUrl: String): Boolean = withContext(Dispatchers.IO) {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isBlank()) return@withContext false
        runCatching {
            val req = Request.Builder().url("$clean/health").get().build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrElse {
            runCatching {
                val req = Request.Builder().url("$clean/v1/models").get().build()
                httpClient.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
        }
    }

    fun streamTermuxServer(
        baseUrl: String,
        messages: List<Pair<String, String>>,
        maxTokens: Int = 512,
        temperature: Float = 0.7f,
    ): Flow<String> = flow {
        val clean = baseUrl.trim().trimEnd('/')
        val body = buildJsonObject {
            put("stream", true)
            put("temperature", temperature.toDouble())
            put("max_tokens", maxTokens)
            put("messages", JsonArray(messages.map { (role, content) ->
                buildJsonObject {
                    put("role", role)
                    put("content", content)
                }
            }))
        }.toString()
        val req = Request.Builder()
            .url("$clean/v1/chat/completions")
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("Termux llama-server HTTP ${resp.code}")
            val stream = resp.body?.byteStream() ?: throw IOException("Empty stream from Termux llama-server")
            val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
            while (true) {
                val line = reader.readLine() ?: break
                if (!line.startsWith("data: ")) continue
                val data = line.removePrefix("data: ")
                if (data == "[DONE]") break
                val delta = runCatching {
                    val obj = json.parseToJsonElement(data).jsonObject
                    ((obj["choices"]?.jsonArray?.firstOrNull() as? JsonObject)
                        ?.get("delta") as? JsonObject)
                        ?.get("content")?.jsonPrimitive?.content
                }.getOrNull()
                if (!delta.isNullOrEmpty()) emit(delta)
            }
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        fun formatQwenChatMl(messages: List<Pair<String, String>>): String = buildString {
            if (messages.none { it.first == "system" }) {
                append("<|im_start|>system\nYou are OpenJarvis, a helpful private AI assistant running offline on the user's Android device.<|im_end|>\n")
            }
            for ((role, content) in messages) {
                append("<|im_start|>").append(role).append('\n').append(content).append("<|im_end|>\n")
            }
            append("<|im_start|>assistant\n")
        }
    }
}

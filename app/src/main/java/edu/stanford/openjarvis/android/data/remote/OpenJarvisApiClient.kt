package edu.stanford.openjarvis.android.data.remote

import edu.stanford.openjarvis.android.data.model.AgentEvent
import edu.stanford.openjarvis.android.data.model.AgentMessage
import edu.stanford.openjarvis.android.data.model.AgentMessagesResponse
import edu.stanford.openjarvis.android.data.model.AgentTask
import edu.stanford.openjarvis.android.data.model.AgentTasksResponse
import edu.stanford.openjarvis.android.data.model.AgentTemplate
import edu.stanford.openjarvis.android.data.model.AgentTraceDetail
import edu.stanford.openjarvis.android.data.model.AgentTrace
import edu.stanford.openjarvis.android.data.model.AgentTracesResponse
import edu.stanford.openjarvis.android.data.model.AnalyticsIdentity
import edu.stanford.openjarvis.android.data.model.ChannelBinding
import edu.stanford.openjarvis.android.data.model.ChannelBindingsResponse
import edu.stanford.openjarvis.android.data.model.ChatStreamEvent
import edu.stanford.openjarvis.android.data.model.ConnectRequest
import edu.stanford.openjarvis.android.data.model.ConnectResponse
import edu.stanford.openjarvis.android.data.model.ConnectorInfo
import edu.stanford.openjarvis.android.data.model.ConnectorsResponse
import edu.stanford.openjarvis.android.data.model.EnergyData
import edu.stanford.openjarvis.android.data.model.IngestResponse
import edu.stanford.openjarvis.android.data.model.LearningLogEntry
import edu.stanford.openjarvis.android.data.model.LearningLogResponse
import edu.stanford.openjarvis.android.data.model.ManagedAgent
import edu.stanford.openjarvis.android.data.model.ManagedAgentsResponse
import edu.stanford.openjarvis.android.data.model.MemoryConfig
import edu.stanford.openjarvis.android.data.model.MemoryIndexResponse
import edu.stanford.openjarvis.android.data.model.MemorySearchResponse
import edu.stanford.openjarvis.android.data.model.MemorySearchResult
import edu.stanford.openjarvis.android.data.model.MemoryStats
import edu.stanford.openjarvis.android.data.model.ModelInfo
import edu.stanford.openjarvis.android.data.model.ModelsResponse
import edu.stanford.openjarvis.android.data.model.PendingApproval
import edu.stanford.openjarvis.android.data.model.PendingApprovalsResponse
import edu.stanford.openjarvis.android.data.model.RecoverResponse
import edu.stanford.openjarvis.android.data.model.ResearchSource
import edu.stanford.openjarvis.android.data.model.ResearchStreamEvent
import edu.stanford.openjarvis.android.data.model.SavingsData
import edu.stanford.openjarvis.android.data.model.SendBlueHealthResponse
import edu.stanford.openjarvis.android.data.model.SendBlueVerifyResponse
import edu.stanford.openjarvis.android.data.model.ServerInfo
import edu.stanford.openjarvis.android.data.model.SpeechHealth
import edu.stanford.openjarvis.android.data.model.SyncStatus
import edu.stanford.openjarvis.android.data.model.TelemetryStats
import edu.stanford.openjarvis.android.data.model.TemplatesResponse
import edu.stanford.openjarvis.android.data.model.TokenUsage
import edu.stanford.openjarvis.android.data.model.ToolInfo
import edu.stanford.openjarvis.android.data.model.ToolsResponse
import edu.stanford.openjarvis.android.data.model.TraceSummary
import edu.stanford.openjarvis.android.data.model.TracesResponse
import edu.stanford.openjarvis.android.data.model.TranscriptionResult
import edu.stanford.openjarvis.android.data.model.TtsHealth
import edu.stanford.openjarvis.android.util.OpenJarvisUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ApiHttpException(val code: Int, message: String) : IOException(message)

class OpenJarvisApiClient(
    private val baseUrlProvider: () -> String,
    private val apiKeyProvider: () -> String,
    private val timeZoneProvider: () -> String,
) {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val streamClient = client.newBuilder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private fun baseUrl(): String = OpenJarvisUtils.normalizeBaseUrl(baseUrlProvider())

    private fun rootBaseUrl(): String = baseUrl().replace(Regex("/v1/?$"), "")

    private fun resolveUrl(path: String, useRootBase: Boolean = false): String {
        val base = if (useRootBase) rootBaseUrl() else baseUrl()
        if (base.isBlank()) throw IOException("Server URL is not configured. Open Settings to set your OpenJarvis API URL.")
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "$base$cleanPath"
    }

    private fun Request.Builder.withAuthAndTimezone(includeTimezone: Boolean = true): Request.Builder {
        val key = apiKeyProvider().trim()
        if (key.isNotEmpty()) {
            header("Authorization", "Bearer $key")
        }
        if (includeTimezone) {
            val tz = OpenJarvisUtils.resolveTimeZone(timeZoneProvider())
            header("X-OpenJarvis-Timezone", tz)
        }
        return this
    }

    private fun extractErrorDetail(body: String, fallback: String): String {
        if (body.isBlank()) return fallback
        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            obj["detail"]?.jsonPrimitive?.content ?: obj["error"]?.jsonPrimitive?.content ?: fallback
        }.getOrDefault(body.take(240))
    }

    private suspend fun executeRaw(request: Request): Pair<Int, String> = withContext(Dispatchers.IO) {
        client.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            resp.code to text
        }
    }

    private suspend inline fun <reified T> getJson(path: String, useRootBase: Boolean = false): T {
        val req = Request.Builder()
            .url(resolveUrl(path, useRootBase))
            .get()
            .withAuthAndTimezone()
            .build()
        val (code, body) = executeRaw(req)
        if (code !in 200..299) {
            throw ApiHttpException(code, extractErrorDetail(body, "HTTP $code"))
        }
        return json.decodeFromString(body)
    }

    private suspend inline fun <reified T> postJson(
        path: String,
        payload: String = "{}",
        useRootBase: Boolean = false,
    ): T {
        val req = Request.Builder()
            .url(resolveUrl(path, useRootBase))
            .post(payload.toRequestBody(jsonMediaType))
            .withAuthAndTimezone()
            .build()
        val (code, body) = executeRaw(req)
        if (code !in 200..299) {
            throw ApiHttpException(code, extractErrorDetail(body, "HTTP $code"))
        }
        return json.decodeFromString(body)
    }

    private suspend fun postEmpty(path: String): Unit = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(resolveUrl(path))
            .post("".toRequestBody(null))
            .withAuthAndTimezone()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val body = resp.body?.string().orEmpty()
                throw ApiHttpException(resp.code, extractErrorDetail(body, "HTTP ${resp.code}"))
            }
        }
    }

    private suspend fun deletePath(path: String): Unit = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(resolveUrl(path))
            .delete()
            .withAuthAndTimezone()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val body = resp.body?.string().orEmpty()
                throw ApiHttpException(resp.code, extractErrorDetail(body, "HTTP ${resp.code}"))
            }
        }
    }

    // ── Health & Info ─────────────────────────────────────────────────────

    suspend fun checkHealth(): Boolean = withContext(Dispatchers.IO) {
        val base = baseUrl()
        if (base.isBlank()) return@withContext false
        val probes = listOf("${rootBaseUrl()}/health", "$base/v1/connectors")
        for (url in probes) {
            val ok = runCatching {
                val req = Request.Builder().url(url).get().withAuthAndTimezone(false).build()
                client.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (ok) return@withContext true
        }
        false
    }

    suspend fun fetchServerInfo(): ServerInfo = getJson("/v1/info")

    suspend fun fetchSavings(): SavingsData = getJson("/v1/savings")

    suspend fun fetchEnergy(): EnergyData = getJson("/v1/telemetry/energy")

    suspend fun fetchTelemetryStats(): TelemetryStats = getJson("/v1/telemetry/stats")

    suspend fun fetchTraces(limit: Int = 50): List<TraceSummary> =
        getJson<TracesResponse>("/v1/traces?limit=$limit").traces

    // ── Models ────────────────────────────────────────────────────────────

    suspend fun fetchModels(): List<ModelInfo> =
        getJson<ModelsResponse>("/v1/models").data

    suspend fun pullModel(modelName: String) {
        val payload = buildJsonObject { put("model", modelName) }.toString()
        val req = Request.Builder()
            .url(resolveUrl("/v1/models/pull"))
            .post(payload.toRequestBody(jsonMediaType))
            .withAuthAndTimezone()
            .build()
        withContext(Dispatchers.IO) {
            streamClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    throw ApiHttpException(resp.code, extractErrorDetail(body, "Pull failed: HTTP ${resp.code}"))
                }
            }
        }
    }

    suspend fun deleteModel(modelName: String) {
        val encoded = URLEncoder.encode(modelName, "UTF-8").replace("+", "%20")
        deletePath("/v1/models/$encoded")
    }

    // ── Chat SSE Streaming ────────────────────────────────────────────────

    fun streamChat(
        model: String,
        messages: List<Pair<String, String>>,
        temperature: Float,
        maxTokens: Int,
    ): Flow<ChatStreamEvent> = flow {
        val bodyJson = buildJsonObject {
            put("model", model)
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
            .url(resolveUrl("/v1/chat/completions"))
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("Accept", "text/event-stream")
            .withAuthAndTimezone()
            .build()

        streamClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                throw ApiHttpException(resp.code, extractErrorDetail(errBody, "Chat request failed: HTTP ${resp.code}"))
            }
            val body = resp.body ?: throw IOException("Empty streaming response")
            val reader = BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8))
            var currentEvent: String? = null
            while (true) {
                val line = reader.readLine() ?: break
                when {
                    line.startsWith("event: ") -> currentEvent = line.removePrefix("event: ").trim()
                    line.startsWith("data: ") -> {
                        val data = line.removePrefix("data: ")
                        if (data == "[DONE]") {
                            emit(ChatStreamEvent.Done)
                            return@flow
                        }
                        val eventName = currentEvent
                        currentEvent = null
                        parseChatSseEvent(eventName, data)?.forEach { emit(it) }
                    }
                    line.isBlank() -> currentEvent = null
                }
            }
            emit(ChatStreamEvent.Done)
        }
    }.flowOn(Dispatchers.IO)

    internal fun parseChatSseEvent(eventName: String?, data: String): List<ChatStreamEvent>? {
        return when (eventName) {
            "agent_turn_start" -> listOf(ChatStreamEvent.AgentTurnStart)
            "inference_start" -> listOf(ChatStreamEvent.InferenceStart)
            "tool_call_start" -> runCatching {
                val obj = json.parseToJsonElement(data).jsonObject
                val tool = obj["tool"]?.jsonPrimitive?.content.orEmpty()
                val argsEl = obj["arguments"]
                val argsStr = when (argsEl) {
                    is JsonPrimitive -> argsEl.content
                    null -> ""
                    else -> argsEl.toString()
                }
                listOf(ChatStreamEvent.ToolCallStart(tool, argsStr))
            }.getOrNull()
            "tool_call_end" -> runCatching {
                val obj = json.parseToJsonElement(data).jsonObject
                listOf(
                    ChatStreamEvent.ToolCallEnd(
                        tool = obj["tool"]?.jsonPrimitive?.content.orEmpty(),
                        success = obj["success"]?.jsonPrimitive?.booleanOrNull ?: false,
                        latency = obj["latency"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                        result = obj["result"]?.jsonPrimitive?.content,
                    )
                )
            }.getOrNull()
            else -> runCatching {
                val obj = json.parseToJsonElement(data).jsonObject
                val out = mutableListOf<ChatStreamEvent>()

                val usageObj = obj["usage"] as? JsonObject
                val telemetryObj = obj["telemetry"] as? JsonObject
                val complexityObj = obj["complexity"] as? JsonObject
                val audioObj = obj["audio"] as? JsonObject

                val usage = usageObj?.let {
                    TokenUsage(
                        promptTokens = it["prompt_tokens"]?.jsonPrimitive?.intOrNull ?: 0,
                        completionTokens = it["completion_tokens"]?.jsonPrimitive?.intOrNull ?: 0,
                        totalTokens = it["total_tokens"]?.jsonPrimitive?.intOrNull ?: 0,
                    )
                }
                val engine = telemetryObj?.get("engine")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                val audioUrl = audioObj?.get("url")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                val complexityScore = complexityObj?.get("score")?.jsonPrimitive?.doubleOrNull
                val complexityTier = complexityObj?.get("tier")?.jsonPrimitive?.content
                val suggestedMaxTokens = complexityObj?.get("suggested_max_tokens")?.jsonPrimitive?.intOrNull

                if (usage != null || engine != null || audioUrl != null || complexityTier != null) {
                    out.add(
                        ChatStreamEvent.Meta(
                            usage = usage,
                            engine = engine,
                            complexityScore = complexityScore,
                            complexityTier = complexityTier,
                            suggestedMaxTokens = suggestedMaxTokens,
                            audioUrl = audioUrl,
                        )
                    )
                }

                val firstChoice = obj["choices"]?.jsonArray?.firstOrNull() as? JsonObject
                val toolProgress = firstChoice?.get("tool_progress")?.jsonPrimitive?.content
                if (!toolProgress.isNullOrBlank()) {
                    out.add(ChatStreamEvent.ToolProgress(toolProgress))
                }
                val delta = (firstChoice?.get("delta") as? JsonObject)
                    ?.get("content")?.jsonPrimitive?.content
                if (!delta.isNullOrEmpty()) {
                    out.add(ChatStreamEvent.ContentDelta(delta))
                }
                val finishReason = firstChoice?.get("finish_reason")?.jsonPrimitive?.content
                if (finishReason == "stop") {
                    out.add(ChatStreamEvent.Done)
                }
                out
            }.getOrNull()
        }
    }

    // ── Deep Research SSE Streaming ───────────────────────────────────────

    fun streamResearch(query: String, model: String?): Flow<ResearchStreamEvent> = flow {
        val bodyJson = buildJsonObject {
            put("query", query)
            if (!model.isNullOrBlank()) put("model", model)
        }.toString()

        val req = Request.Builder()
            .url(resolveUrl("/api/research", useRootBase = true))
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("Accept", "text/event-stream")
            .withAuthAndTimezone()
            .build()

        streamClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                throw ApiHttpException(resp.code, extractErrorDetail(errBody, "Research failed: HTTP ${resp.code}"))
            }
            val body = resp.body ?: throw IOException("Empty research stream")
            val reader = BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8))
            while (true) {
                val line = reader.readLine() ?: break
                if (!line.startsWith("data: ")) continue
                val data = line.removePrefix("data: ")
                if (data == "[DONE]") return@flow
                val ev = parseResearchEvent(data) ?: continue
                emit(ev)
                if (ev is ResearchStreamEvent.Done) return@flow
            }
        }
    }.flowOn(Dispatchers.IO)

    internal fun parseResearchEvent(data: String): ResearchStreamEvent? = runCatching {
        val obj = json.parseToJsonElement(data).jsonObject
        when (obj["type"]?.jsonPrimitive?.content) {
            "search_call" -> {
                val args = obj["arguments"] as? JsonObject
                val timeRangeEl = args?.get("time_range")
                val timeRange = when (timeRangeEl) {
                    is JsonPrimitive -> timeRangeEl.content
                    is JsonObject -> {
                        val s = timeRangeEl["start"]?.jsonPrimitive?.content
                        val e = timeRangeEl["end"]?.jsonPrimitive?.content
                        listOfNotNull(s, e).joinToString(" – ").ifBlank { null }
                    }
                    else -> null
                }
                ResearchStreamEvent.SearchCall(
                    query = args?.get("query")?.jsonPrimitive?.content.orEmpty(),
                    person = args?.get("person")?.jsonPrimitive?.content,
                    timeRange = timeRange,
                )
            }
            "search_result" -> {
                val titles = (obj["top_titles"] as? JsonArray)
                    ?.mapNotNull { runCatching { it.jsonPrimitive.content }.getOrNull() }
                    .orEmpty()
                val sources = (obj["sources"] as? JsonArray)?.mapNotNull { el ->
                    runCatching {
                        val s = el.jsonObject
                        ResearchSource(
                            ref = s["ref"]?.jsonPrimitive?.intOrNull ?: 0,
                            title = s["title"]?.jsonPrimitive?.content,
                            sender = s["sender"]?.jsonPrimitive?.content,
                            date = s["date"]?.jsonPrimitive?.content,
                            url = s["url"]?.jsonPrimitive?.content,
                        )
                    }.getOrNull()
                }.orEmpty()
                ResearchStreamEvent.SearchResult(
                    numHits = obj["num_hits"]?.jsonPrimitive?.intOrNull ?: 0,
                    topTitles = titles,
                    sources = sources,
                )
            }
            "synthesis" -> ResearchStreamEvent.Synthesis(
                text = obj["text"]?.jsonPrimitive?.content.orEmpty(),
            )
            "system_metrics" -> ResearchStreamEvent.SystemMetrics(
                powerW = obj["power_w"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                energyJ = obj["energy_j"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                durationS = obj["duration_s"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            )
            "error" -> ResearchStreamEvent.Error(
                message = obj["message"]?.jsonPrimitive?.content ?: "Research failed",
            )
            "done" -> {
                val u = obj["usage"] as? JsonObject
                ResearchStreamEvent.Done(
                    usage = u?.let {
                        TokenUsage(
                            promptTokens = it["prompt_tokens"]?.jsonPrimitive?.intOrNull ?: 0,
                            completionTokens = it["completion_tokens"]?.jsonPrimitive?.intOrNull ?: 0,
                            totalTokens = it["total_tokens"]?.jsonPrimitive?.intOrNull ?: 0,
                        )
                    },
                )
            }
            else -> null
        }
    }.getOrNull()

    // ── Speech (STT / TTS) ────────────────────────────────────────────────

    suspend fun fetchSpeechHealth(): SpeechHealth = runCatching {
        getJson<SpeechHealth>("/v1/speech/health")
    }.getOrDefault(SpeechHealth(available = false))

    suspend fun fetchTtsHealth(): TtsHealth = runCatching {
        getJson<TtsHealth>("/v1/speech/tts/health")
    }.getOrDefault(TtsHealth(available = false))

    suspend fun transcribeAudio(file: File, filename: String = file.name): TranscriptionResult =
        withContext(Dispatchers.IO) {
            val mediaType = when (filename.substringAfterLast('.', "").lowercase()) {
                "wav" -> "audio/wav"
                "mp3" -> "audio/mpeg"
                "webm" -> "audio/webm"
                else -> "audio/mp4"
            }.toMediaType()

            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", filename, file.asRequestBody(mediaType))
                .build()

            val req = Request.Builder()
                .url(resolveUrl("/v1/speech/transcribe"))
                .post(body)
                .withAuthAndTimezone()
                .build()

            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw ApiHttpException(resp.code, extractErrorDetail(text, "Transcription failed: HTTP ${resp.code}"))
                }
                json.decodeFromString(text)
            }
        }

    suspend fun synthesizeSpeech(text: String, voiceId: String? = null, speed: Double? = null): ByteArray =
        withContext(Dispatchers.IO) {
            val payload = buildJsonObject {
                put("text", text)
                if (!voiceId.isNullOrBlank()) put("voice_id", voiceId)
                if (speed != null) put("speed", speed)
            }.toString()
            val req = Request.Builder()
                .url(resolveUrl("/v1/speech/synthesize"))
                .post(payload.toRequestBody(jsonMediaType))
                .withAuthAndTimezone()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    throw ApiHttpException(resp.code, extractErrorDetail(err, "TTS failed: HTTP ${resp.code}"))
                }
                resp.body?.bytes() ?: throw IOException("Empty audio response")
            }
        }

    // ── Connectors & Uploads ──────────────────────────────────────────────

    suspend fun listConnectors(): List<ConnectorInfo> =
        getJson<ConnectorsResponse>("/v1/connectors").connectors

    suspend fun getConnector(id: String): ConnectorInfo =
        getJson("/v1/connectors/${URLEncoder.encode(id, "UTF-8")}")

    suspend fun connectSource(id: String, request: ConnectRequest): ConnectResponse {
        val payload = json.encodeToString(ConnectRequest.serializer(), request)
        return postJson("/v1/connectors/${URLEncoder.encode(id, "UTF-8")}/connect", payload)
    }

    suspend fun disconnectSourceUntilComplete(
        id: String,
        maxRetries: Int = 10,
        retryDelayMs: Long = 1500L,
    ) {
        val encoded = URLEncoder.encode(id, "UTF-8")
        repeat(maxRetries) { attempt ->
            try {
                postEmpty("/v1/connectors/$encoded/disconnect")
                return
            } catch (e: ApiHttpException) {
                if (e.code != 409 || attempt == maxRetries - 1) throw e
                delay(retryDelayMs)
            }
        }
    }

    suspend fun getSyncStatus(id: String): SyncStatus =
        getJson("/v1/connectors/${URLEncoder.encode(id, "UTF-8")}/sync")

    suspend fun triggerSync(id: String): String {
        val res = postJson<JsonObject>("/v1/connectors/${URLEncoder.encode(id, "UTF-8")}/sync")
        return res["status"]?.jsonPrimitive?.content ?: "started"
    }

    fun connectorOAuthStartUrl(id: String, oauthStartPath: String?): String {
        val path = oauthStartPath ?: "/v1/connectors/${URLEncoder.encode(id, "UTF-8")}/oauth/start"
        return resolveUrl(path)
    }

    suspend fun ingestPastedText(title: String, content: String): IngestResponse {
        val payload = buildJsonObject {
            put("title", title)
            put("content", content)
        }.toString()
        return postJson("/v1/connectors/upload/ingest", payload)
    }

    suspend fun ingestFile(fileName: String, bytes: ByteArray, mimeType: String): IngestResponse =
        withContext(Dispatchers.IO) {
            val media = mimeType.toMediaType()
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("files", fileName, bytes.toRequestBody(media))
                .build()
            val req = Request.Builder()
                .url(resolveUrl("/v1/connectors/upload/ingest/files"))
                .post(body)
                .withAuthAndTimezone()
                .build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw ApiHttpException(resp.code, extractErrorDetail(text, "Upload failed: HTTP ${resp.code}"))
                }
                json.decodeFromString(text)
            }
        }

    // ── Memory ────────────────────────────────────────────────────────────

    suspend fun getMemoryStats(): MemoryStats = getJson("/v1/memory/stats")

    suspend fun getMemoryConfig(): MemoryConfig = getJson("/v1/memory/config")

    suspend fun searchMemory(query: String, topK: Int = 5): List<MemorySearchResult> {
        val payload = buildJsonObject {
            put("query", query)
            put("top_k", topK)
        }.toString()
        return postJson<MemorySearchResponse>("/v1/memory/search", payload).results
    }

    suspend fun storeMemory(content: String) {
        val payload = buildJsonObject { put("content", content) }.toString()
        postJson<JsonObject>("/v1/memory/store", payload)
    }

    suspend fun indexMemoryPath(path: String): MemoryIndexResponse {
        val payload = buildJsonObject { put("path", path) }.toString()
        return postJson("/v1/memory/index", payload)
    }

    // ── Agents Manager ────────────────────────────────────────────────────

    suspend fun fetchManagedAgents(): List<ManagedAgent> =
        getJson<ManagedAgentsResponse>("/v1/managed-agents").agents

    suspend fun fetchManagedAgent(id: String): ManagedAgent =
        getJson("/v1/managed-agents/$id")

    suspend fun fetchTemplates(): List<AgentTemplate> =
        getJson<TemplatesResponse>("/v1/templates").templates

    suspend fun fetchAvailableTools(): List<ToolInfo> =
        getJson<ToolsResponse>("/v1/tools").tools

    suspend fun createManagedAgent(
        name: String,
        agentType: String?,
        templateId: String?,
        config: JsonObject,
    ): ManagedAgent {
        val payload = buildJsonObject {
            put("name", name)
            if (!agentType.isNullOrBlank()) put("agent_type", agentType)
            if (!templateId.isNullOrBlank()) put("template_id", templateId)
            put("config", config)
        }.toString()
        return postJson("/v1/managed-agents", payload)
    }

    suspend fun updateManagedAgent(id: String, name: String? = null, config: JsonObject? = null): ManagedAgent =
        withContext(Dispatchers.IO) {
            val payload = buildJsonObject {
                if (name != null) put("name", name)
                if (config != null) put("config", config)
            }.toString()
            val req = Request.Builder()
                .url(resolveUrl("/v1/managed-agents/$id"))
                .patch(payload.toRequestBody(jsonMediaType))
                .withAuthAndTimezone()
                .build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw ApiHttpException(resp.code, extractErrorDetail(text, "HTTP ${resp.code}"))
                }
                json.decodeFromString(text)
            }
        }

    suspend fun deleteManagedAgent(id: String) = deletePath("/v1/managed-agents/$id")

    suspend fun pauseManagedAgent(id: String) = postEmpty("/v1/managed-agents/$id/pause")

    suspend fun resumeManagedAgent(id: String) = postEmpty("/v1/managed-agents/$id/resume")

    suspend fun runManagedAgent(id: String) = postEmpty("/v1/managed-agents/$id/run")

    suspend fun recoverManagedAgent(id: String): RecoverResponse =
        postJson("/v1/managed-agents/$id/recover")

    suspend fun fetchAgentTasks(id: String): List<AgentTask> =
        getJson<AgentTasksResponse>("/v1/managed-agents/$id/tasks").tasks

    suspend fun createAgentTask(id: String, description: String): AgentTask {
        val payload = buildJsonObject { put("description", description) }.toString()
        return postJson("/v1/managed-agents/$id/tasks", payload)
    }

    suspend fun fetchAgentChannels(id: String): List<ChannelBinding> =
        getJson<ChannelBindingsResponse>("/v1/managed-agents/$id/channels").bindings

    suspend fun bindAgentChannel(id: String, channelType: String, config: JsonObject): ChannelBinding {
        val payload = buildJsonObject {
            put("channel_type", channelType)
            put("config", config)
            put("routing_mode", "dedicated")
        }.toString()
        return postJson("/v1/managed-agents/$id/channels", payload)
    }

    suspend fun unbindAgentChannel(agentId: String, bindingId: String) =
        deletePath("/v1/managed-agents/$agentId/channels/$bindingId")

    suspend fun fetchAgentMessages(id: String): List<AgentMessage> =
        getJson<AgentMessagesResponse>("/v1/managed-agents/$id/messages").messages

    fun streamAgentMessage(agentId: String, content: String, mode: String = "immediate"): Flow<ChatStreamEvent> = flow {
        val payload = buildJsonObject {
            put("content", content)
            put("mode", mode)
            put("stream", true)
        }.toString()
        val req = Request.Builder()
            .url(resolveUrl("/v1/managed-agents/$agentId/messages"))
            .post(payload.toRequestBody(jsonMediaType))
            .header("Accept", "text/event-stream")
            .withAuthAndTimezone()
            .build()
        streamClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                throw ApiHttpException(resp.code, extractErrorDetail(errBody, "Agent message failed: HTTP ${resp.code}"))
            }
            val ct = resp.header("Content-Type").orEmpty()
            val body = resp.body ?: return@use
            if (ct.contains("text/event-stream")) {
                val reader = BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8))
                var currentEvent: String? = null
                while (true) {
                    val line = reader.readLine() ?: break
                    when {
                        line.startsWith("event: ") -> currentEvent = line.removePrefix("event: ").trim()
                        line.startsWith("data: ") -> {
                            val data = line.removePrefix("data: ")
                            if (data == "[DONE]") {
                                emit(ChatStreamEvent.Done)
                                return@flow
                            }
                            val evName = currentEvent
                            currentEvent = null
                            parseChatSseEvent(evName, data)?.forEach { emit(it) }
                        }
                        line.isBlank() -> currentEvent = null
                    }
                }
                emit(ChatStreamEvent.Done)
            } else {
                val text = body.string()
                val msg = runCatching { json.decodeFromString(AgentMessage.serializer(), text) }.getOrNull()
                if (msg != null && msg.content.isNotBlank()) {
                    emit(ChatStreamEvent.ContentDelta(msg.content))
                }
                emit(ChatStreamEvent.Done)
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun fetchLearningLog(agentId: String): List<LearningLogEntry> =
        getJson<LearningLogResponse>("/v1/managed-agents/$agentId/learning").learningLog

    suspend fun triggerLearning(agentId: String) =
        postEmpty("/v1/managed-agents/$agentId/learning/run")

    suspend fun fetchAgentTraces(agentId: String, limit: Int = 20): List<AgentTrace> =
        getJson<AgentTracesResponse>("/v1/managed-agents/$agentId/traces?limit=$limit").traces

    suspend fun fetchAgentTraceDetail(agentId: String, traceId: String): AgentTraceDetail =
        getJson("/v1/managed-agents/$agentId/traces/$traceId")

    suspend fun sendblueVerify(apiKeyId: String, apiSecretKey: String): SendBlueVerifyResponse {
        val payload = buildJsonObject {
            put("api_key_id", apiKeyId)
            put("api_secret_key", apiSecretKey)
        }.toString()
        return postJson("/v1/channels/sendblue/verify", payload)
    }

    suspend fun sendblueHealth(): SendBlueHealthResponse = runCatching {
        getJson<SendBlueHealthResponse>("/v1/channels/sendblue/health")
    }.getOrDefault(SendBlueHealthResponse())

    // ── Agent Events WebSocket ────────────────────────────────────────────

    fun observeAgentEvents(agentId: String): Flow<AgentEvent> = callbackFlow {
        val wsBase = baseUrl()
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
        val url = "$wsBase/v1/agents/events?agent_id=${URLEncoder.encode(agentId, "UTF-8")}"
        val reqBuilder = Request.Builder().url(url)
        val key = apiKeyProvider().trim()
        if (key.isNotEmpty()) {
            val encoded = OpenJarvisUtils.encodeWsApiKeyBase64Url(key)
            reqBuilder.header("Sec-WebSocket-Protocol", "openjarvis.auth.v1, openjarvis.key.b64url.$encoded")
        }
        val socket = streamClient.newWebSocket(
            reqBuilder.build(),
            object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, text: String) {
                    runCatching {
                        json.decodeFromString(AgentEvent.serializer(), text)
                    }.getOrNull()?.let { trySend(it) }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    // Close silently so caller can rely on polling fallback
                    close()
                }
            }
        )
        awaitClose { socket.close(1000, "closed") }
    }

    // ── Approvals ─────────────────────────────────────────────────────────

    suspend fun fetchPendingApprovals(): List<PendingApproval> =
        getJson<PendingApprovalsResponse>("/v1/approvals/pending").actions

    suspend fun approveAction(actionId: String) =
        postEmpty("/v1/approvals/$actionId/approve")

    suspend fun denyAction(actionId: String) =
        postEmpty("/v1/approvals/$actionId/deny")

    // ── Analytics / Opt-In ────────────────────────────────────────────────

    suspend fun fetchAnalyticsIdentity(): AnalyticsIdentity =
        getJson("/api/analytics/identity", useRootBase = true)

    suspend fun saveAnalyticsPreference(enabled: Boolean): AnalyticsIdentity {
        val payload = buildJsonObject { put("enabled", enabled) }.toString()
        return postJson("/api/analytics/preference", payload, useRootBase = true)
    }

    // ── Authenticated Audio Download ──────────────────────────────────────

    suspend fun fetchAuthenticatedBytes(urlPath: String): ByteArray = withContext(Dispatchers.IO) {
        val fullUrl = if (urlPath.startsWith("http://") || urlPath.startsWith("https://")) {
            urlPath
        } else {
            resolveUrl(urlPath, useRootBase = !urlPath.startsWith("/v1/"))
        }
        val req = Request.Builder().url(fullUrl).get().withAuthAndTimezone(false).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw ApiHttpException(resp.code, "Audio load failed: HTTP ${resp.code}")
            resp.body?.bytes() ?: throw IOException("Empty audio bytes")
        }
    }
}

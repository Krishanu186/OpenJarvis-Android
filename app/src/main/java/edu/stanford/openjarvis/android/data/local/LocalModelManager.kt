package edu.stanford.openjarvis.android.data.local

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.OpenableColumns
import edu.stanford.openjarvis.android.data.model.DeviceCapabilities
import edu.stanford.openjarvis.android.data.model.GgufVerificationResult
import edu.stanford.openjarvis.android.data.model.LocalModelSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class DownloadProgress(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedMbps: Double,
)

/**
 * Manages GGUF model download (resumable HTTP Range), SAF import (reuse existing files
 * from Termux/Downloads without re-downloading), binary GGUF header validation, and SHA-256 verification.
 */
class LocalModelManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun modelsDirectory(): File {
        val dir = File(context.getExternalFilesDir("models") ?: File(context.filesDir, "models"), "")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun modelFile(spec: LocalModelSpec): File = File(modelsDirectory(), spec.filename)

    fun partialFile(spec: LocalModelSpec): File = File(modelsDirectory(), "${spec.filename}.part")

    fun inspectDeviceCapabilities(): DeviceCapabilities {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val dir = modelsDirectory()
        val stat = runCatching { StatFs(dir.absolutePath) }.getOrNull()
        val availStorageMb = stat?.let { (it.availableBytes / (1024L * 1024L)) } ?: 0L
        val totalStorageMb = stat?.let { (it.totalBytes / (1024L * 1024L)) } ?: 0L
        val abis = Build.SUPPORTED_ABIS.toList()

        return DeviceCapabilities(
            abis = abis,
            isArm64 = abis.any { it.equals("arm64-v8a", ignoreCase = true) },
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            availableStorageMb = availStorageMb,
            totalStorageMb = totalStorageMb,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            modelDirPath = dir.absolutePath,
        )
    }

    /**
     * Resumable download with HTTP Range header, free-space guard, and live progress callback.
     */
    suspend fun downloadModel(
        spec: LocalModelSpec,
        onProgress: (DownloadProgress) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val caps = inspectDeviceCapabilities()
        val requiredMb = (spec.expectedSizeBytes / (1024L * 1024L)) + 150L
        if (caps.availableStorageMb in 1 until requiredMb) {
            throw IOException("Insufficient storage: need ~${requiredMb} MB free, have ${caps.availableStorageMb} MB.")
        }

        val target = modelFile(spec)
        if (target.exists() && target.length() == spec.expectedSizeBytes) {
            onProgress(DownloadProgress(target.length(), target.length(), 0.0))
            return@withContext target
        }

        val part = partialFile(spec)
        var existingBytes = if (part.exists()) part.length() else 0L
        if (existingBytes > spec.expectedSizeBytes) {
            part.delete()
            existingBytes = 0L
        }

        val reqBuilder = Request.Builder()
            .url(spec.downloadUrl)
            .header("User-Agent", "OpenJarvis-Android/1.0")
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        client.newCall(reqBuilder.build()).execute().use { resp ->
            val resumed = resp.code == 206
            if (!resp.isSuccessful && resp.code != 416) {
                throw IOException("Download failed: HTTP ${resp.code} ${resp.message}")
            }
            if (resp.code == 416) {
                // Already fully downloaded in .part
                if (part.exists() && part.length() == spec.expectedSizeBytes) {
                    if (target.exists()) target.delete()
                    part.renameTo(target)
                    return@withContext target
                }
                part.delete()
                throw IOException("Download range error (HTTP 416). Cleared partial file — tap Download to retry.")
            }

            if (!resumed && existingBytes > 0L) {
                existingBytes = 0L
            }

            val body = resp.body ?: throw IOException("Empty download response body.")
            val totalExpected = if (resumed) {
                val cl = body.contentLength()
                if (cl > 0) existingBytes + cl else spec.expectedSizeBytes
            } else {
                body.contentLength().takeIf { it > 0 } ?: spec.expectedSizeBytes
            }

            var downloaded = existingBytes
            var windowBytes = 0L
            var windowStart = System.currentTimeMillis()
            val buf = ByteArray(64 * 1024)

            FileOutputStream(part, resumed).use { out ->
                body.byteStream().use { input ->
                    while (currentCoroutineContext().isActive) {
                        val read = input.read(buf)
                        if (read == -1) break
                        out.write(buf, 0, read)
                        downloaded += read
                        windowBytes += read
                        val now = System.currentTimeMillis()
                        val elapsed = now - windowStart
                        if (elapsed >= 250L || downloaded >= totalExpected) {
                            val mbps = if (elapsed > 0) (windowBytes / (1024.0 * 1024.0)) / (elapsed / 1000.0) else 0.0
                            onProgress(DownloadProgress(downloaded, totalExpected, mbps))
                            windowBytes = 0L
                            windowStart = now
                        }
                    }
                }
                out.flush()
            }

            if (!currentCoroutineContext().isActive) {
                throw IOException("Download paused. Tap Download to resume from ${downloaded / (1024 * 1024)} MB.")
            }

            if (downloaded < 1_000_000L) {
                throw IOException("Downloaded file is unexpectedly small ($downloaded bytes).")
            }

            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            onProgress(DownloadProgress(target.length(), target.length(), 0.0))
            target
        }
    }

    /**
     * Imports an existing .gguf file (e.g. from Downloads or Termux shared storage) into app storage.
     */
    suspend fun importGgufFromUri(
        uri: Uri,
        onProgress: (DownloadProgress) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "imported-model.gguf"
        var totalSize = 0L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                displayName = c.getString(0) ?: displayName
                totalSize = c.getLong(1)
            }
        }
        require(displayName.lowercase().endsWith(".gguf")) {
            "Selected file must be a .gguf model (got: $displayName)"
        }

        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(modelsDirectory(), safeName)
        val tmp = File(modelsDirectory(), "$safeName.import")

        var copied = 0L
        val buf = ByteArray(128 * 1024)
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tmp).use { out ->
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    out.write(buf, 0, read)
                    copied += read
                    if (totalSize > 0 && copied % (4 * 1024 * 1024) < buf.size) {
                        onProgress(DownloadProgress(copied, totalSize, 0.0))
                    }
                }
            }
        } ?: throw IOException("Could not open selected .gguf file.")

        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        onProgress(DownloadProgress(target.length(), target.length(), 0.0))
        target
    }

    /**
     * Validates GGUF binary header ("GGUF" magic bytes, version 2/3, tensor/KV counts)
     * and optionally verifies full SHA-256 checksum against the expected hash.
     */
    suspend fun verifyGgufFile(
        file: File,
        expectedSha256: String? = null,
        expectedSizeBytes: Long? = null,
        verifyChecksum: Boolean = true,
    ): GgufVerificationResult = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            return@withContext GgufVerificationResult(false, error = "Model file does not exist: ${file.absolutePath}")
        }
        val size = file.length()
        if (size < 24L) {
            return@withContext GgufVerificationResult(false, fileSizeBytes = size, error = "File too small to be a valid GGUF model ($size bytes).")
        }
        if (expectedSizeBytes != null && expectedSizeBytes > 0L && size != expectedSizeBytes) {
            return@withContext GgufVerificationResult(
                valid = false,
                fileSizeBytes = size,
                error = "File size mismatch: expected $expectedSizeBytes bytes, found $size bytes. Resume or re-download the file.",
            )
        }

        val header = parseGgufHeader(file)
        if (!header.valid) return@withContext header.copy(fileSizeBytes = size)

        var shaHex = ""
        if (verifyChecksum && !expectedSha256.isNullOrBlank()) {
            shaHex = computeSha256(file)
            if (!shaHex.equals(expectedSha256, ignoreCase = true)) {
                return@withContext header.copy(
                    valid = false,
                    fileSizeBytes = size,
                    sha256Hex = shaHex,
                    error = "SHA-256 checksum mismatch! Expected ${expectedSha256.take(12)}…, got ${shaHex.take(12)}…. File may be corrupted.",
                )
            }
        }
        header.copy(valid = true, fileSizeBytes = size, sha256Hex = shaHex)
    }

    fun deleteModel(file: File): Boolean {
        val part = File(file.parentFile, "${file.name}.part")
        if (part.exists()) part.delete()
        return if (file.exists()) file.delete() else true
    }

    companion object {
        private val GGUF_MAGIC = byteArrayOf(0x47, 0x47, 0x55, 0x46) // "GGUF"

        fun parseGgufHeader(file: File): GgufVerificationResult {
            return runCatching {
                RandomAccessFile(file, "r").use { raf ->
                    val hdr = ByteArray(24)
                    raf.readFully(hdr)
                    if (!hdr.copyOfRange(0, 4).contentEquals(GGUF_MAGIC)) {
                        return GgufVerificationResult(
                            valid = false,
                            fileSizeBytes = file.length(),
                            error = "Invalid GGUF magic header (expected 'GGUF'). File is not a compatible GGUF model.",
                        )
                    }
                    val bb = ByteBuffer.wrap(hdr).order(ByteOrder.LITTLE_ENDIAN)
                    bb.int // magic
                    val version = bb.int
                    val tensorCount = bb.long
                    val metadataKvCount = bb.long
                    if (version !in 1..3) {
                        return GgufVerificationResult(
                            valid = false,
                            ggufVersion = version,
                            fileSizeBytes = file.length(),
                            error = "Unsupported GGUF format version: $version (expected v1–v3).",
                        )
                    }
                    GgufVerificationResult(
                        valid = true,
                        ggufVersion = version,
                        tensorCount = tensorCount,
                        metadataKvCount = metadataKvCount,
                        fileSizeBytes = file.length(),
                    )
                }
            }.getOrElse { err ->
                GgufVerificationResult(valid = false, fileSizeBytes = file.length(), error = err.message ?: "Header read error")
            }
        }

        fun computeSha256(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(128 * 1024)
            FileInputStream(file).use { input ->
                while (true) {
                    val r = input.read(buf)
                    if (r == -1) break
                    md.update(buf, 0, r)
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }
    }
}

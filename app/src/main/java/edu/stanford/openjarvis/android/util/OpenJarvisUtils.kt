package edu.stanford.openjarvis.android.util

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

object OpenJarvisUtils {

    private val thinkBlockRegex = Regex("""<think>[\s\S]*?</think>""", RegexOption.IGNORE_CASE)
    private val openThinkRegex = Regex("""<think>[\s\S]*$""", RegexOption.IGNORE_CASE)

    private val embedPatterns = listOf(
        "embed",
        "bge-",
        "e5-",
        "minilm",
        "nomic-embed",
        "mxbai-embed",
        "snowflake-arctic-embed",
    )

    private val cloudPrefixes = listOf(
        "gpt-",
        "o1-",
        "o3-",
        "o4-",
        "claude-",
        "gemini-",
        "openrouter/",
        "MiniMax-",
        "chatgpt-",
    )

    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun generateId(): String =
        System.currentTimeMillis().toString(36) + UUID.randomUUID().toString().replace("-", "").take(6)

    fun stripThinkTags(text: String): String {
        if (text.isBlank()) return ""
        return text
            .replace(thinkBlockRegex, "")
            .replace(openThinkRegex, "")
            .trim()
    }

    fun isEmbedOnlyModel(modelId: String): Boolean {
        val lower = modelId.lowercase()
        return embedPatterns.any { lower.contains(it) }
    }

    fun isCloudModel(modelId: String, ownedBy: String = ""): Boolean =
        ownedBy == "litellm" || cloudPrefixes.any { modelId.startsWith(it) }

    fun resolveChatEngine(
        routedEngine: String?,
        serverEngine: String?,
        selectedModel: String,
        selectedOwner: String?,
    ): String {
        if (!routedEngine.isNullOrBlank()) return routedEngine.trim()
        if (!serverEngine.isNullOrBlank()) return serverEngine.trim()
        if (selectedOwner == "litellm") return "litellm"
        return if (cloudPrefixes.any { selectedModel.startsWith(it) }) "cloud" else "ollama"
    }

    fun formatCompactNumber(value: Long): String = when {
        value >= 1_000_000L -> String.format("%.1fM", value / 1_000_000.0)
        value >= 1_000L -> String.format("%.1fK", value / 1_000.0)
        else -> value.toString()
    }

    fun formatDurationMs(ms: Double): String =
        if (ms < 1000.0) "${ms.roundToInt()}ms" else String.format("%.1fs", ms / 1000.0)

    fun formatDurationSeconds(seconds: Double): String = formatDurationMs(seconds * 1000.0)

    fun formatRelativeTimeFromEpochSeconds(epochSeconds: Double?): String {
        if (epochSeconds == null || epochSeconds <= 0.0) return "Never"
        val diffMs = System.currentTimeMillis() - (epochSeconds * 1000.0).toLong()
        return formatRelativeDiff(diffMs)
    }

    fun formatRelativeTimeFromIso(iso: String?): String {
        if (iso.isNullOrBlank()) return "Never"
        return runCatching {
            val instant = Instant.parse(iso)
            formatRelativeDiff(System.currentTimeMillis() - instant.toEpochMilli())
        }.getOrDefault(iso)
    }

    private fun formatRelativeDiff(diffMs: Long): String {
        val sec = diffMs / 1000
        if (sec < 60) return "just now"
        val min = sec / 60
        if (min < 60) return "${min}m ago"
        val hr = min / 60
        if (hr < 24) return "${hr}h ago"
        val days = hr / 24
        return "${days}d ago"
    }

    fun formatTimeOfDay(epochMillis: Long): String {
        val instant = Instant.ofEpochMilli(epochMillis)
        val zdt = instant.atZone(ZoneId.systemDefault())
        return zdt.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
    }

    fun getGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    fun safeFormatJson(raw: String): String {
        if (raw.isBlank()) return raw
        return runCatching {
            val el = prettyJson.parseToJsonElement(raw)
            prettyJson.encodeToString(JsonElement.serializer(), el)
        }.getOrDefault(raw)
    }

    fun formatJsonObject(obj: JsonObject): String {
        if (obj.isEmpty()) return ""
        return runCatching {
            prettyJson.encodeToString(JsonObject.serializer(), obj)
        }.getOrDefault(obj.toString())
    }

    fun previewToolArgs(raw: String): String {
        if (raw.isBlank()) return ""
        return runCatching {
            val el = prettyJson.parseToJsonElement(raw)
            if (el is JsonObject && el.isNotEmpty()) {
                val (k, v) = el.entries.first()
                val vStr = v.toString().removeSurrounding("\"")
                val trimmed = if (vStr.length > 40) vStr.take(40) + "…" else vStr
                if (el.size == 1) "$k: $trimmed" else "$k: $trimmed, …"
            } else {
                raw.take(60) + if (raw.length > 60) "…" else ""
            }
        }.getOrElse {
            raw.take(60) + if (raw.length > 60) "…" else ""
        }
    }

    fun deviceTimeZone(): String = ZoneId.systemDefault().id

    fun resolveTimeZone(configured: String): String {
        if (configured.isBlank()) return deviceTimeZone()
        return runCatching { ZoneId.of(configured).id }.getOrDefault(deviceTimeZone())
    }

    fun utcOffsetLabel(zoneIdString: String): String {
        val zone = runCatching { ZoneId.of(zoneIdString) }.getOrDefault(ZoneId.systemDefault())
        val offset = ZonedDateTime.now(zone).offset.totalSeconds
        val sign = if (offset >= 0) "+" else "-"
        val hours = abs(offset) / 3600
        val minutes = (abs(offset) % 3600) / 60
        return if (minutes == 0) "UTC$sign$hours" else String.format("UTC%s%d:%02d", sign, hours, minutes)
    }

    fun encodeWsApiKeyBase64Url(apiKey: String): String {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(apiKey.toByteArray(Charsets.UTF_8))
    }

    fun formatSchedule(type: String?, value: String?): String {
        if (type.isNullOrBlank()) return "Manual"
        val v = value.orEmpty()
        return when (type.lowercase()) {
            "cron" -> "Cron: $v"
            "interval" -> {
                val secs = v.toLongOrNull() ?: return "Every $v"
                when {
                    secs >= 3600 && secs % 3600 == 0L -> "Every ${secs / 3600}h"
                    secs >= 60 && secs % 60 == 0L -> "Every ${secs / 60}m"
                    else -> "Every ${secs}s"
                }
            }
            "daily" -> "Daily at $v"
            "manual" -> "Manual"
            else -> if (v.isNotBlank()) "$type ($v)" else type
        }
    }

    fun isValidEmail(email: String): Boolean =
        Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""").matches(email.trim())

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    fun cloudCostUsd(promptTokens: Long, completionTokens: Long, inputPerMillion: Double, outputPerMillion: Double): Double {
        return (promptTokens / 1_000_000.0) * inputPerMillion +
            (completionTokens / 1_000_000.0) * outputPerMillion
    }
}

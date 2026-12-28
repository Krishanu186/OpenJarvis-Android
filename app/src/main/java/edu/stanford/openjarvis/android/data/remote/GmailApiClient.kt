package edu.stanford.openjarvis.android.data.remote

import edu.stanford.openjarvis.android.data.model.GmailMessageDetail
import edu.stanford.openjarvis.android.data.model.GmailMessageSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * Official Gmail REST API v1 client (https://gmail.googleapis.com/gmail/v1/users/me).
 * Authenticated solely via short-lived OAuth 2.0 Bearer access tokens from GoogleAuthManager.
 */
class GmailApiClient(
    private val accessTokenProvider: suspend () -> String,
    private val baseUrl: String = "https://gmail.googleapis.com/gmail/v1/users/me",
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private suspend fun authorizedGet(path: String): String = withContext(Dispatchers.IO) {
        val token = accessTokenProvider()
        val req = Request.Builder()
            .url("$baseUrl$path")
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException(extractError(body, "Gmail API HTTP ${resp.code}"))
            body
        }
    }

    private suspend fun authorizedPost(path: String, jsonBody: String): String = withContext(Dispatchers.IO) {
        val token = accessTokenProvider()
        val req = Request.Builder()
            .url("$baseUrl$path")
            .header("Authorization", "Bearer $token")
            .post(jsonBody.toRequestBody(jsonMedia))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException(extractError(body, "Gmail API HTTP ${resp.code}"))
            body
        }
    }

    suspend fun listMessages(
        labelId: String = "INBOX",
        query: String = "",
        maxResults: Int = 20,
    ): List<GmailMessageSummary> = coroutineScope {
        val params = buildList {
            add("maxResults=$maxResults")
            if (query.isNotBlank()) add("q=${URLEncoder.encode(query.trim(), "UTF-8")}")
            else if (labelId.isNotBlank()) add("labelIds=${URLEncoder.encode(labelId, "UTF-8")}")
        }.joinToString("&")

        val listBody = authorizedGet("/messages?$params")
        val listObj = json.parseToJsonElement(listBody).jsonObject
        val ids = (listObj["messages"] as? JsonArray)
            ?.mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.content }
            .orEmpty()

        ids.take(maxResults).map { id ->
            async { fetchSummary(id) }
        }.awaitAll().filterNotNull()
    }

    private suspend fun fetchSummary(id: String): GmailMessageSummary? = runCatching {
        val body = authorizedGet(
            "/messages/${URLEncoder.encode(id, "UTF-8")}?format=metadata" +
                "&metadataHeaders=From&metadataHeaders=To&metadataHeaders=Subject&metadataHeaders=Date"
        )
        parseSummary(json.parseToJsonElement(body).jsonObject)
    }.getOrNull()

    suspend fun getMessageDetail(id: String): GmailMessageDetail {
        val body = authorizedGet("/messages/${URLEncoder.encode(id, "UTF-8")}?format=full")
        return parseDetail(json.parseToJsonElement(body).jsonObject)
    }

    suspend fun sendMessage(
        to: String,
        subject: String,
        bodyText: String,
        threadId: String? = null,
        inReplyTo: String? = null,
        references: String? = null,
    ) {
        val rfc2822 = buildRfc2822(to, subject, bodyText, inReplyTo, references)
        val raw = Base64.getUrlEncoder().withoutPadding().encodeToString(rfc2822.toByteArray(Charsets.UTF_8))
        val payload = buildJsonObject {
            put("raw", raw)
            if (!threadId.isNullOrBlank()) put("threadId", threadId)
        }.toString()
        authorizedPost("/messages/send", payload)
    }

    suspend fun modifyLabels(
        messageId: String,
        addLabels: List<String> = emptyList(),
        removeLabels: List<String> = emptyList(),
    ) {
        val payload = buildJsonObject {
            put("addLabelIds", buildJsonArray { addLabels.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } })
            put("removeLabelIds", buildJsonArray { removeLabels.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } })
        }.toString()
        authorizedPost("/messages/${URLEncoder.encode(messageId, "UTF-8")}/modify", payload)
    }

    suspend fun trashMessage(messageId: String) {
        authorizedPost("/messages/${URLEncoder.encode(messageId, "UTF-8")}/trash", "{}")
    }

    private fun extractHeader(headers: JsonArray?, name: String): String =
        headers?.firstOrNull {
            it.jsonObject["name"]?.jsonPrimitive?.content.equals(name, ignoreCase = true)
        }?.jsonObject?.get("value")?.jsonPrimitive?.content.orEmpty()

    internal fun parseSummary(obj: JsonObject): GmailMessageSummary {
        val labels = (obj["labelIds"] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()
        val headers = obj["payload"]?.jsonObject?.get("headers") as? JsonArray
        return GmailMessageSummary(
            id = obj["id"]?.jsonPrimitive?.content.orEmpty(),
            threadId = obj["threadId"]?.jsonPrimitive?.content.orEmpty(),
            from = extractHeader(headers, "From"),
            to = extractHeader(headers, "To"),
            subject = extractHeader(headers, "Subject").ifBlank { "(No subject)" },
            snippet = decodeHtmlEntities(obj["snippet"]?.jsonPrimitive?.content.orEmpty()),
            date = extractHeader(headers, "Date"),
            isUnread = "UNREAD" in labels,
            isStarred = "STARRED" in labels,
            labelIds = labels,
        )
    }

    internal fun parseDetail(obj: JsonObject): GmailMessageDetail {
        val labels = (obj["labelIds"] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()
        val payload = obj["payload"]?.jsonObject
        val headers = payload?.get("headers") as? JsonArray
        val attachments = mutableListOf<String>()
        val extracted = extractBodyAndAttachments(payload, attachments)
        return GmailMessageDetail(
            id = obj["id"]?.jsonPrimitive?.content.orEmpty(),
            threadId = obj["threadId"]?.jsonPrimitive?.content.orEmpty(),
            from = extractHeader(headers, "From"),
            to = extractHeader(headers, "To"),
            cc = extractHeader(headers, "Cc"),
            subject = extractHeader(headers, "Subject").ifBlank { "(No subject)" },
            date = extractHeader(headers, "Date"),
            bodyText = extracted.ifBlank { decodeHtmlEntities(obj["snippet"]?.jsonPrimitive?.content.orEmpty()) },
            messageIdHeader = extractHeader(headers, "Message-ID"),
            referencesHeader = extractHeader(headers, "References"),
            isUnread = "UNREAD" in labels,
            isStarred = "STARRED" in labels,
            labelIds = labels,
            attachmentNames = attachments,
        )
    }

    private fun extractBodyAndAttachments(part: JsonObject?, attachments: MutableList<String>): String {
        if (part == null) return ""
        val filename = part["filename"]?.jsonPrimitive?.content.orEmpty()
        if (filename.isNotBlank()) attachments.add(filename)

        val mime = part["mimeType"]?.jsonPrimitive?.content.orEmpty().lowercase()
        val data = part["body"]?.jsonObject?.get("data")?.jsonPrimitive?.content.orEmpty()

        val parts = part["parts"] as? JsonArray
        if (parts != null && parts.isNotEmpty()) {
            var plainCandidate = ""
            var htmlCandidate = ""
            for (child in parts) {
                val childObj = child.jsonObject
                val childMime = childObj["mimeType"]?.jsonPrimitive?.content.orEmpty().lowercase()
                val text = extractBodyAndAttachments(childObj, attachments)
                if (childMime == "text/plain" && plainCandidate.isBlank() && text.isNotBlank()) {
                    plainCandidate = text
                } else if (childMime == "text/html" && htmlCandidate.isBlank() && text.isNotBlank()) {
                    htmlCandidate = text
                } else if (plainCandidate.isBlank() && text.isNotBlank()) {
                    plainCandidate = text
                }
            }
            if (plainCandidate.isNotBlank()) return plainCandidate
            if (htmlCandidate.isNotBlank()) return htmlCandidate
        }

        if (data.isNotBlank() && (mime == "text/plain" || mime == "text/html" || mime.isBlank())) {
            val decoded = runCatching {
                val normalized = data.replace('-', '+').replace('_', '/')
                val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
                String(Base64.getDecoder().decode(padded), Charsets.UTF_8)
            }.getOrDefault("")
            return if (mime == "text/html") stripHtml(decoded) else decoded
        }
        return ""
    }

    private fun stripHtml(html: String): String = decodeHtmlEntities(
        html
            .replace(Regex("""<style[^>]*>[\s\S]*?</style>""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""<script[^>]*>[\s\S]*?</script>""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""</p>|</div>|</li>|</tr>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""<[^>]+>"""), "")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    )

    private fun decodeHtmlEntities(s: String): String = s
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&nbsp;", " ")

    private fun extractError(body: String, fallback: String): String = runCatching {
        json.parseToJsonElement(body).jsonObject["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
            ?: fallback
    }.getOrDefault(fallback)

    companion object {
        fun buildRfc2822(
            to: String,
            subject: String,
            bodyText: String,
            inReplyTo: String? = null,
            references: String? = null,
        ): String = buildString {
            append("To: ").append(to.trim()).append("\r\n")
            append("Subject: ").append(subject.trim()).append("\r\n")
            append("MIME-Version: 1.0\r\n")
            append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
            if (!inReplyTo.isNullOrBlank()) {
                append("In-Reply-To: ").append(inReplyTo.trim()).append("\r\n")
            }
            if (!references.isNullOrBlank()) {
                append("References: ").append(references.trim()).append("\r\n")
            }
            append("\r\n")
            append(bodyText)
        }
    }
}

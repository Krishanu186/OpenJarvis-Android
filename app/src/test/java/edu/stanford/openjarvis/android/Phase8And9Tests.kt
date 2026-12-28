package edu.stanford.openjarvis.android

import edu.stanford.openjarvis.android.data.local.LocalLlamaRuntime
import edu.stanford.openjarvis.android.data.local.LocalModelManager
import edu.stanford.openjarvis.android.data.model.LocalModelCatalog
import edu.stanford.openjarvis.android.data.remote.GmailApiClient
import edu.stanford.openjarvis.android.data.remote.GoogleAuthManager
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Base64

class Phase8And9Tests {

    private lateinit var server: MockWebServer
    private val json = Json { ignoreUnknownKeys = true }
    private val tempFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
        tempFiles.forEach { if (it.exists()) it.delete() }
    }

    private fun createTempFile(prefix: String, bytes: ByteArray): File {
        val f = File.createTempFile(prefix, ".gguf")
        f.writeBytes(bytes)
        tempFiles.add(f)
        return f
    }

    // ── Phase 8: Google OAuth PKCE & Query Parsing ─────────────────────────

    @Test
    fun pkce_verifierAndS256Challenge_followRfc7636() {
        val verifier = GoogleAuthManager.generateCodeVerifier()
        val other = GoogleAuthManager.generateCodeVerifier()
        assertNotEquals(verifier, other)
        assertTrue(verifier.length >= 43)
        assertFalse(verifier.contains("="))
        assertFalse(verifier.contains("+"))
        assertFalse(verifier.contains("/"))

        val challenge = GoogleAuthManager.generateCodeChallenge(verifier)
        val expectedDigest = MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(Charsets.US_ASCII))
        val expected = Base64.getUrlEncoder().withoutPadding().encodeToString(expectedDigest)
        assertEquals(expected, challenge)
    }

    @Test
    fun parseQueryString_decodesCallbackParamsAndIgnoresEmpty() {
        val empty = GoogleAuthManager.parseQueryString("")
        assertTrue(empty.isEmpty())

        val parsed = GoogleAuthManager.parseQueryString(
            "code=4%2F0abc_def&state=xyz%20123&scope=openid+email&malformed"
        )
        assertEquals("4/0abc_def", parsed["code"])
        assertEquals("xyz 123", parsed["state"])
        assertEquals("openid email", parsed["scope"])
        assertEquals(3, parsed.size)
    }

    // ── Phase 8: Gmail RFC 2822 & MIME Parsing + MockWebServer API ─────────

    @Test
    fun buildRfc2822_handlesComposeAndReplyHeaders() {
        val compose = GmailApiClient.buildRfc2822(
            to = "alice@example.com",
            subject = "Hello",
            bodyText = "Testing OpenJarvis.",
        )
        assertTrue(compose.contains("To: alice@example.com\r\n"))
        assertTrue(compose.contains("Subject: Hello\r\n"))
        assertFalse(compose.contains("In-Reply-To:"))
        assertTrue(compose.endsWith("\r\n\r\nTesting OpenJarvis."))

        val reply = GmailApiClient.buildRfc2822(
            to = "alice@example.com",
            subject = "Re: Hello",
            bodyText = "Reply body",
            inReplyTo = "<msg-1@example.com>",
            references = "<msg-0@example.com> <msg-1@example.com>",
        )
        assertTrue(reply.contains("In-Reply-To: <msg-1@example.com>\r\n"))
        assertTrue(reply.contains("References: <msg-0@example.com> <msg-1@example.com>\r\n"))
    }

    @Test
    fun gmailParseSummaryAndDetail_extractsHeadersPlainHtmlAndAttachments() {
        val client = GmailApiClient(accessTokenProvider = { "tok" })

        val summaryJson = json.parseToJsonElement(
            """
            {
              "id": "m1",
              "threadId": "t1",
              "labelIds": ["INBOX", "UNREAD", "STARRED"],
              "snippet": "Hello &amp; welcome &lt;user&gt;",
              "payload": {
                "headers": [
                  {"name": "From", "value": "Sender <sender@example.com>"},
                  {"name": "To", "value": "me@example.com"},
                  {"name": "Subject", "value": "Welcome"},
                  {"name": "Date", "value": "Mon, 28 Dec 2026 06:00:00 +0000"}
                ]
              }
            }
            """.trimIndent()
        ).jsonObject

        val summary = client.parseSummary(summaryJson)
        assertEquals("m1", summary.id)
        assertEquals("Welcome", summary.subject)
        assertEquals("Hello & welcome <user>", summary.snippet)
        assertTrue(summary.isUnread)
        assertTrue(summary.isStarred)

        val encodedPlain = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("Plain text email body".toByteArray(Charsets.UTF_8))
        val encodedHtml = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("<style>.x{}</style><p>HTML <b>fallback</b>&nbsp;ok</p>".toByteArray(Charsets.UTF_8))

        val detailMultipart = json.parseToJsonElement(
            """
            {
              "id": "m2",
              "threadId": "t2",
              "labelIds": ["INBOX"],
              "payload": {
                "mimeType": "multipart/mixed",
                "headers": [
                  {"name": "From", "value": "a@example.com"},
                  {"name": "Message-ID", "value": "<id2@example.com>"}
                ],
                "parts": [
                  {"mimeType": "text/plain", "body": {"data": "$encodedPlain"}},
                  {"mimeType": "text/html", "body": {"data": "$encodedHtml"}},
                  {"mimeType": "application/pdf", "filename": "invoice.pdf", "body": {"size": 1234}}
                ]
              }
            }
            """.trimIndent()
        ).jsonObject

        val detail = client.parseDetail(detailMultipart)
        assertEquals("(No subject)", detail.subject)
        assertEquals("Plain text email body", detail.bodyText)
        assertEquals("<id2@example.com>", detail.messageIdHeader)
        assertEquals(listOf("invoice.pdf"), detail.attachmentNames)

        val detailHtmlOnly = json.parseToJsonElement(
            """
            {
              "id": "m3",
              "threadId": "t3",
              "labelIds": [],
              "payload": {
                "mimeType": "text/html",
                "headers": [{"name": "Subject", "value": "HTML Only"}],
                "body": {"data": "$encodedHtml"}
              }
            }
            """.trimIndent()
        ).jsonObject
        val htmlDetail = client.parseDetail(detailHtmlOnly)
        assertEquals("HTML fallback ok", htmlDetail.bodyText)
    }

    @Test
    fun gmailApiClient_sendsBearerTokenForListSendModifyAndTrash() = runTest {
        val base = server.url("/gmail/v1/users/me").toString().trimEnd('/')
        val client = GmailApiClient(accessTokenProvider = { "oauth-access-token" }, baseUrl = base)

        // listMessages (1 list call + 1 metadata fetch)
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"messages":[{"id":"msg-42","threadId":"thr-9"}]}"""))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"id":"msg-42","threadId":"thr-9","labelIds":["INBOX"],"snippet":"Hi","payload":{"headers":[{"name":"Subject","value":"Test"}]}}"""
            )
        )
        val listed = client.listMessages(labelId = "INBOX", maxResults = 10)
        assertEquals(1, listed.size)
        assertEquals("Test", listed[0].subject)

        val req1 = server.takeRequest()
        assertEquals("Bearer oauth-access-token", req1.getHeader("Authorization"))
        assertTrue(req1.path!!.contains("labelIds=INBOX"))
        val req2 = server.takeRequest()
        assertEquals("Bearer oauth-access-token", req2.getHeader("Authorization"))
        assertTrue(req2.path!!.startsWith("/gmail/v1/users/me/messages/msg-42?format=metadata"))

        // sendMessage
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"id":"sent-1","threadId":"thr-9"}"""))
        client.sendMessage(to = "bob@example.com", subject = "Hi Bob", bodyText = "Body", threadId = "thr-9")
        val sendReq = server.takeRequest()
        assertEquals("POST", sendReq.method)
        assertEquals("/gmail/v1/users/me/messages/send", sendReq.path)
        assertEquals("Bearer oauth-access-token", sendReq.getHeader("Authorization"))
        val sentBody = sendReq.body.readUtf8()
        assertTrue(sentBody.contains("\"threadId\":\"thr-9\""))
        assertTrue(sentBody.contains("\"raw\":\""))

        // modifyLabels
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"id":"msg-42"}"""))
        client.modifyLabels("msg-42", addLabels = listOf("STARRED"), removeLabels = listOf("UNREAD"))
        val modReq = server.takeRequest()
        assertEquals("/gmail/v1/users/me/messages/msg-42/modify", modReq.path)
        val modBody = modReq.body.readUtf8()
        assertTrue(modBody.contains("STARRED"))
        assertTrue(modBody.contains("UNREAD"))

        // trashMessage
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"id":"msg-42"}"""))
        client.trashMessage("msg-42")
        val trashReq = server.takeRequest()
        assertEquals("/gmail/v1/users/me/messages/msg-42/trash", trashReq.path)
    }

    // ── Phase 9: GGUF Header Validation & SHA-256 & ChatML & Termux SSE ────

    @Test
    fun parseGgufHeader_validatesMagicVersionAndCounts() {
        val validBuf = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        validBuf.put("GGUF".toByteArray(Charsets.US_ASCII))
        validBuf.putInt(3)
        validBuf.putLong(291L)
        validBuf.putLong(26L)
        val validFile = createTempFile("valid", validBuf.array())

        val ok = LocalModelManager.parseGgufHeader(validFile)
        assertTrue(ok.valid)
        assertEquals(3, ok.ggufVersion)
        assertEquals(291L, ok.tensorCount)
        assertEquals(26L, ok.metadataKvCount)

        val badMagic = createTempFile("badmagic", "NOT_GGUF_DATA_1234567890".toByteArray())
        val failMagic = LocalModelManager.parseGgufHeader(badMagic)
        assertFalse(failMagic.valid)
        assertTrue(failMagic.error.orEmpty().contains("magic", ignoreCase = true))

        val badVerBuf = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        badVerBuf.put("GGUF".toByteArray(Charsets.US_ASCII))
        badVerBuf.putInt(99)
        badVerBuf.putLong(10L)
        badVerBuf.putLong(5L)
        val failVer = LocalModelManager.parseGgufHeader(createTempFile("badver", badVerBuf.array()))
        assertFalse(failVer.valid)
        assertTrue(failVer.error.orEmpty().contains("version", ignoreCase = true))

        val tooSmall = createTempFile("tiny", byteArrayOf(0x47, 0x47, 0x55, 0x46))
        val failSmall = LocalModelManager.parseGgufHeader(tooSmall)
        assertFalse(failSmall.valid)
    }

    @Test
    fun computeSha256_matchesKnownDigestAndCatalogPinned() {
        val sample = createTempFile("sha", "OpenJarvis-GGUF".toByteArray(Charsets.UTF_8))
        val expected = MessageDigest.getInstance("SHA-256")
            .digest("OpenJarvis-GGUF".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val actual = LocalModelManager.computeSha256(sample)
        assertEquals(64, actual.length)
        assertEquals(expected, actual)

        val spec = LocalModelCatalog.QWEN_2_5_0_5B_Q4_K_M
        assertEquals("qwen2.5-0.5b-instruct-q4_k_m.gguf", spec.filename)
        assertEquals(491_400_032L, spec.expectedSizeBytes)
        assertEquals(64, spec.expectedSha256.length)
        assertTrue(spec.downloadUrl.startsWith("https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/"))
    }

    @Test
    fun formatQwenChatMl_addsDefaultSystemAndAssistantTurn() {
        val formatted = LocalLlamaRuntime.formatQwenChatMl(listOf("user" to "Hi!"))
        assertTrue(formatted.startsWith("<|im_start|>system\n"))
        assertTrue(formatted.contains("<|im_start|>user\nHi!<|im_end|>\n"))
        assertTrue(formatted.endsWith("<|im_start|>assistant\n"))

        val withSys = LocalLlamaRuntime.formatQwenChatMl(
            listOf("system" to "Custom", "user" to "Ping", "assistant" to "Pong", "user" to "Again")
        )
        assertTrue(withSys.startsWith("<|im_start|>system\nCustom<|im_end|>\n"))
        assertEquals(1, Regex("<\\|im_start\\|>system").findAll(withSys).count())
    }

    @Test
    fun streamTermuxServer_parsesSseDeltasAndStopsAtDone() = runTest {
        val sse = listOf(
            """data: {"choices":[{"delta":{"content":"Hello"}}]}""",
            "",
            """data: {"choices":[{"delta":{"content":" offline"}}]}""",
            "",
            """data: {"choices":[{"delta":{"content":"!"}}]}""",
            "",
            "data: [DONE]",
            "",
        ).joinToString("\n")
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(sse)
        )

        val runtime = LocalLlamaRuntime()
        val tokens = runtime.streamTermuxServer(
            baseUrl = server.url("/").toString().trimEnd('/'),
            messages = listOf("user" to "Say hi"),
            maxTokens = 64,
            temperature = 0.2f,
        ).toList()

        assertEquals(listOf("Hello", " offline", "!"), tokens)
        val req = server.takeRequest()
        assertEquals("/v1/chat/completions", req.path)
        assertEquals("POST", req.method)
        assertTrue(req.body.readUtf8().contains("\"stream\":true"))
    }
}

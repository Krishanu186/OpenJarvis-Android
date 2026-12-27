package edu.stanford.openjarvis.android

import edu.stanford.openjarvis.android.data.model.ChatStreamEvent
import edu.stanford.openjarvis.android.data.model.ResearchStreamEvent
import edu.stanford.openjarvis.android.data.remote.OpenJarvisApiClient
import edu.stanford.openjarvis.android.util.OpenJarvisUtils
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OpenJarvisUnitTests {

    private lateinit var server: MockWebServer
    private lateinit var api: OpenJarvisApiClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = OpenJarvisApiClient(
            baseUrlProvider = { server.url("/").toString().trimEnd('/') },
            apiKeyProvider = { "test-secret-key" },
            timeZoneProvider = { "Asia/Kolkata" },
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun stripThinkTags_removesClosedAndOpenBlocks() {
        val raw = "<think>internal reasoning</think>Hello world!"
        assertEquals("Hello world!", OpenJarvisUtils.stripThinkTags(raw))

        val streaming = "Answer start <think>still thinking"
        assertEquals("Answer start", OpenJarvisUtils.stripThinkTags(streaming))
    }

    @Test
    fun isEmbedOnlyModel_detectsEmbedders() {
        assertTrue(OpenJarvisUtils.isEmbedOnlyModel("nomic-embed-text:latest"))
        assertTrue(OpenJarvisUtils.isEmbedOnlyModel("bge-small-en"))
        assertFalse(OpenJarvisUtils.isEmbedOnlyModel("qwen3.5:4b"))
        assertFalse(OpenJarvisUtils.isEmbedOnlyModel("gpt-4o"))
    }

    @Test
    fun resolveChatEngine_prioritizesRoutedThenServerThenPrefix() {
        assertEquals("vllm", OpenJarvisUtils.resolveChatEngine("vllm", "multi", "qwen3.5:4b", null))
        assertEquals("litellm", OpenJarvisUtils.resolveChatEngine(null, null, "custom-model", "litellm"))
        assertEquals("cloud", OpenJarvisUtils.resolveChatEngine(null, null, "gpt-4o", null))
        assertEquals("ollama", OpenJarvisUtils.resolveChatEngine(null, null, "qwen3.5:4b", null))
    }

    @Test
    fun formatHelpers_behaveCorrectly() {
        assertEquals("950", OpenJarvisUtils.formatCompactNumber(950))
        assertEquals("1.5K", OpenJarvisUtils.formatCompactNumber(1500))
        assertEquals("2.5M", OpenJarvisUtils.formatCompactNumber(2_500_000))
        assertEquals("420ms", OpenJarvisUtils.formatDurationMs(420.0))
        assertEquals("2.5s", OpenJarvisUtils.formatDurationMs(2500.0))
        assertEquals("Every 1h", OpenJarvisUtils.formatSchedule("interval", "3600"))
        assertEquals("Every 15m", OpenJarvisUtils.formatSchedule("interval", "900"))
        assertEquals("Daily at 08:00", OpenJarvisUtils.formatSchedule("daily", "08:00"))
        assertEquals("http://192.168.1.5:8000", OpenJarvisUtils.normalizeBaseUrl("192.168.1.5:8000/"))
        assertTrue(OpenJarvisUtils.isValidEmail("user@stanford.edu"))
        assertFalse(OpenJarvisUtils.isValidEmail("not-an-email"))
    }

    @Test
    fun cloudCostUsd_matchesPricingFormula() {
        val cost = OpenJarvisUtils.cloudCostUsd(
            promptTokens = 1_000_000,
            completionTokens = 500_000,
            inputPerMillion = 5.0,
            outputPerMillion = 30.0,
        )
        assertEquals(20.0, cost, 0.0001)
    }

    @Test
    fun parseChatSseEvent_handlesToolCallsAndDeltasAndMeta() {
        val tcStart = api.parseChatSseEvent(
            "tool_call_start",
            """{"tool":"web_search","arguments":{"query":"OpenJarvis"}}""",
        )
        assertNotNull(tcStart)
        val startEv = tcStart!!.first() as ChatStreamEvent.ToolCallStart
        assertEquals("web_search", startEv.tool)
        assertTrue(startEv.arguments.contains("OpenJarvis"))

        val tcEnd = api.parseChatSseEvent(
            "tool_call_end",
            """{"tool":"web_search","success":true,"latency":123.4,"result":"ok"}""",
        )
        val endEv = tcEnd!!.first() as ChatStreamEvent.ToolCallEnd
        assertTrue(endEv.success)
        assertEquals(123.4, endEv.latency, 0.01)

        val chunk = api.parseChatSseEvent(
            null,
            """{"choices":[{"delta":{"content":"Hi!"}}],"usage":{"prompt_tokens":10,"completion_tokens":5,"total_tokens":15},"telemetry":{"engine":"ollama"}}""",
        )
        assertEquals(2, chunk!!.size)
        val meta = chunk[0] as ChatStreamEvent.Meta
        assertEquals("ollama", meta.engine)
        assertEquals(15, meta.usage?.totalTokens)
        assertEquals("Hi!", (chunk[1] as ChatStreamEvent.ContentDelta).delta)
    }

    @Test
    fun parseResearchEvent_handlesSearchAndMetricsAndDone() {
        val call = api.parseResearchEvent(
            """{"type":"search_call","arguments":{"query":"flight receipt","person":"Alice"}}"""
        ) as ResearchStreamEvent.SearchCall
        assertEquals("flight receipt", call.query)
        assertEquals("Alice", call.person)

        val res = api.parseResearchEvent(
            """{"type":"search_result","num_hits":3,"top_titles":["Flight Confirmation"],"sources":[{"ref":1,"title":"Flight Confirmation"}]}"""
        ) as ResearchStreamEvent.SearchResult
        assertEquals(3, res.numHits)
        assertEquals(1, res.sources.first().ref)

        val metrics = api.parseResearchEvent(
            """{"type":"system_metrics","power_w":14.5,"energy_j":120.0,"duration_s":8.2}"""
        ) as ResearchStreamEvent.SystemMetrics
        assertEquals(14.5, metrics.powerW, 0.01)
    }

    @Test
    fun apiClient_sendsAuthAndTimezoneHeadersAndParsesModels() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"data":[{"id":"qwen3.5:4b","object":"model","created":1,"owned_by":"ollama"}]}""")
        )

        val models = api.fetchModels()
        assertEquals(1, models.size)
        assertEquals("qwen3.5:4b", models[0].id)

        val recorded = server.takeRequest()
        assertEquals("/v1/models", recorded.path)
        assertEquals("Bearer test-secret-key", recorded.getHeader("Authorization"))
        assertEquals("Asia/Kolkata", recorded.getHeader("X-OpenJarvis-Timezone"))
    }

    @Test
    fun apiClient_retriesDisconnectOn409UntilComplete() = runTest {
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"detail":"Sync stopping"}"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"status":"disconnected"}"""))

        api.disconnectSourceUntilComplete("gmail_imap", maxRetries = 3, retryDelayMs = 10L)

        assertEquals(2, server.requestCount)
        assertEquals("/v1/connectors/gmail_imap/disconnect", server.takeRequest().path)
        assertEquals("/v1/connectors/gmail_imap/disconnect", server.takeRequest().path)
    }
}

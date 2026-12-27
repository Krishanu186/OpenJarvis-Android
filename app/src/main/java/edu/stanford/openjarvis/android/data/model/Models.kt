package edu.stanford.openjarvis.android.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

// ── Settings & Theme ──────────────────────────────────────────────────────

@Serializable
enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

@Serializable
enum class FontSizeMode {
    SMALL,
    DEFAULT,
    LARGE
}

@Serializable
data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val apiUrl: String = "http://10.0.2.2:8000",
    val apiKey: String = "",
    val fontSize: FontSizeMode = FontSizeMode.DEFAULT,
    val defaultModel: String = "",
    val defaultAgent: String = "",
    val temperature: Float = 0.7f,
    val maxTokens: Int = 4096,
    val speechEnabled: Boolean = true,
    val voiceOutputEnabled: Boolean = true,
    val voiceAutoplay: Boolean = false,
    val timeZone: String = "",
    val memoryEnabled: Boolean = true,
    val memoryBackend: String = "sqlite",
    val memoryTopK: Int = 5,
    val memoryMinScore: Float = 0.3f,
    val memoryMaxTokens: Int = 2048,
    val optInEnabled: Boolean = false,
    val optInDisplayName: String = "",
    val optInEmail: String = "",
    val optInAnonId: String = "",
    val optInModalSeen: Boolean = false,
)

// ── Chat Types ────────────────────────────────────────────────────────────

@Serializable
data class ToolCallInfo(
    val id: String,
    val tool: String,
    val arguments: String = "",
    val status: String = "running", // "running" | "success" | "error"
    val result: String? = null,
    val latency: Double? = null,
)

@Serializable
data class TokenUsage(
    @SerialName("prompt_tokens") val promptTokens: Int = 0,
    @SerialName("completion_tokens") val completionTokens: Int = 0,
    @SerialName("total_tokens") val totalTokens: Int = 0,
)

@Serializable
data class MessageTelemetry(
    val engine: String? = null,
    @SerialName("model_id") val modelId: String? = null,
    @SerialName("tokens_per_sec") val tokensPerSec: Double? = null,
    @SerialName("ttft_ms") val ttftMs: Double? = null,
    @SerialName("total_ms") val totalMs: Double? = null,
    @SerialName("complexity_score") val complexityScore: Double? = null,
    @SerialName("complexity_tier") val complexityTier: String? = null,
    @SerialName("suggested_max_tokens") val suggestedMaxTokens: Int? = null,
)

@Serializable
data class ResearchSource(
    val ref: Int = 0,
    val title: String? = null,
    val sender: String? = null,
    val date: String? = null,
    val url: String? = null,
)

@Serializable
data class ResearchSearchTrace(
    val id: String,
    val query: String,
    val person: String? = null,
    val timeRange: String? = null,
    val status: String = "pending", // "pending" | "complete"
    val numHits: Int? = null,
    val topTitles: List<String> = emptyList(),
)

@Serializable
data class AudioMeta(
    val url: String,
)

@Serializable
data class ChatMessage(
    val id: String,
    val role: String, // "user" | "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val toolCalls: List<ToolCallInfo> = emptyList(),
    val researchTraces: List<ResearchSearchTrace> = emptyList(),
    val researchSources: List<ResearchSource> = emptyList(),
    val isResearch: Boolean = false,
    val usage: TokenUsage? = null,
    val telemetry: MessageTelemetry? = null,
    val audio: AudioMeta? = null,
)

@Serializable
data class Conversation(
    val id: String,
    val title: String = "New chat",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val model: String = "default",
    val messages: List<ChatMessage> = emptyList(),
)

@Serializable
data class ConversationExportBundle(
    val version: Int = 1,
    val conversations: Map<String, Conversation> = emptyMap(),
    val activeId: String? = null,
)

data class StreamState(
    val conversationId: String? = null,
    val isStreaming: Boolean = false,
    val phase: String = "",
    val elapsedMs: Long = 0L,
    val activeToolCalls: List<ToolCallInfo> = emptyList(),
    val content: String = "",
)

// ── Streaming Events ──────────────────────────────────────────────────────

sealed class ChatStreamEvent {
    data object AgentTurnStart : ChatStreamEvent()
    data object InferenceStart : ChatStreamEvent()
    data class ToolCallStart(val tool: String, val arguments: String) : ChatStreamEvent()
    data class ToolCallEnd(val tool: String, val success: Boolean, val latency: Double, val result: String?) : ChatStreamEvent()
    data class ContentDelta(val delta: String) : ChatStreamEvent()
    data class Meta(
        val usage: TokenUsage? = null,
        val engine: String? = null,
        val complexityScore: Double? = null,
        val complexityTier: String? = null,
        val suggestedMaxTokens: Int? = null,
        val audioUrl: String? = null,
    ) : ChatStreamEvent()
    data class ToolProgress(val label: String) : ChatStreamEvent()
    data object Done : ChatStreamEvent()
}

sealed class ResearchStreamEvent {
    data class SearchCall(val query: String, val person: String?, val timeRange: String?) : ResearchStreamEvent()
    data class SearchResult(val numHits: Int, val topTitles: List<String>, val sources: List<ResearchSource>) : ResearchStreamEvent()
    data class Synthesis(val text: String) : ResearchStreamEvent()
    data class SystemMetrics(val powerW: Double, val energyJ: Double, val durationS: Double) : ResearchStreamEvent()
    data class Done(val usage: TokenUsage?) : ResearchStreamEvent()
    data class Error(val message: String) : ResearchStreamEvent()
}

// ── API Types ─────────────────────────────────────────────────────────────

@Serializable
data class ModelsResponse(
    val data: List<ModelInfo> = emptyList(),
)

@Serializable
data class ModelInfo(
    val id: String,
    @SerialName("object") val objectType: String = "model",
    val created: Long = 0L,
    @SerialName("owned_by") val ownedBy: String = "",
)

@Serializable
data class ProviderSavings(
    val provider: String = "",
    val label: String = "",
    @SerialName("input_cost") val inputCost: Double = 0.0,
    @SerialName("output_cost") val outputCost: Double = 0.0,
    @SerialName("total_cost") val totalCost: Double = 0.0,
    @SerialName("energy_wh") val energyWh: Double = 0.0,
    @SerialName("energy_joules") val energyJoules: Double = 0.0,
    val flops: Double = 0.0,
)

@Serializable
data class SavingsData(
    @SerialName("total_calls") val totalCalls: Int = 0,
    @SerialName("total_prompt_tokens") val totalPromptTokens: Long = 0L,
    @SerialName("total_completion_tokens") val totalCompletionTokens: Long = 0L,
    @SerialName("total_tokens") val totalTokens: Long = 0L,
    @SerialName("local_cost") val localCost: Double = 0.0,
    @SerialName("per_provider") val perProvider: List<ProviderSavings> = emptyList(),
    @SerialName("token_counting_version") val tokenCountingVersion: Int = 1,
)

@Serializable
data class ServerInfo(
    val model: String = "",
    val agent: String? = null,
    val engine: String = "",
)

@Serializable
data class LiveEnergyMetrics(
    @SerialName("power_w") val powerW: Double = 0.0,
    @SerialName("energy_j") val energyJ: Double = 0.0,
    @SerialName("duration_s") val durationS: Double = 0.0,
)

@Serializable
data class EnergySample(
    val timestamp: String = "",
    @SerialName("power_w") val powerW: Double = 0.0,
    @SerialName("energy_j") val energyJ: Double = 0.0,
)

@Serializable
data class EnergyData(
    @SerialName("total_energy_j") val totalEnergyJ: Double = 0.0,
    @SerialName("energy_per_token_j") val energyPerTokenJ: Double = 0.0,
    @SerialName("avg_power_w") val avgPowerW: Double = 0.0,
    @SerialName("cpu_temp_c") val cpuTempC: Double? = null,
    @SerialName("gpu_temp_c") val gpuTempC: Double? = null,
    val samples: List<EnergySample> = emptyList(),
)

@Serializable
data class TelemetryStats(
    @SerialName("total_requests") val totalRequests: Int = 0,
    @SerialName("total_tokens") val totalTokens: Long = 0L,
)

@Serializable
data class TraceStep(
    @SerialName("step_type") val stepType: String = "",
    @SerialName("duration_ms") val durationMs: Double = 0.0,
    val data: Map<String, JsonElement> = emptyMap(),
)

@Serializable
data class TraceSummary(
    val id: String = "",
    val query: String = "",
    val steps: List<TraceStep> = emptyList(),
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class TracesResponse(
    val traces: List<TraceSummary> = emptyList(),
)

// ── Speech Types ──────────────────────────────────────────────────────────

@Serializable
data class SpeechHealth(
    val available: Boolean = false,
    val backend: String? = null,
    val reason: String? = null,
)

@Serializable
data class TtsHealth(
    val available: Boolean = false,
    val backend: String? = null,
    @SerialName("voice_id") val voiceId: String? = null,
    val speed: Double? = null,
    val reason: String? = null,
)

@Serializable
data class TranscriptionResult(
    val text: String = "",
    val language: String? = null,
    val confidence: Double? = null,
    @SerialName("duration_seconds") val durationSeconds: Double = 0.0,
)

// ── Agents Types ──────────────────────────────────────────────────────────

@Serializable
data class ManagedAgentsResponse(
    val agents: List<ManagedAgent> = emptyList(),
)

@Serializable
data class ManagedAgent(
    val id: String = "",
    val name: String = "",
    @SerialName("agent_type") val agentType: String = "orchestrator",
    val config: JsonObject = JsonObject(emptyMap()),
    val status: String = "idle",
    @SerialName("summary_memory") val summaryMemory: String = "",
    @SerialName("created_at") val createdAt: Double = 0.0,
    @SerialName("updated_at") val updatedAt: Double = 0.0,
    @SerialName("total_runs") val totalRuns: Int? = null,
    @SerialName("total_cost") val totalCost: Double? = null,
    @SerialName("total_tokens") val totalTokens: Long? = null,
    @SerialName("input_tokens") val inputTokens: Long? = null,
    @SerialName("output_tokens") val outputTokens: Long? = null,
    @SerialName("last_run_at") val lastRunAt: Double? = null,
    val budget: Double? = null,
    @SerialName("learning_enabled") val learningEnabled: Boolean = false,
    @SerialName("current_activity") val currentActivity: String? = null,
)

@Serializable
data class AgentTasksResponse(
    val tasks: List<AgentTask> = emptyList(),
)

@Serializable
data class AgentTask(
    val id: String = "",
    @SerialName("agent_id") val agentId: String = "",
    val description: String = "",
    val status: String = "pending",
    val progress: JsonObject = JsonObject(emptyMap()),
    val findings: List<JsonElement> = emptyList(),
    @SerialName("created_at") val createdAt: Double = 0.0,
)

@Serializable
data class ChannelBindingsResponse(
    val bindings: List<ChannelBinding> = emptyList(),
)

@Serializable
data class ChannelBinding(
    val id: String = "",
    @SerialName("agent_id") val agentId: String = "",
    @SerialName("channel_type") val channelType: String = "",
    val config: JsonObject = JsonObject(emptyMap()),
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("routing_mode") val routingMode: String = "dedicated",
)

@Serializable
data class TemplatesResponse(
    val templates: List<AgentTemplate> = emptyList(),
)

@Serializable
data class AgentTemplate(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val source: String = "built-in",
    @SerialName("agent_type") val agentType: String = "orchestrator",
)

@Serializable
data class PersistedToolCall(
    val tool: String = "",
    val arguments: String = "",
    val result: String? = null,
    val success: Boolean? = null,
    val latency: Double? = null,
)

@Serializable
data class AgentMessagesResponse(
    val messages: List<AgentMessage> = emptyList(),
)

@Serializable
data class AgentMessage(
    val id: String = "",
    @SerialName("agent_id") val agentId: String = "",
    val direction: String = "user_to_agent",
    val content: String = "",
    val mode: String = "immediate",
    val status: String = "delivered",
    @SerialName("created_at") val createdAt: Double = 0.0,
    @SerialName("tool_calls") val toolCalls: List<PersistedToolCall>? = null,
)

@Serializable
data class LearningLogResponse(
    @SerialName("learning_log") val learningLog: List<LearningLogEntry> = emptyList(),
)

@Serializable
data class LearningLogEntry(
    val id: String = "",
    @SerialName("agent_id") val agentId: String = "",
    @SerialName("event_type") val eventType: String = "",
    val description: String = "",
    val data: JsonObject = JsonObject(emptyMap()),
    @SerialName("created_at") val createdAt: Double = 0.0,
)

@Serializable
data class AgentTracesResponse(
    val traces: List<AgentTrace> = emptyList(),
)

@Serializable
data class AgentTrace(
    val id: String = "",
    val outcome: String = "",
    val duration: Double = 0.0,
    @SerialName("started_at") val startedAt: Double = 0.0,
    val steps: Int = 0,
    @SerialName("error_message") val errorMessage: String? = null,
)

@Serializable
data class AgentTraceDetailStep(
    @SerialName("step_type") val stepType: String = "",
    val input: JsonElement? = null,
    val output: String = "",
    val duration: Double = 0.0,
    val metadata: JsonObject = JsonObject(emptyMap()),
)

@Serializable
data class AgentTraceDetail(
    val id: String = "",
    val agent: String = "",
    val outcome: String = "",
    val duration: Double = 0.0,
    @SerialName("started_at") val startedAt: Double = 0.0,
    val steps: List<AgentTraceDetailStep> = emptyList(),
)

@Serializable
data class RecoverResponse(
    val recovered: Boolean = false,
    val checkpoint: JsonElement? = null,
)

@Serializable
data class ToolsResponse(
    val tools: List<ToolInfo> = emptyList(),
)

@Serializable
data class ToolInfo(
    val name: String = "",
    val description: String = "",
    val category: String = "",
    val source: String = "tool",
    @SerialName("requires_credentials") val requiresCredentials: Boolean = false,
    @SerialName("credential_keys") val credentialKeys: List<String> = emptyList(),
    val configured: Boolean = false,
)

@Serializable
data class AgentEvent(
    val type: String = "",
    val timestamp: Double = 0.0,
    val data: JsonObject = JsonObject(emptyMap()),
)

// ── Approvals ─────────────────────────────────────────────────────────────

@Serializable
data class PendingApprovalsResponse(
    val actions: List<PendingApproval> = emptyList(),
)

@Serializable
data class PendingApproval(
    val id: String = "",
    @SerialName("action_type") val actionType: String = "",
    val description: String = "",
    val payload: JsonObject = JsonObject(emptyMap()),
    @SerialName("permission_key") val permissionKey: String = "",
    val tier: String = "medium",
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("expires_at") val expiresAt: String = "",
)

// ── Connectors & Data Sources ─────────────────────────────────────────────

@Serializable
data class OAuthSetupInfo(
    val provider: String = "",
    @SerialName("setup_url") val setupUrl: String = "",
    @SerialName("setup_hint") val setupHint: String = "",
    @SerialName("has_credentials") val hasCredentials: Boolean = false,
)

@Serializable
data class ConnectorsResponse(
    val connectors: List<ConnectorInfo> = emptyList(),
)

@Serializable
data class ConnectorInfo(
    @SerialName("connector_id") val connectorId: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("auth_type") val authType: String = "oauth",
    val connected: Boolean = false,
    @SerialName("auth_url") val authUrl: String? = null,
    @SerialName("mcp_tools") val mcpTools: List<String> = emptyList(),
    val chunks: Int = 0,
    @SerialName("oauth_setup") val oauthSetup: OAuthSetupInfo? = null,
)

@Serializable
data class SyncStatus(
    val state: String = "idle", // "idle" | "syncing" | "stopping" | "paused" | "error"
    @SerialName("items_synced") val itemsSynced: Int = 0,
    @SerialName("items_total") val itemsTotal: Int = 0,
    @SerialName("new_items_synced") val newItemsSynced: Int? = null,
    @SerialName("oldest_item_date") val oldestItemDate: String? = null,
    @SerialName("last_sync") val lastSync: String? = null,
    val error: String? = null,
)

@Serializable
data class ConnectRequest(
    val path: String? = null,
    val token: String? = null,
    val code: String? = null,
    val email: String? = null,
    val password: String? = null,
    val host: String? = null,
    val port: Int? = null,
    val security: String? = null,
)

@Serializable
data class ConnectResponse(
    @SerialName("connector_id") val connectorId: String = "",
    val connected: Boolean = false,
    val status: String = "disconnected",
    @SerialName("oauth_start") val oauthStart: String? = null,
    @SerialName("sync_status") val syncStatus: String? = null,
)

@Serializable
data class IngestResponse(
    @SerialName("chunks_added") val chunksAdded: Int = 0,
    val source: String = "upload",
)

@Serializable
data class SendBlueVerifyResponse(
    val valid: Boolean = false,
    val numbers: List<String> = emptyList(),
)

@Serializable
data class SendBlueHealthResponse(
    @SerialName("channel_connected") val channelConnected: Boolean = false,
    @SerialName("bridge_wired") val bridgeWired: Boolean = false,
    val ready: Boolean = false,
)

// ── Memory Types ──────────────────────────────────────────────────────────

@Serializable
data class MemoryStats(
    val entries: Int = 0,
    val backend: String = "sqlite",
)

@Serializable
data class MemoryConfig(
    val backend: String = "sqlite",
    val available: Boolean = true,
    val detail: String? = null,
    @SerialName("context_from_memory") val contextFromMemory: Boolean = true,
    @SerialName("context_top_k") val contextTopK: Int = 5,
    @SerialName("context_min_score") val contextMinScore: Double = 0.3,
    @SerialName("context_max_tokens") val contextMaxTokens: Int = 2048,
)

@Serializable
data class MemorySearchResponse(
    val results: List<MemorySearchResult> = emptyList(),
)

@Serializable
data class MemorySearchResult(
    val content: String = "",
    val score: Double = 0.0,
    val metadata: JsonObject = JsonObject(emptyMap()),
)

@Serializable
data class MemoryIndexResponse(
    @SerialName("chunks_indexed") val chunksIndexed: Int = 0,
    val note: String? = null,
)

// ── Analytics / Opt-In ────────────────────────────────────────────────────

@Serializable
data class AnalyticsIdentity(
    val enabled: Boolean = false,
    @SerialName("anon_id") val anonId: String = "",
)

// ── Logs ──────────────────────────────────────────────────────────────────

data class LogEntry(
    val timestamp: Long = System.currentTimeMillis(),
    val level: String = "info", // "info" | "warn" | "error"
    val category: String = "server", // "server" | "model" | "chat" | "tool"
    val message: String,
)

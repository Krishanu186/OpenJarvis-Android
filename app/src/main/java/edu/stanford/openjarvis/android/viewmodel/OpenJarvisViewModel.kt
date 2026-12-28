package edu.stanford.openjarvis.android.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import edu.stanford.openjarvis.android.OpenJarvisApp
import edu.stanford.openjarvis.android.data.model.AgentEvent
import edu.stanford.openjarvis.android.data.model.AgentMessage
import edu.stanford.openjarvis.android.data.model.AgentTask
import edu.stanford.openjarvis.android.data.model.AgentTemplate
import edu.stanford.openjarvis.android.data.model.AgentTrace
import edu.stanford.openjarvis.android.data.model.AgentTraceDetail
import edu.stanford.openjarvis.android.data.model.AppSettings
import edu.stanford.openjarvis.android.data.model.AudioMeta
import edu.stanford.openjarvis.android.data.model.ChannelBinding
import edu.stanford.openjarvis.android.data.model.ChatMessage
import edu.stanford.openjarvis.android.data.model.ChatStreamEvent
import edu.stanford.openjarvis.android.data.model.ConnectRequest
import edu.stanford.openjarvis.android.data.model.ConnectResponse
import edu.stanford.openjarvis.android.data.model.ConnectorInfo
import edu.stanford.openjarvis.android.data.model.Conversation
import edu.stanford.openjarvis.android.data.model.EnergyData
import edu.stanford.openjarvis.android.data.model.LearningLogEntry
import edu.stanford.openjarvis.android.data.model.LiveEnergyMetrics
import edu.stanford.openjarvis.android.data.model.LogEntry
import edu.stanford.openjarvis.android.data.model.ManagedAgent
import edu.stanford.openjarvis.android.data.model.MemoryConfig
import edu.stanford.openjarvis.android.data.model.MemorySearchResult
import edu.stanford.openjarvis.android.data.model.MemoryStats
import edu.stanford.openjarvis.android.data.model.MessageTelemetry
import edu.stanford.openjarvis.android.data.model.ModelInfo
import edu.stanford.openjarvis.android.data.model.PendingApproval
import edu.stanford.openjarvis.android.data.model.ResearchSearchTrace
import edu.stanford.openjarvis.android.data.model.ResearchSource
import edu.stanford.openjarvis.android.data.model.ResearchStreamEvent
import edu.stanford.openjarvis.android.data.model.SavingsData
import edu.stanford.openjarvis.android.data.model.ServerInfo
import edu.stanford.openjarvis.android.data.model.SpeechHealth
import edu.stanford.openjarvis.android.data.model.StreamState
import edu.stanford.openjarvis.android.data.model.SyncStatus
import edu.stanford.openjarvis.android.data.model.TelemetryStats
import edu.stanford.openjarvis.android.data.model.ThemeMode
import edu.stanford.openjarvis.android.data.model.TokenUsage
import edu.stanford.openjarvis.android.data.model.ToolCallInfo
import edu.stanford.openjarvis.android.data.model.ToolInfo
import edu.stanford.openjarvis.android.data.model.TraceSummary
import edu.stanford.openjarvis.android.data.model.TtsHealth
import edu.stanford.openjarvis.android.data.model.ChatMode
import edu.stanford.openjarvis.android.data.model.GmailMessageDetail
import edu.stanford.openjarvis.android.data.model.GmailMessageSummary
import edu.stanford.openjarvis.android.data.model.GoogleTokenBundle
import edu.stanford.openjarvis.android.data.model.LocalAiUiState
import edu.stanford.openjarvis.android.data.model.LocalModelInstallStatus
import edu.stanford.openjarvis.android.data.model.LocalRuntimeState
import edu.stanford.openjarvis.android.data.remote.ApiHttpException
import edu.stanford.openjarvis.android.util.AudioPlayerHelper
import edu.stanford.openjarvis.android.util.AudioRecorderHelper
import edu.stanford.openjarvis.android.util.OpenJarvisUtils
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val conversations: List<Conversation> = emptyList(),
    val activeConversationId: String? = null,
    val streamState: StreamState = StreamState(),
    val deepResearch: Boolean = false,

    // Server & Models
    val apiReachable: Boolean? = null,
    val serverInfo: ServerInfo? = null,
    val models: List<ModelInfo> = emptyList(),
    val modelsLoading: Boolean = false,
    val selectedModel: String = "",
    val modelPulling: String? = null,
    val modelDeleting: String? = null,
    val modelError: String? = null,
    val modelSuccess: String? = null,

    // Telemetry & Savings
    val savings: SavingsData? = null,
    val energy: EnergyData? = null,
    val liveEnergy: LiveEnergyMetrics? = null,
    val telemetryStats: TelemetryStats? = null,
    val traces: List<TraceSummary> = emptyList(),
    val tracesError: String? = null,
    val telemetryError: String? = null,

    // Speech
    val speechHealth: SpeechHealth = SpeechHealth(),
    val ttsHealth: TtsHealth = TtsHealth(),
    val isRecording: Boolean = false,
    val isTranscribing: Boolean = false,
    val speakingMessageId: String? = null,
    val playingAudioMessageId: String? = null,

    // Connectors & Data Sources
    val connectors: List<ConnectorInfo> = emptyList(),
    val connectorsLoading: Boolean = false,
    val connectorsError: String? = null,
    val syncStatuses: Map<String, SyncStatus> = emptyMap(),
    val corpusSyncing: Boolean = false,
    val corpusItemsSynced: Int = 0,

    // Memory
    val memoryStats: MemoryStats? = null,
    val memoryConfig: MemoryConfig? = null,
    val memoryError: String? = null,
    val memoryResults: List<MemorySearchResult> = emptyList(),
    val memorySearching: Boolean = false,

    // Agents
    val managedAgents: List<ManagedAgent> = emptyList(),
    val agentsLoading: Boolean = false,
    val agentManagerAvailable: Boolean? = null,
    val selectedAgentId: String? = null,
    val templates: List<AgentTemplate> = emptyList(),
    val availableTools: List<ToolInfo> = emptyList(),
    val agentTasks: List<AgentTask> = emptyList(),
    val agentChannels: List<ChannelBinding> = emptyList(),
    val agentMessages: List<AgentMessage> = emptyList(),
    val agentLearningLog: List<LearningLogEntry> = emptyList(),
    val agentTraces: List<AgentTrace> = emptyList(),
    val selectedAgentTraceDetail: AgentTraceDetail? = null,
    val agentStreamingContent: String = "",
    val agentStreaming: Boolean = false,
    val agentStreamingPhase: String = "",
    val agentStreamingTools: List<ToolCallInfo> = emptyList(),
    val agentEvents: List<AgentEvent> = emptyList(),

    // Approvals
    val pendingApprovals: List<PendingApproval> = emptyList(),
    val processingApprovalIds: Set<String> = emptySet(),

    // Logs
    val logEntries: List<LogEntry> = emptyList(),

    // Google Account & Gmail (Phase 8)
    val googleAccount: GoogleTokenBundle = GoogleTokenBundle(),
    val googleSigningIn: Boolean = false,
    val gmailMessages: List<GmailMessageSummary> = emptyList(),
    val selectedGmailMessage: GmailMessageDetail? = null,
    val gmailLoading: Boolean = false,
    val gmailSending: Boolean = false,
    val gmailError: String? = null,
    val gmailCurrentLabel: String = "INBOX",
    val gmailCurrentQuery: String = "",

    // Local LLM (Phase 9)
    val localAi: LocalAiUiState = LocalAiUiState(),

    // UI overlays
    val modelPickerOpen: Boolean = false,
    val systemPanelSheetOpen: Boolean = false,
    val approvalsSheetOpen: Boolean = false,
    val optInModalOpen: Boolean = false,
) {
    val activeConversation: Conversation?
        get() = conversations.find { it.id == activeConversationId }

    val messages: List<ChatMessage>
        get() = activeConversation?.messages.orEmpty()

    val selectedAgent: ManagedAgent?
        get() = managedAgents.find { it.id == selectedAgentId }

    val hasRunningAgent: Boolean
        get() = managedAgents.any { it.status == "running" }

    val hasConnectedSources: Boolean
        get() = connectors.any { it.connected }
}

class OpenJarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as OpenJarvisApp
    private val repo = app.repository
    private val api = repo.api
    private val googleAuth = app.googleAuth
    private val gmailClient = app.gmailClient
    private val localModelManager = app.localModelManager
    private val localLlama = app.localLlamaRuntime

    private val audioRecorder = AudioRecorderHelper(application)
    private val audioPlayer = AudioPlayerHelper(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var streamJob: Job? = null
    private var agentStreamJob: Job? = null
    private var agentEventsJob: Job? = null
    private var corpusPollJob: Job? = null
    private var timerJob: Job? = null
    private var modelDownloadJob: Job? = null

    init {
        viewModelScope.launch {
            val initialSettings = repo.settingsFlow.first()
            applySettingsToApp(initialSettings)
            val savedGoogle = googleAuth.currentBundle()
            _uiState.update { it.copy(settings = initialSettings, googleAccount = savedGoogle) }
            refreshLocalAiStatus()

            // Observe settings changes
            launch {
                repo.settingsFlow.collect { s ->
                    applySettingsToApp(s)
                    _uiState.update { it.copy(settings = s) }
                }
            }

            // Observe conversations from Room
            launch {
                repo.conversationsFlow.collect { convs ->
                    _uiState.update { state ->
                        val activeId = state.activeConversationId
                            ?.takeIf { id -> convs.any { it.id == id } }
                            ?: convs.firstOrNull()?.id
                        state.copy(conversations = convs, activeConversationId = activeId)
                    }
                }
            }

            launch {
                val savedActive = repo.activeConversationIdFlow.first()
                if (savedActive != null) {
                    _uiState.update { it.copy(activeConversationId = savedActive) }
                }
            }

            // Initial backend discovery
            refreshAll()

            // Periodic background polling (low battery impact: 30s health/savings/agents, 10s approvals)
            launch {
                while (isActive) {
                    delay(30_000L)
                    checkHealth()
                    refreshSavingsAndInfo()
                    refreshManagedAgents(silent = true)
                }
            }
            launch {
                while (isActive) {
                    delay(10_000L)
                    if (_uiState.value.apiReachable != false) {
                        refreshApprovals()
                    }
                }
            }
        }
    }

    private fun applySettingsToApp(s: AppSettings) {
        app.currentApiUrl = s.apiUrl
        app.currentApiKey = s.apiKey
        app.currentTimeZone = s.timeZone
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    fun addLog(level: String, category: String, message: String) {
        val entry = LogEntry(
            timestamp = System.currentTimeMillis(),
            level = level,
            category = category,
            message = message,
        )
        _uiState.update { it.copy(logEntries = (it.logEntries.takeLast(499) + entry)) }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logEntries = emptyList()) }
    }

    // ── Refresh / Health ──────────────────────────────────────────────────

    fun refreshAll() {
        viewModelScope.launch {
            val ok = api.checkHealth()
            _uiState.update { it.copy(apiReachable = ok) }
            addLog(
                if (ok) "info" else "warn",
                "server",
                if (ok) "Connected to ${app.currentApiUrl}" else "Cannot reach ${app.currentApiUrl}",
            )
            if (ok) {
                launch { refreshModels() }
                launch { refreshSavingsAndInfo() }
                launch { refreshDashboard() }
                launch { refreshConnectors() }
                launch { refreshManagedAgents(silent = true) }
                launch { refreshApprovals() }
                launch { refreshSpeechHealth() }
            }
        }
    }

    fun checkHealth() {
        viewModelScope.launch {
            val ok = api.checkHealth()
            _uiState.update { it.copy(apiReachable = ok) }
        }
    }

    fun refreshSavingsAndInfo() {
        viewModelScope.launch {
            runCatching { api.fetchServerInfo() }.onSuccess { info ->
                _uiState.update { it.copy(serverInfo = info) }
            }
            runCatching { api.fetchSavings() }.onSuccess { sav ->
                _uiState.update { it.copy(savings = sav) }
            }
        }
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            runCatching { api.fetchEnergy() }
                .onSuccess { e -> _uiState.update { it.copy(energy = e, telemetryError = null) } }
                .onFailure { _uiState.update { it.copy(telemetryError = "Cannot connect to telemetry endpoint") } }
            runCatching { api.fetchTelemetryStats() }
                .onSuccess { st -> _uiState.update { it.copy(telemetryStats = st) } }
            runCatching { api.fetchTraces(50) }
                .onSuccess { tr -> _uiState.update { it.copy(traces = tr, tracesError = null) } }
                .onFailure { _uiState.update { it.copy(tracesError = "Cannot load traces") } }
            runCatching { api.fetchSavings() }
                .onSuccess { sav -> _uiState.update { it.copy(savings = sav) } }
        }
    }

    fun refreshSpeechHealth() {
        viewModelScope.launch {
            val stt = api.fetchSpeechHealth()
            val tts = api.fetchTtsHealth()
            _uiState.update { it.copy(speechHealth = stt, ttsHealth = tts) }
        }
    }

    // ── Models ────────────────────────────────────────────────────────────

    fun refreshModels() {
        viewModelScope.launch {
            _uiState.update { it.copy(modelsLoading = true, modelError = null) }
            runCatching { api.fetchModels() }
                .onSuccess { list ->
                    _uiState.update { state ->
                        val chatModels = list.filterNot { OpenJarvisUtils.isEmbedOnlyModel(it.id) }
                        val currentValid = state.selectedModel.isNotBlank() &&
                            !OpenJarvisUtils.isEmbedOnlyModel(state.selectedModel) &&
                            list.any { it.id == state.selectedModel }
                        val preferred = when {
                            currentValid -> state.selectedModel
                            state.settings.defaultModel.isNotBlank() &&
                                chatModels.any { it.id == state.settings.defaultModel } -> state.settings.defaultModel
                            chatModels.isNotEmpty() -> chatModels.first().id
                            else -> list.firstOrNull { !OpenJarvisUtils.isEmbedOnlyModel(it.id) }?.id.orEmpty()
                        }
                        state.copy(
                            models = list,
                            modelsLoading = false,
                            selectedModel = preferred,
                        )
                    }
                    addLog("info", "model", "Loaded ${list.size} models")
                }
                .onFailure { err ->
                    _uiState.update { it.copy(modelsLoading = false, modelError = err.message) }
                }
        }
    }

    fun selectModel(modelId: String) {
        val prev = _uiState.value.selectedModel
        _uiState.update { it.copy(selectedModel = modelId, modelPickerOpen = false) }
        if (modelId != prev) {
            // Match desktop: cancel in-flight stream when switching models mid-generation
            if (_uiState.value.streamState.isStreaming) {
                stopStreaming()
            }
            addLog("info", "model", "Switched model to $modelId")
        }
    }

    fun pullModel(modelName: String) {
        val trimmed = modelName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(modelPulling = trimmed, modelError = null, modelSuccess = null) }
            runCatching { api.pullModel(trimmed) }
                .onSuccess {
                    addLog("info", "model", "Downloaded $trimmed")
                    _uiState.update { it.copy(modelPulling = null, modelSuccess = trimmed, selectedModel = trimmed) }
                    emitToast("Downloaded $trimmed")
                    refreshModels()
                }
                .onFailure { err ->
                    val msg = err.message ?: "Download failed"
                    addLog("error", "model", "Failed to download $trimmed: $msg")
                    _uiState.update { it.copy(modelPulling = null, modelError = msg) }
                }
        }
    }

    fun deleteModel(modelName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(modelDeleting = modelName, modelError = null) }
            runCatching { api.deleteModel(modelName) }
                .onSuccess {
                    addLog("info", "model", "Deleted $modelName")
                    emitToast("Deleted $modelName")
                    _uiState.update { it.copy(modelDeleting = null) }
                    refreshModels()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(modelDeleting = null, modelError = err.message ?: "Delete failed") }
                }
        }
    }

    // ── Conversations ─────────────────────────────────────────────────────

    fun createNewConversation(): String {
        if (_uiState.value.activeConversation?.messages?.isEmpty() == true) {
            return _uiState.value.activeConversation!!.id
        }
        val model = _uiState.value.selectedModel.ifBlank { "default" }
        val conv = Conversation(
            id = OpenJarvisUtils.generateId(),
            title = "New chat",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            model = model,
            messages = emptyList(),
        )
        viewModelScope.launch {
            repo.upsertConversation(conv)
            repo.setActiveConversationId(conv.id)
        }
        _uiState.update {
            it.copy(
                conversations = listOf(conv) + it.conversations.filterNot { c -> c.id == conv.id },
                activeConversationId = conv.id,
            )
        }
        return conv.id
    }

    fun selectConversation(id: String) {
        _uiState.update { it.copy(activeConversationId = id) }
        viewModelScope.launch { repo.setActiveConversationId(id) }
    }

    fun deleteConversation(id: String) {
        val state = _uiState.value
        if (state.streamState.isStreaming && state.streamState.conversationId == id) return
        viewModelScope.launch { repo.deleteConversation(id) }
        _uiState.update { s ->
            val remaining = s.conversations.filterNot { it.id == id }
            val newActive = if (s.activeConversationId == id) remaining.firstOrNull()?.id else s.activeConversationId
            s.copy(conversations = remaining, activeConversationId = newActive)
        }
    }

    private suspend fun persistConversation(conv: Conversation) {
        repo.upsertConversation(conv)
    }

    private fun updateConversationInState(convId: String, transform: (Conversation) -> Conversation): Conversation? {
        var updated: Conversation? = null
        _uiState.update { state ->
            val nextList = state.conversations.map { c ->
                if (c.id == convId) {
                    val u = transform(c)
                    updated = u
                    u
                } else c
            }.sortedByDescending { it.updatedAt }
            state.copy(conversations = nextList)
        }
        return updated
    }

    // ── Chat & Deep Research Streaming ────────────────────────────────────

    fun setDeepResearch(enabled: Boolean) {
        _uiState.update { it.copy(deepResearch = enabled) }
        corpusPollJob?.cancel()
        if (enabled) {
            corpusPollJob = viewModelScope.launch {
                while (isActive) {
                    val connected = runCatching { api.listConnectors() }
                        .getOrDefault(emptyList())
                        .filter { it.connected }
                    var syncing = false
                    var totalItems = 0
                    connected.forEach { c ->
                        runCatching { api.getSyncStatus(c.connectorId) }.onSuccess { s ->
                            if (s.state == "syncing") syncing = true
                            totalItems += s.itemsSynced
                        }
                    }
                    _uiState.update { it.copy(corpusSyncing = syncing, corpusItemsSynced = totalItems) }
                    delay(5_000L)
                }
            }
        } else {
            _uiState.update { it.copy(corpusSyncing = false, corpusItemsSynced = 0) }
        }
    }

    fun stopStreaming() {
        localLlama.stopGeneration()
        streamJob?.cancel()
        streamJob = null
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(streamState = StreamState(), liveEnergy = null) }
    }

    fun sendChatMessage(rawText: String) {
        val content = rawText.trim()
        val currentState = _uiState.value
        if (content.isEmpty() || currentState.streamState.isStreaming) return

        val chatMode = currentState.localAi.chatMode
        val isResearch = currentState.deepResearch && chatMode == ChatMode.SERVER
        val model = when (chatMode) {
            ChatMode.LOCAL_DEVICE -> currentState.localAi.selectedSpec.filename
            ChatMode.LOCAL_TERMUX -> "termux-llama-server"
            ChatMode.SERVER -> currentState.selectedModel.ifBlank { currentState.serverInfo?.model.orEmpty() }
        }
        if (chatMode == ChatMode.LOCAL_DEVICE && currentState.localAi.runtimeState != LocalRuntimeState.LOADED) {
            emitToast("Local model is not loaded. Open Local AI to load ${currentState.localAi.selectedSpec.displayName}.")
            return
        }
        if (chatMode == ChatMode.SERVER && !isResearch && model.isBlank()) {
            emitToast("Pick a model first")
            _uiState.update { it.copy(modelPickerOpen = true) }
            return
        }

        val convId = currentState.activeConversationId ?: createNewConversation()
        val userMsg = ChatMessage(
            id = OpenJarvisUtils.generateId(),
            role = "user",
            content = content,
            timestamp = System.currentTimeMillis(),
        )
        val assistantMsgId = OpenJarvisUtils.generateId()
        val assistantPlaceholder = ChatMessage(
            id = assistantMsgId,
            role = "assistant",
            content = "",
            timestamp = System.currentTimeMillis(),
            isResearch = isResearch,
        )

        val apiHistory = mutableListOf<Pair<String, String>>()
        val updatedConv = updateConversationInState(convId) { c ->
            val withUser = c.messages + userMsg
            withUser.forEach { m -> apiHistory.add(m.role to m.content) }
            c.copy(
                title = if (c.title == "New chat") content.take(50) + if (content.length > 50) "..." else "" else c.title,
                updatedAt = System.currentTimeMillis(),
                messages = withUser + assistantPlaceholder,
            )
        } ?: run {
            val fresh = Conversation(
                id = convId,
                title = content.take(50),
                model = model.ifBlank { "default" },
                messages = listOf(userMsg, assistantPlaceholder),
            )
            apiHistory.add("user" to content)
            _uiState.update {
                it.copy(conversations = listOf(fresh) + it.conversations, activeConversationId = convId)
            }
            fresh
        }

        viewModelScope.launch { persistConversation(updatedConv) }

        val startTime = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                streamState = StreamState(
                    conversationId = convId,
                    isStreaming = true,
                    phase = when {
                        chatMode == ChatMode.LOCAL_DEVICE -> "Running offline on device..."
                        chatMode == ChatMode.LOCAL_TERMUX -> "Running on Termux..."
                        isResearch -> "Researching..."
                        else -> "Generating..."
                    },
                    elapsedMs = 0L,
                )
            )
        }
        addLog(
            "info",
            "chat",
            if (isResearch) "Research: \"${content.take(80)}\"" else "[$chatMode] Request: \"${content.take(80)}\" → $model",
        )

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(100L)
                _uiState.update { s ->
                    s.copy(streamState = s.streamState.copy(elapsedMs = System.currentTimeMillis() - startTime))
                }
            }
        }

        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            var accumulated = ""
            var usage: TokenUsage? = null
            var routedEngine: String? = null
            var complexityScore: Double? = null
            var complexityTier: String? = null
            var suggestedMaxTokens: Int? = null
            var audioMeta: AudioMeta? = null
            var ttftMs: Double? = null
            val toolCalls = mutableListOf<ToolCallInfo>()
            val researchTraces = mutableListOf<ResearchSearchTrace>()
            val sourcesByRef = linkedMapOf<Int, ResearchSource>()
            var lastFlush = 0L

            fun flushAssistant(force: Boolean = false) {
                val now = System.currentTimeMillis()
                if (!force && now - lastFlush < 75L) return
                lastFlush = now
                val saved = updateConversationInState(convId) { c ->
                    val msgs = c.messages.toMutableList()
                    val idx = msgs.indexOfLast { it.id == assistantMsgId }
                    if (idx >= 0) {
                        msgs[idx] = msgs[idx].copy(
                            content = accumulated,
                            toolCalls = toolCalls.toList(),
                            researchTraces = researchTraces.toList(),
                            researchSources = sourcesByRef.values.sortedBy { it.ref },
                            usage = usage,
                            audio = audioMeta,
                        )
                    }
                    c.copy(updatedAt = now, messages = msgs)
                }
                if (force && saved != null) {
                    launch { persistConversation(saved) }
                }
            }

            try {
                if (chatMode == ChatMode.LOCAL_DEVICE) {
                    routedEngine = "llama.cpp-local"
                    _uiState.update { it.copy(localAi = it.localAi.copy(runtimeState = LocalRuntimeState.GENERATING)) }
                    localLlama.generateChatStream(
                        messages = apiHistory,
                        maxTokens = currentState.settings.maxTokens.coerceIn(64, 1024),
                        temperature = currentState.localAi.temperature,
                    ).collect { token ->
                        if (ttftMs == null) ttftMs = (System.currentTimeMillis() - startTime).toDouble()
                        accumulated += token
                        _uiState.update { it.copy(streamState = it.streamState.copy(content = accumulated, phase = "")) }
                        flushAssistant()
                    }
                    _uiState.update {
                        it.copy(localAi = it.localAi.copy(runtimeState = if (localLlama.isModelLoaded()) LocalRuntimeState.LOADED else LocalRuntimeState.UNLOADED))
                    }
                } else if (chatMode == ChatMode.LOCAL_TERMUX) {
                    routedEngine = "termux-llama-server"
                    localLlama.streamTermuxServer(
                        baseUrl = currentState.localAi.termuxServerUrl,
                        messages = apiHistory,
                        maxTokens = currentState.settings.maxTokens.coerceIn(64, 2048),
                        temperature = currentState.localAi.temperature,
                    ).collect { token ->
                        if (ttftMs == null) ttftMs = (System.currentTimeMillis() - startTime).toDouble()
                        accumulated += token
                        _uiState.update { it.copy(streamState = it.streamState.copy(content = accumulated, phase = "")) }
                        flushAssistant()
                    }
                } else if (isResearch) {
                    api.streamResearch(content, model.takeIf { it.isNotBlank() }).collect { ev ->
                        when (ev) {
                            is ResearchStreamEvent.SearchCall -> {
                                val trace = ResearchSearchTrace(
                                    id = OpenJarvisUtils.generateId(),
                                    query = ev.query,
                                    person = ev.person,
                                    timeRange = ev.timeRange,
                                    status = "pending",
                                )
                                researchTraces.add(trace)
                                _uiState.update { it.copy(streamState = it.streamState.copy(phase = "Searching: ${ev.query}")) }
                                addLog("info", "tool", "Search: \"${ev.query}\"")
                                flushAssistant(force = true)
                            }
                            is ResearchStreamEvent.SearchResult -> {
                                val idx = researchTraces.indexOfLast { it.status == "pending" }
                                if (idx >= 0) {
                                    researchTraces[idx] = researchTraces[idx].copy(
                                        status = "complete",
                                        numHits = ev.numHits,
                                        topTitles = ev.topTitles,
                                    )
                                }
                                ev.sources.forEach { src ->
                                    if (!sourcesByRef.containsKey(src.ref)) sourcesByRef[src.ref] = src
                                }
                                flushAssistant(force = true)
                            }
                            is ResearchStreamEvent.Synthesis -> {
                                if (ttftMs == null) ttftMs = (System.currentTimeMillis() - startTime).toDouble()
                                accumulated += ev.text
                                _uiState.update { it.copy(streamState = it.streamState.copy(content = accumulated, phase = "")) }
                                flushAssistant()
                            }
                            is ResearchStreamEvent.SystemMetrics -> {
                                _uiState.update {
                                    it.copy(liveEnergy = LiveEnergyMetrics(ev.powerW, ev.energyJ, ev.durationS))
                                }
                            }
                            is ResearchStreamEvent.Error -> {
                                accumulated = if (accumulated.isNotBlank()) {
                                    "$accumulated\n\n**Research stopped:** ${ev.message}"
                                } else {
                                    "**Research failed:** ${ev.message}"
                                }
                                addLog("error", "chat", "Deep Research error: ${ev.message}")
                                emitToast(ev.message)
                                flushAssistant(force = true)
                            }
                            is ResearchStreamEvent.Done -> {
                                if (ev.usage != null) {
                                    usage = ev.usage
                                    incrementLocalSavings(ev.usage)
                                }
                            }
                        }
                    }
                } else {
                    val s = _uiState.value.settings
                    api.streamChat(model, apiHistory, s.temperature, s.maxTokens).collect { ev ->
                        when (ev) {
                            ChatStreamEvent.AgentTurnStart -> {
                                _uiState.update { it.copy(streamState = it.streamState.copy(phase = "Agent thinking...")) }
                            }
                            ChatStreamEvent.InferenceStart -> {
                                _uiState.update { it.copy(streamState = it.streamState.copy(phase = "Generating...")) }
                            }
                            is ChatStreamEvent.ToolCallStart -> {
                                val tc = ToolCallInfo(
                                    id = OpenJarvisUtils.generateId(),
                                    tool = ev.tool,
                                    arguments = ev.arguments,
                                    status = "running",
                                )
                                toolCalls.add(tc)
                                _uiState.update {
                                    it.copy(streamState = it.streamState.copy(phase = "Calling ${ev.tool}...", activeToolCalls = toolCalls.toList()))
                                }
                                addLog("info", "tool", "Calling ${ev.tool}")
                                flushAssistant(force = true)
                            }
                            is ChatStreamEvent.ToolCallEnd -> {
                                val idx = toolCalls.indexOfFirst { it.tool == ev.tool && it.status == "running" }
                                if (idx >= 0) {
                                    toolCalls[idx] = toolCalls[idx].copy(
                                        status = if (ev.success) "success" else "error",
                                        latency = ev.latency,
                                        result = ev.result,
                                    )
                                }
                                _uiState.update {
                                    it.copy(streamState = it.streamState.copy(phase = "Generating...", activeToolCalls = toolCalls.toList()))
                                }
                                flushAssistant(force = true)
                            }
                            is ChatStreamEvent.ToolProgress -> {
                                _uiState.update { it.copy(streamState = it.streamState.copy(phase = ev.label)) }
                            }
                            is ChatStreamEvent.Meta -> {
                                if (ev.usage != null) usage = ev.usage
                                if (ev.engine != null) routedEngine = ev.engine
                                if (ev.complexityScore != null) complexityScore = ev.complexityScore
                                if (ev.complexityTier != null) complexityTier = ev.complexityTier
                                if (ev.suggestedMaxTokens != null) suggestedMaxTokens = ev.suggestedMaxTokens
                                if (ev.audioUrl != null) audioMeta = AudioMeta(ev.audioUrl)
                            }
                            is ChatStreamEvent.ContentDelta -> {
                                if (ttftMs == null) ttftMs = (System.currentTimeMillis() - startTime).toDouble()
                                accumulated += ev.delta
                                _uiState.update { it.copy(streamState = it.streamState.copy(content = accumulated, phase = "")) }
                                flushAssistant()
                            }
                            ChatStreamEvent.Done -> Unit
                        }
                    }
                }
            } catch (_: CancellationException) {
                if (accumulated.isBlank()) accumulated = "(Generation stopped)"
            } catch (e: Exception) {
                val msg = e.message ?: e.toString()
                if (accumulated.isBlank()) accumulated = "Error: $msg"
                addLog("error", "chat", "Stream error: $msg")
                emitToast(msg)
            } finally {
                if (accumulated.isBlank()) {
                    accumulated = "No response was generated. Please try again."
                }
                val totalMs = (System.currentTimeMillis() - startTime).toDouble().coerceAtLeast(1.0)
                val owner = _uiState.value.models.find { it.id == model }?.ownedBy
                val engineLabel = OpenJarvisUtils.resolveChatEngine(
                    routedEngine = routedEngine,
                    serverEngine = _uiState.value.serverInfo?.engine,
                    selectedModel = model,
                    selectedOwner = owner,
                )
                val telemetry = MessageTelemetry(
                    engine = engineLabel,
                    modelId = model,
                    totalMs = totalMs,
                    ttftMs = ttftMs,
                    tokensPerSec = usage?.completionTokens?.takeIf { it > 0 }?.let { it / (totalMs / 1000.0) },
                    complexityScore = complexityScore,
                    complexityTier = complexityTier,
                    suggestedMaxTokens = suggestedMaxTokens,
                )
                val finalConv = updateConversationInState(convId) { c ->
                    val msgs = c.messages.toMutableList()
                    val idx = msgs.indexOfLast { it.id == assistantMsgId }
                    if (idx >= 0) {
                        msgs[idx] = msgs[idx].copy(
                            content = accumulated,
                            toolCalls = toolCalls.toList(),
                            researchTraces = researchTraces.toList(),
                            researchSources = sourcesByRef.values.sortedBy { it.ref },
                            usage = usage,
                            telemetry = telemetry,
                            audio = audioMeta,
                        )
                    }
                    c.copy(updatedAt = System.currentTimeMillis(), messages = msgs)
                }
                if (finalConv != null) {
                    viewModelScope.launch { persistConversation(finalConv) }
                }
                timerJob?.cancel()
                timerJob = null
                _uiState.update { it.copy(streamState = StreamState()) }
                addLog("info", "chat", "Response: ${accumulated.length} chars")
                if (!isResearch) {
                    refreshSavingsAndInfo()
                } else {
                    viewModelScope.launch {
                        delay(1500L)
                        _uiState.update { it.copy(liveEnergy = null) }
                    }
                }
                // Autoplay TTS when enabled
                val settings = _uiState.value.settings
                if (settings.voiceOutputEnabled && settings.voiceAutoplay && _uiState.value.ttsHealth.available) {
                    val clean = OpenJarvisUtils.stripThinkTags(accumulated)
                    if (clean.isNotBlank()) speakMessage(assistantMsgId, clean)
                }
            }
        }
    }

    private fun incrementLocalSavings(usage: TokenUsage) {
        _uiState.update { state ->
            val cur = state.savings ?: SavingsData()
            val total = if (usage.totalTokens > 0) usage.totalTokens else usage.promptTokens + usage.completionTokens
            state.copy(
                savings = cur.copy(
                    totalCalls = cur.totalCalls + 1,
                    totalPromptTokens = cur.totalPromptTokens + usage.promptTokens,
                    totalCompletionTokens = cur.totalCompletionTokens + usage.completionTokens,
                    totalTokens = cur.totalTokens + total,
                )
            )
        }
    }

    // ── Speech Recording & Playback ───────────────────────────────────────

    fun startRecording() {
        runCatching {
            audioRecorder.startRecording()
            _uiState.update { it.copy(isRecording = true) }
        }.onFailure { err ->
            emitToast("Could not start microphone: ${err.message}")
        }
    }

    fun stopRecordingAndTranscribe(onText: (String) -> Unit) {
        val file = audioRecorder.stopRecording()
        _uiState.update { it.copy(isRecording = false) }
        if (file == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTranscribing = true) }
            runCatching { api.transcribeAudio(file) }
                .onSuccess { res ->
                    if (res.text.isNotBlank()) onText(res.text.trim())
                }
                .onFailure { err ->
                    emitToast(err.message ?: "Transcription failed")
                    addLog("error", "tool", "Transcription failed: ${err.message}")
                }
            file.delete()
            _uiState.update { it.copy(isTranscribing = false) }
        }
    }

    fun speakMessage(messageId: String, text: String) {
        if (_uiState.value.speakingMessageId == messageId) {
            audioPlayer.stop()
            _uiState.update { it.copy(speakingMessageId = null) }
            return
        }
        val clean = OpenJarvisUtils.stripThinkTags(text)
        if (clean.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(speakingMessageId = messageId) }
            runCatching { api.synthesizeSpeech(clean) }
                .onSuccess { bytes ->
                    audioPlayer.playBytes(messageId, bytes, "wav") {
                        _uiState.update { it.copy(speakingMessageId = null) }
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(speakingMessageId = null) }
                    emitToast(err.message ?: "Speech synthesis failed")
                }
        }
    }

    fun toggleMessageAudio(messageId: String, audioUrl: String) {
        if (_uiState.value.playingAudioMessageId == messageId) {
            audioPlayer.stop()
            _uiState.update { it.copy(playingAudioMessageId = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(playingAudioMessageId = messageId) }
            runCatching { api.fetchAuthenticatedBytes(audioUrl) }
                .onSuccess { bytes ->
                    val ext = audioUrl.substringAfterLast('.', "wav").substringBefore('?').ifBlank { "wav" }
                    audioPlayer.playBytes(messageId, bytes, ext) {
                        _uiState.update { it.copy(playingAudioMessageId = null) }
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(playingAudioMessageId = null) }
                    emitToast(err.message ?: "Failed to play audio")
                }
        }
    }

    // ── Data Sources & Connectors ─────────────────────────────────────────

    fun refreshConnectors() {
        viewModelScope.launch {
            _uiState.update { it.copy(connectorsLoading = true, connectorsError = null) }
            runCatching { api.listConnectors() }
                .onSuccess { list ->
                    _uiState.update { it.copy(connectors = list, connectorsLoading = false) }
                    list.filter { it.connected }.forEach { refreshSyncStatus(it.connectorId) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(connectorsLoading = false, connectorsError = err.message) }
                }
        }
    }

    fun refreshSyncStatus(connectorId: String) {
        viewModelScope.launch {
            runCatching { api.getSyncStatus(connectorId) }.onSuccess { status ->
                _uiState.update { it.copy(syncStatuses = it.syncStatuses + (connectorId to status)) }
            }
        }
    }

    fun connectSource(
        connectorId: String,
        request: ConnectRequest,
        onResult: (Result<ConnectResponse>) -> Unit,
    ) {
        viewModelScope.launch {
            val result = runCatching { api.connectSource(connectorId, request) }
            result.onSuccess { resp ->
                addLog("info", "tool", "Connector $connectorId status: ${resp.status}")
                refreshConnectors()
            }.onFailure { err ->
                addLog("error", "tool", "Connect $connectorId failed: ${err.message}")
            }
            onResult(result)
        }
    }

    fun disconnectSource(connectorId: String) {
        viewModelScope.launch {
            runCatching { api.disconnectSourceUntilComplete(connectorId) }
                .onSuccess {
                    emitToast("Disconnected $connectorId")
                    refreshConnectors()
                }
                .onFailure { err ->
                    emitToast(err.message ?: "Disconnect failed")
                }
        }
    }

    fun triggerSync(connectorId: String) {
        viewModelScope.launch {
            runCatching { api.triggerSync(connectorId) }
                .onSuccess {
                    emitToast("Sync started for $connectorId")
                    refreshSyncStatus(connectorId)
                    delay(2000L)
                    refreshSyncStatus(connectorId)
                }
                .onFailure { err ->
                    emitToast(err.message ?: "Sync failed")
                }
        }
    }

    fun connectorOAuthUrl(connectorId: String, oauthStartPath: String?): String =
        api.connectorOAuthStartUrl(connectorId, oauthStartPath)

    fun ingestPastedText(title: String, content: String, onDone: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { api.ingestPastedText(title, content).chunksAdded }
            result.onSuccess {
                emitToast("Added $it chunks to knowledge base")
                refreshConnectors()
            }.onFailure { err ->
                emitToast(err.message ?: "Paste ingest failed")
            }
            onDone(result)
        }
    }

    fun ingestDocumentUri(context: Context, uri: Uri, onDone: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                val resolver = context.contentResolver
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                var fileName = "document.txt"
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) fileName = c.getString(0) ?: fileName
                }
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not read selected file")
                api.ingestFile(fileName, bytes, mime).chunksAdded
            }
            result.onSuccess {
                emitToast("Uploaded & indexed $it chunks")
                refreshConnectors()
            }.onFailure { err ->
                emitToast(err.message ?: "Upload failed")
            }
            onDone(result)
        }
    }

    // ── Memory ────────────────────────────────────────────────────────────

    fun refreshMemory() {
        viewModelScope.launch {
            runCatching { api.getMemoryConfig() }
                .onSuccess { cfg -> _uiState.update { it.copy(memoryConfig = cfg) } }
            runCatching { api.getMemoryStats() }
                .onSuccess { st -> _uiState.update { it.copy(memoryStats = st, memoryError = null) } }
                .onFailure { err -> _uiState.update { it.copy(memoryError = err.message) } }
        }
    }

    fun searchMemory(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(memorySearching = true) }
            runCatching { api.searchMemory(query.trim(), _uiState.value.settings.memoryTopK) }
                .onSuccess { res -> _uiState.update { it.copy(memoryResults = res, memorySearching = false) } }
                .onFailure { err ->
                    _uiState.update { it.copy(memorySearching = false) }
                    emitToast(err.message ?: "Memory search failed")
                }
        }
    }

    fun storeMemory(content: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            runCatching { api.storeMemory(content) }
                .onSuccess {
                    emitToast("Saved to memory")
                    refreshMemory()
                    onDone(true)
                }
                .onFailure { err ->
                    emitToast(err.message ?: "Failed to store memory")
                    onDone(false)
                }
        }
    }

    fun indexMemoryPath(path: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { api.indexMemoryPath(path) }
                .onSuccess { res ->
                    val note = "Indexed ${res.chunksIndexed} chunks${res.note?.let { " — $it" } ?: ""}"
                    emitToast(note)
                    refreshMemory()
                    onDone(note)
                }
                .onFailure { err ->
                    val msg = err.message ?: "Index failed"
                    emitToast(msg)
                    onDone(msg)
                }
        }
    }

    // ── Agents ────────────────────────────────────────────────────────────

    fun refreshManagedAgents(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _uiState.update { it.copy(agentsLoading = true) }
            runCatching { api.fetchManagedAgents() }
                .onSuccess { list ->
                    _uiState.update { it.copy(managedAgents = list, agentsLoading = false, agentManagerAvailable = true) }
                }
                .onFailure { err ->
                    val unavailable = err is ApiHttpException && err.code == 404
                    _uiState.update {
                        it.copy(
                            agentsLoading = false,
                            agentManagerAvailable = if (unavailable) false else it.agentManagerAvailable,
                        )
                    }
                }
            if (!silent) {
                runCatching { api.fetchTemplates() }.onSuccess { t -> _uiState.update { it.copy(templates = t) } }
                runCatching { api.fetchAvailableTools() }.onSuccess { tools -> _uiState.update { it.copy(availableTools = tools) } }
            }
        }
    }

    fun selectAgent(agentId: String?) {
        _uiState.update {
            it.copy(
                selectedAgentId = agentId,
                selectedAgentTraceDetail = null,
                agentEvents = emptyList(),
            )
        }
        agentEventsJob?.cancel()
        if (agentId != null) {
            refreshAgentDetail(agentId)
            agentEventsJob = viewModelScope.launch {
                api.observeAgentEvents(agentId).collect { ev ->
                    _uiState.update { s -> s.copy(agentEvents = (s.agentEvents.takeLast(99) + ev)) }
                    if (ev.type.contains("status") || ev.type.contains("run") || ev.type.contains("complete")) {
                        refreshManagedAgents(silent = true)
                    }
                }
            }
        }
    }

    fun refreshAgentDetail(agentId: String) {
        viewModelScope.launch {
            runCatching { api.fetchAgentTasks(agentId) }.onSuccess { t -> _uiState.update { it.copy(agentTasks = t) } }
            runCatching { api.fetchAgentChannels(agentId) }.onSuccess { c -> _uiState.update { it.copy(agentChannels = c) } }
            runCatching { api.fetchAgentMessages(agentId) }.onSuccess { m -> _uiState.update { it.copy(agentMessages = m) } }
            runCatching { api.fetchLearningLog(agentId) }.onSuccess { l -> _uiState.update { it.copy(agentLearningLog = l) } }
            runCatching { api.fetchAgentTraces(agentId) }.onSuccess { tr -> _uiState.update { it.copy(agentTraces = tr) } }
        }
    }

    fun createAgent(
        name: String,
        agentType: String?,
        templateId: String?,
        instruction: String,
        scheduleType: String,
        scheduleValue: String,
        model: String,
        tools: List<String>,
        onDone: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val cfg = buildJsonObject {
                if (instruction.isNotBlank()) put("instruction", instruction)
                if (scheduleType.isNotBlank()) put("schedule_type", scheduleType)
                if (scheduleValue.isNotBlank()) put("schedule_value", scheduleValue)
                if (model.isNotBlank()) put("model", model)
                if (tools.isNotEmpty()) put("tools", kotlinx.serialization.json.JsonArray(tools.map { kotlinx.serialization.json.JsonPrimitive(it) }))
            }
            runCatching { api.createManagedAgent(name, agentType, templateId, cfg) }
                .onSuccess {
                    emitToast("Agent \"$name\" created")
                    refreshManagedAgents()
                    onDone(true)
                }
                .onFailure { err ->
                    emitToast(err.message ?: "Failed to create agent")
                    onDone(false)
                }
        }
    }

    fun updateAgentInstruction(agentId: String, instruction: String) {
        viewModelScope.launch {
            val existing = _uiState.value.managedAgents.find { it.id == agentId }?.config ?: JsonObject(emptyMap())
            val merged = buildJsonObject {
                existing.forEach { (k, v) -> put(k, v) }
                put("instruction", instruction)
            }
            runCatching { api.updateManagedAgent(agentId, config = merged) }
                .onSuccess {
                    emitToast("Instruction updated")
                    refreshManagedAgents(silent = true)
                }
                .onFailure { err -> emitToast(err.message ?: "Failed to update agent") }
        }
    }

    fun runAgent(id: String) = agentAction("Started agent") { api.runManagedAgent(id) }
    fun pauseAgent(id: String) = agentAction("Paused agent") { api.pauseManagedAgent(id) }
    fun resumeAgent(id: String) = agentAction("Resumed agent") { api.resumeManagedAgent(id) }

    fun recoverAgent(id: String) {
        viewModelScope.launch {
            runCatching { api.recoverManagedAgent(id) }
                .onSuccess { res ->
                    emitToast(if (res.checkpoint != null) "Recovered from checkpoint" else "Reset to idle")
                    refreshManagedAgents(silent = true)
                }
                .onFailure { err -> emitToast(err.message ?: "Recovery failed") }
        }
    }

    fun deleteAgent(id: String) {
        viewModelScope.launch {
            runCatching { api.deleteManagedAgent(id) }
                .onSuccess {
                    if (_uiState.value.selectedAgentId == id) selectAgent(null)
                    emitToast("Agent deleted")
                    refreshManagedAgents(silent = true)
                }
                .onFailure { err -> emitToast(err.message ?: "Delete failed") }
        }
    }

    private fun agentAction(successMsg: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess {
                    emitToast(successMsg)
                    refreshManagedAgents(silent = true)
                }
                .onFailure { err -> emitToast(err.message ?: "Action failed") }
        }
    }

    fun createAgentTask(agentId: String, description: String) {
        viewModelScope.launch {
            runCatching { api.createAgentTask(agentId, description) }
                .onSuccess {
                    emitToast("Task added")
                    refreshAgentDetail(agentId)
                }
                .onFailure { err -> emitToast(err.message ?: "Failed to add task") }
        }
    }

    fun bindAgentChannel(agentId: String, channelType: String, config: JsonObject = JsonObject(emptyMap())) {
        viewModelScope.launch {
            runCatching { api.bindAgentChannel(agentId, channelType, config) }
                .onSuccess {
                    emitToast("Bound $channelType")
                    refreshAgentDetail(agentId)
                }
                .onFailure { err -> emitToast(err.message ?: "Failed to bind channel") }
        }
    }

    fun unbindAgentChannel(agentId: String, bindingId: String) {
        viewModelScope.launch {
            runCatching { api.unbindAgentChannel(agentId, bindingId) }
                .onSuccess {
                    emitToast("Channel removed")
                    refreshAgentDetail(agentId)
                }
                .onFailure { err -> emitToast(err.message ?: "Failed to remove channel") }
        }
    }

    fun triggerAgentLearning(agentId: String) {
        viewModelScope.launch {
            runCatching { api.triggerLearning(agentId) }
                .onSuccess {
                    emitToast("Learning run triggered")
                    refreshAgentDetail(agentId)
                }
                .onFailure { err -> emitToast(err.message ?: "Learning trigger failed") }
        }
    }

    fun loadAgentTraceDetail(agentId: String, traceId: String) {
        viewModelScope.launch {
            runCatching { api.fetchAgentTraceDetail(agentId, traceId) }
                .onSuccess { d -> _uiState.update { it.copy(selectedAgentTraceDetail = d) } }
                .onFailure { err -> emitToast(err.message ?: "Failed to load trace detail") }
        }
    }

    fun sendAgentMessage(agentId: String, text: String) {
        val content = text.trim()
        if (content.isEmpty() || _uiState.value.agentStreaming) return
        agentStreamJob?.cancel()
        val tools = mutableListOf<ToolCallInfo>()
        var acc = ""
        _uiState.update {
            it.copy(
                agentStreaming = true,
                agentStreamingContent = "",
                agentStreamingPhase = "Thinking...",
                agentStreamingTools = emptyList(),
            )
        }
        agentStreamJob = viewModelScope.launch {
            try {
                api.streamAgentMessage(agentId, content).collect { ev ->
                    when (ev) {
                        is ChatStreamEvent.ToolProgress -> {
                            _uiState.update { it.copy(agentStreamingPhase = ev.label) }
                        }
                        is ChatStreamEvent.ToolCallStart -> {
                            tools.add(ToolCallInfo(OpenJarvisUtils.generateId(), ev.tool, ev.arguments, "running"))
                            _uiState.update { it.copy(agentStreamingTools = tools.toList(), agentStreamingPhase = "Calling ${ev.tool}...") }
                        }
                        is ChatStreamEvent.ToolCallEnd -> {
                            val idx = tools.indexOfFirst { it.tool == ev.tool && it.status == "running" }
                            if (idx >= 0) {
                                tools[idx] = tools[idx].copy(
                                    status = if (ev.success) "success" else "error",
                                    latency = ev.latency,
                                    result = ev.result,
                                )
                            }
                            _uiState.update { it.copy(agentStreamingTools = tools.toList(), agentStreamingPhase = "Thinking...") }
                        }
                        is ChatStreamEvent.ContentDelta -> {
                            acc += ev.delta
                            _uiState.update { it.copy(agentStreamingContent = acc, agentStreamingPhase = "") }
                        }
                        else -> Unit
                    }
                }
            } catch (e: Exception) {
                emitToast(e.message ?: "Agent stream error")
            } finally {
                _uiState.update { it.copy(agentStreaming = false, agentStreamingPhase = "") }
                refreshAgentDetail(agentId)
                refreshManagedAgents(silent = true)
            }
        }
    }

    fun verifySendBlue(keyId: String, secret: String, onDone: (Result<List<String>>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                val v = api.sendblueVerify(keyId, secret)
                if (!v.valid) error("Invalid SendBlue credentials")
                v.numbers
            }
            onDone(res)
        }
    }

    // ── Approvals ─────────────────────────────────────────────────────────

    fun refreshApprovals() {
        viewModelScope.launch {
            runCatching { api.fetchPendingApprovals() }.onSuccess { list ->
                _uiState.update { it.copy(pendingApprovals = list) }
            }
        }
    }

    fun approveAction(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(processingApprovalIds = it.processingApprovalIds + id) }
            runCatching { api.approveAction(id) }
                .onSuccess {
                    _uiState.update { s ->
                        s.copy(pendingApprovals = s.pendingApprovals.filterNot { it.id == id })
                    }
                    emitToast("Action approved")
                }
                .onFailure { err -> emitToast(err.message ?: "Failed to approve") }
            _uiState.update { it.copy(processingApprovalIds = it.processingApprovalIds - id) }
        }
    }

    fun denyAction(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(processingApprovalIds = it.processingApprovalIds + id) }
            runCatching { api.denyAction(id) }
                .onSuccess {
                    _uiState.update { s ->
                        s.copy(pendingApprovals = s.pendingApprovals.filterNot { it.id == id })
                    }
                    emitToast("Action denied")
                }
                .onFailure { err -> emitToast(err.message ?: "Failed to deny") }
            _uiState.update { it.copy(processingApprovalIds = it.processingApprovalIds - id) }
        }
    }

    // ── Settings / Export / Import / Opt-In ───────────────────────────────

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_uiState.value.settings)
        applySettingsToApp(updated)
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch { repo.saveSettings(updated) }
    }

    fun cycleTheme() {
        val next = when (_uiState.value.settings.theme) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
        }
        updateSettings { it.copy(theme = next) }
    }

    fun exportConversationsToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val jsonText = repo.exportConversationsJson(_uiState.value.activeConversationId)
                context.contentResolver.openOutputStream(uri)?.use { it.write(jsonText.toByteArray(Charsets.UTF_8)) }
                    ?: error("Could not open output file")
            }.onSuccess {
                emitToast("Exported ${_uiState.value.conversations.size} conversations")
            }.onFailure { err ->
                emitToast(err.message ?: "Export failed")
            }
        }
    }

    fun importConversationsFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                    ?: error("Could not read file")
                repo.importConversationsJson(text)
            }.onSuccess { count ->
                emitToast("Imported $count conversations")
            }.onFailure { err ->
                emitToast(err.message ?: "Import failed")
            }
        }
    }

    fun clearAllConversations() {
        viewModelScope.launch {
            repo.clearAllConversations()
            emitToast("All conversations deleted")
        }
    }

    fun setModelPickerOpen(open: Boolean) = _uiState.update { it.copy(modelPickerOpen = open, modelError = null, modelSuccess = null) }
    fun setSystemPanelSheetOpen(open: Boolean) = _uiState.update { it.copy(systemPanelSheetOpen = open) }
    fun setApprovalsSheetOpen(open: Boolean) = _uiState.update { it.copy(approvalsSheetOpen = open) }
    fun setOptInModalOpen(open: Boolean) = _uiState.update { it.copy(optInModalOpen = open) }

    fun saveOptInChoice(
        enabled: Boolean,
        displayName: String,
        email: String,
        analyticsEnabled: Boolean,
        onDone: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                runCatching { api.saveAnalyticsPreference(analyticsEnabled) }
                updateSettings {
                    it.copy(
                        optInEnabled = enabled,
                        optInDisplayName = displayName.trim(),
                        optInEmail = email.trim(),
                        optInModalSeen = true,
                    )
                }
            }
            onDone(res)
        }
    }

    // ── Phase 8: Google Account & Gmail API ───────────────────────────────

    fun signInWithGoogle(clientId: String, optionalClientSecret: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(googleSigningIn = true, gmailError = null) }
            runCatching { googleAuth.signInWithGoogle(clientId, optionalClientSecret) }
                .onSuccess { bundle ->
                    _uiState.update { it.copy(googleAccount = bundle, googleSigningIn = false, gmailError = null) }
                    addLog("info", "server", "Connected Google account: ${bundle.email}")
                    emitToast("Connected ${bundle.email}")
                    loadGmailMessages("INBOX", "")
                }
                .onFailure { err ->
                    val msg = err.message ?: "Google sign-in failed"
                    _uiState.update { it.copy(googleSigningIn = false, gmailError = msg) }
                    addLog("error", "server", "Google sign-in failed: $msg")
                }
        }
    }

    fun cancelGoogleSignIn() {
        googleAuth.cancelPendingSignIn()
        _uiState.update { it.copy(googleSigningIn = false) }
    }

    fun disconnectGoogle() {
        viewModelScope.launch {
            googleAuth.disconnect()
            _uiState.update {
                it.copy(
                    googleAccount = GoogleTokenBundle(),
                    gmailMessages = emptyList(),
                    selectedGmailMessage = null,
                    gmailError = null,
                )
            }
            addLog("info", "server", "Disconnected Google account and revoked token")
            emitToast("Google account disconnected")
        }
    }

    fun loadGmailMessages(labelId: String = _uiState.value.gmailCurrentLabel, query: String = _uiState.value.gmailCurrentQuery) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(gmailLoading = true, gmailError = null, gmailCurrentLabel = labelId, gmailCurrentQuery = query)
            }
            runCatching { gmailClient.listMessages(labelId = labelId, query = query) }
                .onSuccess { msgs -> _uiState.update { it.copy(gmailMessages = msgs, gmailLoading = false) } }
                .onFailure { err ->
                    val msg = err.message ?: "Failed to load Gmail messages"
                    _uiState.update { it.copy(gmailLoading = false, gmailError = msg) }
                }
        }
    }

    fun openGmailMessage(messageId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(gmailLoading = true, gmailError = null) }
            runCatching { gmailClient.getMessageDetail(messageId) }
                .onSuccess { detail -> _uiState.update { it.copy(selectedGmailMessage = detail, gmailLoading = false) } }
                .onFailure { err -> _uiState.update { it.copy(gmailLoading = false, gmailError = err.message) } }
        }
    }

    fun closeGmailMessage() {
        _uiState.update { it.copy(selectedGmailMessage = null) }
    }

    fun sendGmailMessage(
        to: String,
        subject: String,
        body: String,
        replyTarget: GmailMessageDetail? = null,
        onDone: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(gmailSending = true, gmailError = null) }
            val refs = buildString {
                if (!replyTarget?.referencesHeader.isNullOrBlank()) append(replyTarget!!.referencesHeader).append(" ")
                if (!replyTarget?.messageIdHeader.isNullOrBlank()) append(replyTarget!!.messageIdHeader)
            }.trim().ifBlank { null }
            runCatching {
                gmailClient.sendMessage(
                    to = to,
                    subject = subject,
                    bodyText = body,
                    threadId = replyTarget?.threadId,
                    inReplyTo = replyTarget?.messageIdHeader?.ifBlank { null },
                    references = refs,
                )
            }.onSuccess {
                _uiState.update { it.copy(gmailSending = false) }
                emitToast(if (replyTarget != null) "Reply sent" else "Email sent")
                loadGmailMessages()
                onDone(true)
            }.onFailure { err ->
                val msg = err.message ?: "Failed to send email"
                _uiState.update { it.copy(gmailSending = false, gmailError = msg) }
                emitToast(msg)
                onDone(false)
            }
        }
    }

    fun toggleGmailStar(messageId: String, currentlyStarred: Boolean) {
        viewModelScope.launch {
            val add = if (currentlyStarred) emptyList() else listOf("STARRED")
            val remove = if (currentlyStarred) listOf("STARRED") else emptyList()
            runCatching { gmailClient.modifyLabels(messageId, add, remove) }
                .onSuccess {
                    _uiState.update { s ->
                        s.copy(
                            gmailMessages = s.gmailMessages.map {
                                if (it.id == messageId) it.copy(isStarred = !currentlyStarred) else it
                            },
                            selectedGmailMessage = s.selectedGmailMessage?.let { d ->
                                if (d.id == messageId) d.copy(isStarred = !currentlyStarred) else d
                            },
                        )
                    }
                }
                .onFailure { err -> emitToast(err.message ?: "Failed to update star") }
        }
    }

    fun toggleGmailRead(messageId: String, currentlyUnread: Boolean) {
        viewModelScope.launch {
            val add = if (currentlyUnread) emptyList() else listOf("UNREAD")
            val remove = if (currentlyUnread) listOf("UNREAD") else emptyList()
            runCatching { gmailClient.modifyLabels(messageId, add, remove) }
                .onSuccess {
                    _uiState.update { s ->
                        s.copy(
                            gmailMessages = s.gmailMessages.map {
                                if (it.id == messageId) it.copy(isUnread = !currentlyUnread) else it
                            },
                            selectedGmailMessage = s.selectedGmailMessage?.let { d ->
                                if (d.id == messageId) d.copy(isUnread = !currentlyUnread) else d
                            },
                        )
                    }
                }
                .onFailure { err -> emitToast(err.message ?: "Failed to update read status") }
        }
    }

    fun archiveGmailMessage(messageId: String) {
        viewModelScope.launch {
            runCatching { gmailClient.modifyLabels(messageId, emptyList(), listOf("INBOX")) }
                .onSuccess {
                    _uiState.update { s ->
                        s.copy(
                            gmailMessages = s.gmailMessages.filterNot { it.id == messageId },
                            selectedGmailMessage = if (s.selectedGmailMessage?.id == messageId) null else s.selectedGmailMessage,
                        )
                    }
                    emitToast("Archived email")
                }
                .onFailure { err -> emitToast(err.message ?: "Archive failed") }
        }
    }

    fun trashGmailMessage(messageId: String) {
        viewModelScope.launch {
            runCatching { gmailClient.trashMessage(messageId) }
                .onSuccess {
                    _uiState.update { s ->
                        s.copy(
                            gmailMessages = s.gmailMessages.filterNot { it.id == messageId },
                            selectedGmailMessage = if (s.selectedGmailMessage?.id == messageId) null else s.selectedGmailMessage,
                        )
                    }
                    emitToast("Moved email to Trash")
                }
                .onFailure { err -> emitToast(err.message ?: "Trash failed") }
        }
    }

    // ── Phase 9: Local LLM (GGUF + llama.cpp + Termux Bridge) ─────────────

    private fun activeLocalModelFile(): File {
        val local = _uiState.value.localAi
        return local.customModelPath?.let { File(it) } ?: localModelManager.modelFile(local.selectedSpec)
    }

    fun refreshLocalAiStatus() {
        val caps = localModelManager.inspectDeviceCapabilities()
        val local = _uiState.value.localAi
        val file = activeLocalModelFile()
        val part = localModelManager.partialFile(local.selectedSpec)
        val status = when {
            local.installStatus == LocalModelInstallStatus.DOWNLOADING -> LocalModelInstallStatus.DOWNLOADING
            local.installStatus == LocalModelInstallStatus.VERIFYING -> LocalModelInstallStatus.VERIFYING
            file.exists() && local.verification?.valid == true -> LocalModelInstallStatus.INSTALLED_VERIFIED
            file.exists() -> LocalModelInstallStatus.DOWNLOADED_UNVERIFIED
            else -> LocalModelInstallStatus.NOT_DOWNLOADED
        }
        val bytes = when {
            file.exists() -> file.length()
            part.exists() -> part.length()
            else -> 0L
        }
        val runtime = when {
            !localLlama.isNativeAvailable -> LocalRuntimeState.NATIVE_UNAVAILABLE
            localLlama.isModelLoaded() -> LocalRuntimeState.LOADED
            local.runtimeState == LocalRuntimeState.LOADING -> LocalRuntimeState.LOADING
            else -> LocalRuntimeState.UNLOADED
        }
        _uiState.update {
            it.copy(
                localAi = it.localAi.copy(
                    capabilities = caps,
                    nativeLibraryLoaded = localLlama.isNativeAvailable,
                    nativeLibraryMessage = localLlama.nativeLoadMessage,
                    nativeSystemInfo = localLlama.systemInfo(),
                    installStatus = status,
                    runtimeState = runtime,
                    downloadedBytes = bytes,
                    totalBytes = if (file.exists()) maxOf(file.length(), it.localAi.selectedSpec.expectedSizeBytes) else it.localAi.selectedSpec.expectedSizeBytes,
                )
            )
        }
    }

    fun setChatMode(mode: ChatMode) {
        _uiState.update { it.copy(localAi = it.localAi.copy(chatMode = mode)) }
        addLog("info", "model", "Switched chat runtime to $mode")
    }

    fun updateLocalRuntimeConfig(contextSize: Int, cpuThreads: Int, temperature: Float) {
        _uiState.update {
            it.copy(localAi = it.localAi.copy(contextSize = contextSize, cpuThreads = cpuThreads, temperature = temperature))
        }
    }

    fun downloadLocalModel() {
        val spec = _uiState.value.localAi.selectedSpec
        modelDownloadJob?.cancel()
        modelDownloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    localAi = it.localAi.copy(
                        installStatus = LocalModelInstallStatus.DOWNLOADING,
                        errorDetail = null,
                        customModelPath = null,
                    )
                )
            }
            addLog("info", "model", "Downloading ${spec.filename} from Hugging Face…")
            runCatching {
                localModelManager.downloadModel(spec) { p ->
                    _uiState.update {
                        it.copy(
                            localAi = it.localAi.copy(
                                downloadedBytes = p.downloadedBytes,
                                totalBytes = p.totalBytes,
                                downloadSpeedMbps = p.speedMbps,
                            )
                        )
                    }
                }
            }.onSuccess { file ->
                addLog("info", "model", "Downloaded ${file.name} (${file.length()} bytes). Verifying integrity…")
                _uiState.update {
                    it.copy(
                        localAi = it.localAi.copy(
                            installStatus = LocalModelInstallStatus.DOWNLOADED_UNVERIFIED,
                            downloadedBytes = file.length(),
                            totalBytes = file.length(),
                            downloadSpeedMbps = 0.0,
                        )
                    )
                }
                verifyAndInstallLocalModel()
            }.onFailure { err ->
                val msg = err.message ?: "Model download failed"
                addLog("error", "model", "Local model download failed: $msg")
                _uiState.update {
                    it.copy(
                        localAi = it.localAi.copy(
                            installStatus = LocalModelInstallStatus.ERROR,
                            downloadSpeedMbps = 0.0,
                            errorDetail = msg,
                        )
                    )
                }
            }
        }
    }

    fun cancelModelDownload() {
        modelDownloadJob?.cancel()
        modelDownloadJob = null
        refreshLocalAiStatus()
        emitToast("Download paused — tap Resume anytime")
    }

    fun importLocalGguf(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(localAi = it.localAi.copy(installStatus = LocalModelInstallStatus.DOWNLOADING, errorDetail = null)) }
            runCatching {
                localModelManager.importGgufFromUri(uri) { p ->
                    _uiState.update {
                        it.copy(localAi = it.localAi.copy(downloadedBytes = p.downloadedBytes, totalBytes = p.totalBytes))
                    }
                }
            }.onSuccess { file ->
                _uiState.update {
                    it.copy(
                        localAi = it.localAi.copy(
                            customModelPath = file.absolutePath,
                            installStatus = LocalModelInstallStatus.DOWNLOADED_UNVERIFIED,
                            downloadedBytes = file.length(),
                            totalBytes = file.length(),
                        )
                    )
                }
                emitToast("Imported ${file.name}")
                verifyAndInstallLocalModel()
            }.onFailure { err ->
                val msg = err.message ?: "Failed to import .gguf file"
                _uiState.update {
                    it.copy(localAi = it.localAi.copy(installStatus = LocalModelInstallStatus.ERROR, errorDetail = msg))
                }
            }
        }
    }

    fun verifyAndInstallLocalModel() {
        val local = _uiState.value.localAi
        val file = activeLocalModelFile()
        val isCatalogFile = local.customModelPath == null
        viewModelScope.launch {
            _uiState.update { it.copy(localAi = it.localAi.copy(installStatus = LocalModelInstallStatus.VERIFYING, errorDetail = null)) }
            val result = localModelManager.verifyGgufFile(
                file = file,
                expectedSha256 = if (isCatalogFile) local.selectedSpec.expectedSha256 else null,
                expectedSizeBytes = if (isCatalogFile) local.selectedSpec.expectedSizeBytes else null,
                verifyChecksum = isCatalogFile,
            )
            _uiState.update {
                it.copy(
                    localAi = it.localAi.copy(
                        verification = result,
                        installStatus = if (result.valid) LocalModelInstallStatus.INSTALLED_VERIFIED else LocalModelInstallStatus.ERROR,
                        errorDetail = result.error,
                    )
                )
            }
            if (result.valid) {
                addLog("info", "model", "Verified GGUF v${result.ggufVersion}: ${file.name}")
                emitToast("Model verified & installed")
            } else {
                addLog("error", "model", "Model verification failed: ${result.error}")
            }
        }
    }

    fun loadLocalModel() {
        val local = _uiState.value.localAi
        val file = activeLocalModelFile()
        viewModelScope.launch {
            _uiState.update { it.copy(localAi = it.localAi.copy(runtimeState = LocalRuntimeState.LOADING, errorDetail = null)) }
            val res = localLlama.loadModel(file, local.contextSize, local.cpuThreads)
            res.onSuccess {
                _uiState.update {
                    it.copy(localAi = it.localAi.copy(runtimeState = LocalRuntimeState.LOADED, chatMode = ChatMode.LOCAL_DEVICE, errorDetail = null))
                }
                addLog("info", "model", "Loaded local model ${file.name} (ctx=${local.contextSize}, threads=${local.cpuThreads})")
                emitToast("Local model loaded — ready offline!")
            }.onFailure { err ->
                val msg = err.message ?: "Failed to load local model"
                _uiState.update {
                    it.copy(
                        localAi = it.localAi.copy(
                            runtimeState = if (!localLlama.isNativeAvailable) LocalRuntimeState.NATIVE_UNAVAILABLE else LocalRuntimeState.ERROR,
                            errorDetail = msg,
                        )
                    )
                }
                addLog("error", "model", "Local model load failed: $msg")
            }
        }
    }

    fun unloadLocalModel() {
        viewModelScope.launch {
            localLlama.unloadModel()
            _uiState.update {
                it.copy(
                    localAi = it.localAi.copy(
                        runtimeState = if (localLlama.isNativeAvailable) LocalRuntimeState.UNLOADED else LocalRuntimeState.NATIVE_UNAVAILABLE,
                    )
                )
            }
            addLog("info", "model", "Unloaded local model")
            emitToast("Local model unloaded")
        }
    }

    fun deleteLocalModel() {
        viewModelScope.launch {
            localLlama.unloadModel()
            localModelManager.deleteModel(activeLocalModelFile())
            _uiState.update {
                it.copy(
                    localAi = it.localAi.copy(
                        customModelPath = null,
                        installStatus = LocalModelInstallStatus.NOT_DOWNLOADED,
                        runtimeState = if (localLlama.isNativeAvailable) LocalRuntimeState.UNLOADED else LocalRuntimeState.NATIVE_UNAVAILABLE,
                        downloadedBytes = 0L,
                        verification = null,
                        errorDetail = null,
                        testPromptOutput = "",
                    )
                )
            }
            refreshLocalAiStatus()
            emitToast("Deleted local model")
        }
    }

    fun runLocalTestPrompt(prompt: String) {
        val local = _uiState.value.localAi
        viewModelScope.launch {
            _uiState.update { it.copy(localAi = it.localAi.copy(isRunningTest = true, testPromptOutput = "", errorDetail = null)) }
            var out = ""
            try {
                val flow = if (local.chatMode == ChatMode.LOCAL_TERMUX) {
                    localLlama.streamTermuxServer(local.termuxServerUrl, listOf("user" to prompt), maxTokens = 160, temperature = local.temperature)
                } else {
                    localLlama.generateChatStream(listOf("user" to prompt), maxTokens = 160, temperature = local.temperature)
                }
                flow.collect { tok ->
                    out += tok
                    _uiState.update { it.copy(localAi = it.localAi.copy(testPromptOutput = out)) }
                }
                addLog("info", "model", "Offline test prompt completed (${out.length} chars)")
            } catch (e: Exception) {
                _uiState.update { it.copy(localAi = it.localAi.copy(errorDetail = e.message ?: "Test prompt failed")) }
            } finally {
                _uiState.update { it.copy(localAi = it.localAi.copy(isRunningTest = false)) }
            }
        }
    }

    fun checkTermuxServer(url: String) {
        val normalized = OpenJarvisUtils.normalizeBaseUrl(url)
        viewModelScope.launch {
            val ok = localLlama.checkTermuxServerHealth(normalized)
            _uiState.update {
                it.copy(
                    localAi = it.localAi.copy(
                        termuxServerUrl = normalized,
                        termuxReachable = ok,
                        errorDetail = if (ok) null else "Cannot reach Termux llama-server at $normalized",
                    )
                )
            }
            emitToast(if (ok) "Termux llama-server is online!" else "Termux server unreachable")
        }
    }

    override fun onCleared() {
        super.onCleared()
        googleAuth.cancelPendingSignIn()
        localLlama.stopGeneration()
        modelDownloadJob?.cancel()
        audioRecorder.cancel()
        audioPlayer.stop()
        streamJob?.cancel()
        agentStreamJob?.cancel()
        agentEventsJob?.cancel()
        corpusPollJob?.cancel()
        timerJob?.cancel()
    }
}

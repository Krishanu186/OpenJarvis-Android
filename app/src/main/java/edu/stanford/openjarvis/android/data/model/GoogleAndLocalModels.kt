package edu.stanford.openjarvis.android.data.model

import kotlinx.serialization.Serializable

enum class ChatMode {
    SERVER,
    LOCAL_DEVICE,
    LOCAL_TERMUX,
}

// ── Google Account & Gmail Models ─────────────────────────────────────────

@Serializable
data class GoogleTokenBundle(
    val accessToken: String = "",
    val refreshToken: String = "",
    val expiresAtEpochMs: Long = 0L,
    val scope: String = "",
    val email: String = "",
    val displayName: String = "",
    val clientId: String = "",
    val optionalClientSecret: String = "",
) {
    val isConnected: Boolean
        get() = email.isNotBlank() && (accessToken.isNotBlank() || refreshToken.isNotBlank())

    val isAccessTokenExpired: Boolean
        get() = System.currentTimeMillis() >= (expiresAtEpochMs - 60_000L)
}

data class GmailMessageSummary(
    val id: String,
    val threadId: String,
    val from: String,
    val to: String,
    val subject: String,
    val snippet: String,
    val date: String,
    val isUnread: Boolean,
    val isStarred: Boolean,
    val labelIds: List<String>,
)

data class GmailMessageDetail(
    val id: String,
    val threadId: String,
    val from: String,
    val to: String,
    val cc: String = "",
    val subject: String,
    val date: String,
    val bodyText: String,
    val messageIdHeader: String = "",
    val referencesHeader: String = "",
    val isUnread: Boolean,
    val isStarred: Boolean,
    val labelIds: List<String>,
    val attachmentNames: List<String> = emptyList(),
)

// ── Local LLM (Phase 9) Models ────────────────────────────────────────────

data class LocalModelSpec(
    val id: String,
    val displayName: String,
    val filename: String,
    val downloadUrl: String,
    val expectedSizeBytes: Long,
    val expectedSha256: String,
    val minRamMb: Long,
    val recommendedContext: Int,
    val quantization: String,
    val description: String,
)

object LocalModelCatalog {
    /**
     * Verified against Hugging Face API (Qwen/Qwen2.5-0.5B-Instruct-GGUF):
     *   content-length: 491400032 bytes (~468.6 MiB)
     *   x-linked-etag (SHA-256): 74a4da8c9fdbcd15bd1f6d01d621410d31c6fc00986f5eb687824e7b93d7a9db
     */
    val QWEN_2_5_0_5B_Q4_K_M = LocalModelSpec(
        id = "qwen2.5-0.5b-instruct-q4_k_m",
        displayName = "Qwen2.5 0.5B Instruct (Q4_K_M)",
        filename = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
        downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
        expectedSizeBytes = 491_400_032L,
        expectedSha256 = "74a4da8c9fdbcd15bd1f6d01d621410d31c6fc00986f5eb687824e7b93d7a9db",
        minRamMb = 1536L,
        recommendedContext = 2048,
        quantization = "Q4_K_M",
        description = "Fast, lightweight instruction model optimized for ARM64 phones (8 GB RAM friendly).",
    )

    val DEFAULT_MODELS: List<LocalModelSpec> = listOf(QWEN_2_5_0_5B_Q4_K_M)
}

enum class LocalModelInstallStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    DOWNLOADED_UNVERIFIED,
    VERIFYING,
    INSTALLED_VERIFIED,
    ERROR,
}

enum class LocalRuntimeState {
    NATIVE_UNAVAILABLE,
    UNLOADED,
    LOADING,
    LOADED,
    GENERATING,
    ERROR,
}

data class GgufVerificationResult(
    val valid: Boolean,
    val ggufVersion: Int = 0,
    val tensorCount: Long = 0L,
    val metadataKvCount: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val sha256Hex: String = "",
    val error: String? = null,
)

data class DeviceCapabilities(
    val abis: List<String> = emptyList(),
    val isArm64: Boolean = false,
    val totalRamMb: Long = 0L,
    val availableRamMb: Long = 0L,
    val availableStorageMb: Long = 0L,
    val totalStorageMb: Long = 0L,
    val cpuCores: Int = 0,
    val androidVersion: String = "",
    val modelDirPath: String = "",
)

data class LocalAiUiState(
    val chatMode: ChatMode = ChatMode.SERVER,
    val selectedSpec: LocalModelSpec = LocalModelCatalog.QWEN_2_5_0_5B_Q4_K_M,
    val customModelPath: String? = null,
    val installStatus: LocalModelInstallStatus = LocalModelInstallStatus.NOT_DOWNLOADED,
    val runtimeState: LocalRuntimeState = LocalRuntimeState.UNLOADED,
    val nativeLibraryLoaded: Boolean = false,
    val nativeLibraryMessage: String = "",
    val nativeSystemInfo: String = "",
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = LocalModelCatalog.QWEN_2_5_0_5B_Q4_K_M.expectedSizeBytes,
    val downloadSpeedMbps: Double = 0.0,
    val verification: GgufVerificationResult? = null,
    val contextSize: Int = 2048,
    val cpuThreads: Int = 4,
    val temperature: Float = 0.7f,
    val termuxServerUrl: String = "http://127.0.0.1:8080",
    val termuxReachable: Boolean? = null,
    val errorDetail: String? = null,
    val testPromptOutput: String = "",
    val isRunningTest: Boolean = false,
    val capabilities: DeviceCapabilities = DeviceCapabilities(),
)

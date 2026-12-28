package edu.stanford.openjarvis.android.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.OfflineBolt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.stanford.openjarvis.android.data.model.ChatMode
import edu.stanford.openjarvis.android.data.model.LocalModelInstallStatus
import edu.stanford.openjarvis.android.data.model.LocalRuntimeState
import edu.stanford.openjarvis.android.ui.components.HudPanel
import edu.stanford.openjarvis.android.ui.components.MiniStatCard
import edu.stanford.openjarvis.android.ui.components.StatusPill
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.viewmodel.MainUiState
import edu.stanford.openjarvis.android.viewmodel.OpenJarvisViewModel
import kotlin.math.roundToInt

@Composable
fun LocalAiScreen(
    state: MainUiState,
    viewModel: OpenJarvisViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    val local = state.localAi
    val spec = local.selectedSpec
    var testPrompt by remember { mutableStateOf("Explain in 2 short sentences why offline AI on mobile is private.") }
    var termuxUrlDraft by remember(local.termuxServerUrl) { mutableStateOf(local.termuxServerUrl) }

    val ggufPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importLocalGguf(context, uri)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshLocalAiStatus()
    }

    val installPillColor = when (local.installStatus) {
        LocalModelInstallStatus.INSTALLED_VERIFIED -> colors.success
        LocalModelInstallStatus.DOWNLOADING, LocalModelInstallStatus.VERIFYING -> colors.accent
        LocalModelInstallStatus.DOWNLOADED_UNVERIFIED -> colors.warning
        LocalModelInstallStatus.ERROR -> colors.error
        LocalModelInstallStatus.NOT_DOWNLOADED -> colors.textTertiary
    }

    val runtimePillColor = when (local.runtimeState) {
        LocalRuntimeState.LOADED, LocalRuntimeState.GENERATING -> colors.success
        LocalRuntimeState.LOADING -> colors.accent
        LocalRuntimeState.ERROR, LocalRuntimeState.NATIVE_UNAVAILABLE -> colors.error
        LocalRuntimeState.UNLOADED -> colors.textSecondary
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Local AI (Offline)", style = MaterialTheme.typography.headlineMedium, color = colors.text)
                Text(
                    "Manage your on-device GGUF model and llama.cpp ARM64 runtime. Chat runs completely offline once loaded — never silently falls back to cloud.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            IconButton(onClick = { viewModel.refreshLocalAiStatus() }) {
                Icon(Icons.Outlined.Refresh, "Refresh", tint = colors.textSecondary)
            }
        }

        // Chat Mode Selector
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Active Chat Runtime", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        ChatMode.LOCAL_DEVICE to "On-Device",
                        ChatMode.LOCAL_TERMUX to "Termux",
                        ChatMode.SERVER to "Remote Server",
                    ).forEach { (mode, label) ->
                        val active = local.chatMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) colors.accentSubtle else colors.bgSecondary)
                                .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(9.dp))
                                .clickable { viewModel.setChatMode(mode) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                color = if (active) colors.accent else colors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }

        // Device Specs
        val caps = local.capabilities
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniStatCard(Icons.Outlined.Memory, "RAM Free / Total", "${caps.availableRamMb / 1024} / ${caps.totalRamMb / 1024}", "GB", modifier = Modifier.weight(1f))
            MiniStatCard(Icons.Outlined.Storage, "Free Storage", String.format("%.1f", caps.availableStorageMb / 1024.0), "GB", modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniStatCard(Icons.Outlined.OfflineBolt, "CPU Arch", caps.abis.firstOrNull() ?: "unknown", valueColor = if (caps.isArm64) colors.success else colors.warning, modifier = Modifier.weight(1f))
            MiniStatCard(Icons.Outlined.Memory, "CPU Cores", "${caps.cpuCores}", modifier = Modifier.weight(1f))
        }

        // Model Card
        HudPanel(modifier = Modifier.fillMaxWidth(), accentBorder = local.runtimeState == LocalRuntimeState.LOADED) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(spec.displayName, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(spec.filename, color = colors.textTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    StatusPill(
                        String.format("%.1f MB", spec.expectedSizeBytes / (1024.0 * 1024.0)),
                        colors.accent,
                    )
                }

                Text(spec.description, color = colors.textSecondary, fontSize = 12.sp)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill("Install: ${local.installStatus.name.replace('_', ' ')}", installPillColor)
                    StatusPill("Runtime: ${local.runtimeState.name.replace('_', ' ')}", runtimePillColor)
                }

                Text(
                    "Native runtime: ${local.nativeLibraryMessage}",
                    color = if (local.nativeLibraryLoaded) colors.success else colors.warning,
                    fontSize = 11.5.sp,
                )

                // Download progress
                if (local.installStatus == LocalModelInstallStatus.DOWNLOADING || local.downloadedBytes in 1 until local.totalBytes) {
                    val progress = if (local.totalBytes > 0) (local.downloadedBytes.toFloat() / local.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = colors.accent,
                            trackColor = colors.bgTertiary,
                        )
                        Text(
                            String.format(
                                "%.1f / %.1f MB (%.0f%%) %s",
                                local.downloadedBytes / (1024.0 * 1024.0),
                                local.totalBytes / (1024.0 * 1024.0),
                                progress * 100f,
                                if (local.downloadSpeedMbps > 0.05) String.format("· %.1f MB/s", local.downloadSpeedMbps) else "",
                            ),
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }

                // Verification details
                local.verification?.let { v ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (v.valid) colors.successSubtle else colors.errorSubtle)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.VerifiedUser, null, tint = if (v.valid) colors.success else colors.error, modifier = Modifier.size(15.dp))
                            Text(
                                if (v.valid) "GGUF Integrity Verified (v${v.ggufVersion}, ${v.tensorCount} tensors)" else "Integrity Check Failed",
                                color = if (v.valid) colors.success else colors.error,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (v.sha256Hex.isNotBlank()) {
                            Text("SHA-256: ${v.sha256Hex.take(24)}…", color = colors.textSecondary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                        }
                        if (!v.error.isNullOrBlank()) {
                            Text(v.error, color = colors.error, fontSize = 11.5.sp)
                        }
                    }
                }

                // Explicit Error Box (never hidden!)
                if (!local.errorDetail.isNullOrBlank()) {
                    Text(
                        local.errorDetail,
                        color = colors.error,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.errorSubtle)
                            .padding(10.dp),
                    )
                }

                // Action Buttons: Download / Import / Install (Verify) / Load / Unload / Delete
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (local.installStatus == LocalModelInstallStatus.DOWNLOADING) {
                        OutlinedButton(onClick = { viewModel.cancelModelDownload() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Stop, null, Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pause")
                        }
                    } else {
                        Button(
                            onClick = { viewModel.downloadLocalModel() },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Download, null, Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (local.downloadedBytes in 1 until local.totalBytes) "Resume" else "Download Model", fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(onClick = { ggufPicker.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.FolderOpen, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import .gguf", fontSize = 12.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { viewModel.verifyAndInstallLocalModel() },
                        enabled = local.installStatus != LocalModelInstallStatus.NOT_DOWNLOADED &&
                            local.installStatus != LocalModelInstallStatus.DOWNLOADING &&
                            local.installStatus != LocalModelInstallStatus.VERIFYING,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.CheckCircle, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (local.installStatus == LocalModelInstallStatus.VERIFYING) "Verifying…" else "Install / Verify", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { viewModel.deleteLocalModel() },
                        enabled = local.installStatus != LocalModelInstallStatus.NOT_DOWNLOADED,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, null, tint = colors.error, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Model", color = colors.error, fontSize = 12.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.loadLocalModel() },
                        enabled = local.runtimeState != LocalRuntimeState.LOADING &&
                            local.runtimeState != LocalRuntimeState.LOADED &&
                            local.installStatus != LocalModelInstallStatus.NOT_DOWNLOADED,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.success, contentColor = colors.onAccent),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (local.runtimeState == LocalRuntimeState.LOADING) {
                            CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp, color = colors.onAccent)
                            Spacer(Modifier.width(6.dp))
                            Text("Loading…")
                        } else {
                            Icon(Icons.Outlined.PlayArrow, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Load Model", fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.unloadLocalModel() },
                        enabled = local.runtimeState == LocalRuntimeState.LOADED || local.runtimeState == LocalRuntimeState.GENERATING,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Stop, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Unload Model", fontSize = 12.sp)
                    }
                }
            }
        }

        // Runtime Tuning
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Runtime Configuration", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("Context size: ${local.contextSize} tokens", color = colors.textSecondary, fontSize = 12.5.sp)
                Slider(
                    value = local.contextSize.toFloat(),
                    onValueChange = { v -> viewModel.updateLocalRuntimeConfig(((v / 512f).roundToInt() * 512).coerceIn(512, 8192), local.cpuThreads, local.temperature) },
                    valueRange = 512f..8192f,
                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                )
                Text("CPU threads: ${local.cpuThreads}", color = colors.textSecondary, fontSize = 12.5.sp)
                Slider(
                    value = local.cpuThreads.toFloat(),
                    onValueChange = { v -> viewModel.updateLocalRuntimeConfig(local.contextSize, v.roundToInt().coerceIn(1, 8), local.temperature) },
                    valueRange = 1f..8f,
                    steps = 6,
                    colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                )
                Text("Storage path: ${caps.modelDirPath}", color = colors.textTertiary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
            }
        }

        // Test Prompt
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Offline Test Prompt", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                OutlinedTextField(
                    value = testPrompt,
                    onValueChange = { testPrompt = it },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { viewModel.runLocalTestPrompt(testPrompt) },
                    enabled = !local.isRunningTest && (local.runtimeState == LocalRuntimeState.LOADED || local.chatMode == ChatMode.LOCAL_TERMUX),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (local.isRunningTest) "Generating…" else "Run Test Prompt")
                }
                if (local.testPromptOutput.isNotBlank()) {
                    Text(
                        local.testPromptOutput,
                        color = colors.text,
                        fontSize = 12.5.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.bgSecondary)
                            .padding(12.dp),
                    )
                }
            }
        }

        // Optional Termux llama-server Bridge
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Termux llama-server Bridge (Optional)", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    "If you already run llama.cpp in Termux on this phone, start `llama-server -m ~/Qwen2.5-0.5B-Instruct-Q4_K_M.gguf --port 8080` and switch Active Chat Runtime to Termux.",
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                )
                OutlinedTextField(
                    value = termuxUrlDraft,
                    onValueChange = { termuxUrlDraft = it },
                    label = { Text("Local llama-server URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { viewModel.checkTermuxServer(termuxUrlDraft) }) {
                        Text("Check Termux Server", fontSize = 12.sp)
                    }
                    local.termuxReachable?.let { ok ->
                        StatusPill(if (ok) "Online" else "Offline", if (ok) colors.success else colors.error)
                    }
                }
            }
        }
    }
}

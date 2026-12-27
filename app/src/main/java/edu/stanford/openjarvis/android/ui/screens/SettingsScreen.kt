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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.stanford.openjarvis.android.data.model.FontSizeMode
import edu.stanford.openjarvis.android.data.model.OpenJarvisCatalog
import edu.stanford.openjarvis.android.data.model.ThemeMode
import edu.stanford.openjarvis.android.ui.components.HudPanel
import edu.stanford.openjarvis.android.ui.components.openExternalUrl
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.util.OpenJarvisUtils
import edu.stanford.openjarvis.android.viewmodel.MainUiState
import edu.stanford.openjarvis.android.viewmodel.OpenJarvisViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: MainUiState,
    viewModel: OpenJarvisViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    val settings = state.settings

    var apiUrlDraft by remember(settings.apiUrl) { mutableStateOf(settings.apiUrl) }
    var apiKeyDraft by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var confirmClear by remember { mutableStateOf(false) }
    var tzMenuOpen by remember { mutableStateOf(false) }
    var memBackendOpen by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportConversationsToUri(context, uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importConversationsFromUri(context, uri)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshSpeechHealth()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = colors.text)
            Text(
                "App preferences — appearance, connection, model defaults, speech, memory, and data management.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        // Appearance
        SettingsSection(title = "Appearance") {
            Text("Theme", color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    Triple(ThemeMode.LIGHT, "Light", Icons.Outlined.LightMode),
                    Triple(ThemeMode.DARK, "Dark", Icons.Outlined.DarkMode),
                    Triple(ThemeMode.SYSTEM, "System", Icons.Outlined.SettingsBrightness),
                ).forEach { (mode, label, icon) ->
                    val active = settings.theme == mode
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) colors.accentSubtle else colors.bgSecondary)
                            .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(10.dp))
                            .clickable { viewModel.updateSettings { it.copy(theme = mode) } }
                            .padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(icon, null, tint = if (active) colors.accent else colors.textSecondary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(label, color = if (active) colors.accent else colors.textSecondary, fontSize = 12.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }

            Text("Font Size", color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                FontSizeMode.entries.forEach { mode ->
                    val active = settings.fontSize == mode
                    val label = mode.name.lowercase().replaceFirstChar { it.uppercase() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) colors.accentSubtle else colors.bgSecondary)
                            .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(10.dp))
                            .clickable { viewModel.updateSettings { it.copy(fontSize = mode) } }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, color = if (active) colors.accent else colors.textSecondary, fontSize = 12.sp)
                    }
                }
            }

            val resolvedTz = OpenJarvisUtils.resolveTimeZone(settings.timeZone)
            Box {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.bgSecondary)
                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                        .clickable { tzMenuOpen = true }
                        .padding(12.dp),
                ) {
                    Text("Time zone", color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "${settings.timeZone.ifBlank { "Automatic ($resolvedTz)" }} · ${OpenJarvisUtils.utcOffsetLabel(resolvedTz)}",
                        color = colors.textSecondary,
                        fontSize = 11.5.sp,
                    )
                }
                DropdownMenu(expanded = tzMenuOpen, onDismissRequest = { tzMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Automatic (${OpenJarvisUtils.deviceTimeZone()})") },
                        onClick = { viewModel.updateSettings { it.copy(timeZone = "") }; tzMenuOpen = false },
                    )
                    OpenJarvisCatalog.COMMON_TIME_ZONES.forEach { zone ->
                        DropdownMenuItem(
                            text = { Text(zone) },
                            onClick = { viewModel.updateSettings { it.copy(timeZone = zone) }; tzMenuOpen = false },
                        )
                    }
                }
            }
        }

        // Connection
        SettingsSection(title = "Connection") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(
                            when (state.apiReachable) {
                                true -> colors.success
                                false -> colors.error
                                null -> colors.textTertiary
                            }
                        ),
                )
                Text(
                    when (state.apiReachable) {
                        true -> "Connected (${state.serverInfo?.engine ?: "server"} / ${state.serverInfo?.model ?: "ready"})"
                        false -> "Disconnected"
                        null -> "Checking…"
                    },
                    color = colors.textSecondary,
                    fontSize = 12.5.sp,
                )
            }
            OutlinedTextField(
                value = apiUrlDraft,
                onValueChange = { apiUrlDraft = it },
                label = { Text("API URL (e.g. http://192.168.1.50:8000)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = apiKeyDraft,
                onValueChange = { apiKeyDraft = it },
                label = { Text("API key (OPENJARVIS_API_KEY, optional)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val normalized = OpenJarvisUtils.normalizeBaseUrl(apiUrlDraft)
                    viewModel.updateSettings { it.copy(apiUrl = normalized, apiKey = apiKeyDraft.trim()) }
                    viewModel.refreshAll()
                    viewModel.emitToast("Saved connection settings — testing server…")
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save & Test Connection")
            }
        }

        // Model Defaults
        SettingsSection(title = "Model Defaults") {
            Text("Temperature: ${String.format("%.1f", settings.temperature)}", color = colors.text, fontSize = 13.sp)
            Slider(
                value = settings.temperature,
                onValueChange = { v -> viewModel.updateSettings { it.copy(temperature = (v * 10).roundToInt() / 10f) } },
                valueRange = 0f..2f,
                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
            )
            Text("Max tokens: ${settings.maxTokens}", color = colors.text, fontSize = 13.sp)
            Slider(
                value = settings.maxTokens.toFloat(),
                onValueChange = { v -> viewModel.updateSettings { it.copy(maxTokens = ((v / 256f).roundToInt() * 256).coerceIn(256, 32768)) } },
                valueRange = 256f..32768f,
                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
            )
        }

        // Memory
        SettingsSection(title = "Memory") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Use memory context", color = colors.text, fontSize = 13.5.sp)
                    Text("Inject relevant memories into conversations", color = colors.textTertiary, fontSize = 11.5.sp)
                }
                Switch(
                    checked = settings.memoryEnabled,
                    onCheckedChange = { checked -> viewModel.updateSettings { it.copy(memoryEnabled = checked) } },
                )
            }
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.bgSecondary)
                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                        .clickable { memBackendOpen = true }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Memory backend", color = colors.text, fontSize = 13.sp)
                    Text(settings.memoryBackend, color = colors.accent, fontFamily = FontFamily.Monospace, fontSize = 12.5.sp)
                }
                DropdownMenu(expanded = memBackendOpen, onDismissRequest = { memBackendOpen = false }) {
                    listOf("sqlite", "faiss", "bm25", "colbert", "hybrid").forEach { b ->
                        DropdownMenuItem(
                            text = { Text(b) },
                            onClick = { viewModel.updateSettings { it.copy(memoryBackend = b) }; memBackendOpen = false },
                        )
                    }
                }
            }
            Text("Results to inject: ${settings.memoryTopK}", color = colors.text, fontSize = 13.sp)
            Slider(
                value = settings.memoryTopK.toFloat(),
                onValueChange = { v -> viewModel.updateSettings { it.copy(memoryTopK = v.roundToInt()) } },
                valueRange = 1f..20f,
                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
            )
            Text("Min relevance score: ${String.format("%.2f", settings.memoryMinScore)}", color = colors.text, fontSize = 13.sp)
            Slider(
                value = settings.memoryMinScore,
                onValueChange = { v -> viewModel.updateSettings { it.copy(memoryMinScore = ((v * 20).roundToInt() / 20f)) } },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
            )
        }

        // Speech
        SettingsSection(title = "Speech") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Speech-to-Text", color = colors.text, fontSize = 13.5.sp)
                    Text(
                        if (state.speechHealth.available) "Backend: ${state.speechHealth.backend ?: "available"}" else "Backend not configured on server",
                        color = colors.textTertiary,
                        fontSize = 11.5.sp,
                    )
                }
                Switch(
                    checked = settings.speechEnabled,
                    onCheckedChange = { checked -> viewModel.updateSettings { it.copy(speechEnabled = checked) } },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Text-to-Speech", color = colors.text, fontSize = 13.5.sp)
                    Text(
                        if (state.ttsHealth.available) "Voice: ${state.ttsHealth.backend ?: "ready"} ${state.ttsHealth.voiceId.orEmpty()}" else "Not configured on server",
                        color = colors.textTertiary,
                        fontSize = 11.5.sp,
                    )
                }
                Switch(
                    checked = settings.voiceOutputEnabled,
                    onCheckedChange = { checked -> viewModel.updateSettings { it.copy(voiceOutputEnabled = checked) } },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Speak replies automatically", color = colors.text, fontSize = 13.5.sp)
                    Text("Read assistant replies aloud when finished", color = colors.textTertiary, fontSize = 11.5.sp)
                }
                Switch(
                    checked = settings.voiceAutoplay,
                    enabled = settings.voiceOutputEnabled,
                    onCheckedChange = { checked -> viewModel.updateSettings { it.copy(voiceAutoplay = checked) } },
                )
            }
        }

        // Data Management
        SettingsSection(title = "Data") {
            Text("${state.conversations.size} conversations stored locally (Room SQLite)", color = colors.textSecondary, fontSize = 12.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { exportLauncher.launch("openjarvis-conversations.json") },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Download, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Upload, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import", fontSize = 12.sp)
                }
            }
            OutlinedButton(
                onClick = {
                    if (confirmClear) {
                        viewModel.clearAllConversations()
                        confirmClear = false
                    } else {
                        confirmClear = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.DeleteOutline, null, tint = colors.error, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (confirmClear) "Tap again to permanently clear all chats" else "Clear All Conversations",
                    color = colors.error,
                    fontSize = 12.sp,
                )
            }
        }

        // Desktop-only note
        SettingsSection(title = "Desktop-Only Features") {
            Text(
                "Bundled Ollama sidecar management, desktop key-vault cloud API key writes, and Tauri auto-updates run on the OpenJarvis desktop host. Configure cloud keys (OPENAI_API_KEY, ANTHROPIC_API_KEY, GEMINI_API_KEY, TAVILY_API_KEY) in your server environment.",
                color = colors.textTertiary,
                fontSize = 12.sp,
            )
        }

        // About
        SettingsSection(title = "About") {
            Text("OpenJarvis — Personal AI, On Personal Devices.", color = colors.text, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
            Text("Part of Intelligence Per Watt, a research initiative at Stanford SAIL. Licensed under Apache 2.0.", color = colors.textSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.clickable { openExternalUrl(context, "https://openjarvis.stanford.edu/") },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Outlined.OpenInNew, null, tint = colors.accent, modifier = Modifier.size(13.dp))
                    Text("Project Site", color = colors.accent, fontSize = 12.sp)
                }
                Row(
                    modifier = Modifier.clickable { openExternalUrl(context, "https://open-jarvis.github.io/OpenJarvis/") },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Outlined.OpenInNew, null, tint = colors.accent, modifier = Modifier.size(13.dp))
                    Text("Documentation", color = colors.accent, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    val colors = OpenJarvisTheme.colors
    HudPanel(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, color = colors.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

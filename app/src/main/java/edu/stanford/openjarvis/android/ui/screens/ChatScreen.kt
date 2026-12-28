package edu.stanford.openjarvis.android.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import edu.stanford.openjarvis.android.ui.components.MessageBubble
import edu.stanford.openjarvis.android.ui.components.StreamingDots
import edu.stanford.openjarvis.android.ui.components.SystemPanelContent
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.util.OpenJarvisUtils
import edu.stanford.openjarvis.android.viewmodel.MainUiState
import edu.stanford.openjarvis.android.viewmodel.OpenJarvisViewModel

@Composable
fun ChatScreen(
    state: MainUiState,
    viewModel: OpenJarvisViewModel,
    onNavigateToDataSources: (tab: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var bannerDismissed by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val messages = state.messages
    val isCurrentStreaming = state.streamState.isStreaming && state.streamState.conversationId == state.activeConversationId
    val isEmpty = messages.isEmpty() && !isCurrentStreaming

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startRecording()
        else viewModel.emitToast("Microphone permission is required for voice dictation")
    }

    LaunchedEffect(messages.size, state.streamState.content.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val showSidePanel = maxWidth >= 840.dp && state.systemPanelSheetOpen

        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .imePadding(),
            ) {
                // Data sources prompt banner
                AnimatedVisibility(visible = state.apiReachable == true && !state.hasConnectedSources && !bannerDismissed) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accentSubtle)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Storage, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Text(
                            "Connect data sources (Gmail, Slack, Notion, etc.) for personalized answers.",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = { onNavigateToDataSources(0) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            modifier = Modifier.height(28.dp),
                        ) {
                            Text("Connect", fontSize = 11.sp)
                        }
                        IconButton(onClick = { bannerDismissed = true }, modifier = Modifier.size(22.dp)) {
                            Icon(Icons.Outlined.Close, "Dismiss", tint = colors.textTertiary, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                // Message area
                if (isEmpty) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.accentSubtle),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, null, tint = colors.accent, modifier = Modifier.size(26.dp))
                            }
                            Text(
                                text = OpenJarvisUtils.getGreeting(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.text,
                            )
                            Text(
                                text = "Ask anything. Your AI runs locally — private, fast, and always available.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 320.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                QuickHintCard(
                                    icon = Icons.Outlined.Storage,
                                    label = "Connect Data Sources",
                                    onClick = { onNavigateToDataSources(0) },
                                )
                                QuickHintCard(
                                    icon = Icons.Outlined.Forum,
                                    label = "Messaging Channels",
                                    onClick = { onNavigateToDataSources(1) },
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        itemsIndexed(messages, key = { _, m -> m.id }) { idx, msg ->
                            val isLastAssistant = idx == messages.lastIndex && msg.role == "assistant"
                            MessageBubble(
                                message = msg,
                                isLive = isLastAssistant && isCurrentStreaming,
                                voiceOutputEnabled = state.settings.voiceOutputEnabled,
                                isSpeaking = state.speakingMessageId == msg.id,
                                isPlayingAudio = state.playingAudioMessageId == msg.id,
                                onSpeakClick = { viewModel.speakMessage(msg.id, msg.content) },
                                onToggleAudio = { msg.audio?.url?.let { viewModel.toggleMessageAudio(msg.id, it) } },
                            )
                        }
                        if (isCurrentStreaming && state.streamState.content.isEmpty()) {
                            val last = messages.lastOrNull()
                            if (last == null || !last.isResearch) {
                                item(key = "streaming-dots") {
                                    StreamingDots(phase = state.streamState.phase)
                                }
                            }
                        }
                    }
                }

                // Input area
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Runtime mode + Deep Research chip row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val modeLabel = when (state.localAi.chatMode) {
                            edu.stanford.openjarvis.android.data.model.ChatMode.LOCAL_DEVICE -> "On-Device"
                            edu.stanford.openjarvis.android.data.model.ChatMode.LOCAL_TERMUX -> "Termux"
                            edu.stanford.openjarvis.android.data.model.ChatMode.SERVER -> "Remote"
                        }
                        val isOfflineMode = state.localAi.chatMode != edu.stanford.openjarvis.android.data.model.ChatMode.SERVER
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (isOfflineMode) colors.successSubtle else colors.bgSecondary)
                                .border(1.dp, if (isOfflineMode) colors.success else colors.border, RoundedCornerShape(50))
                                .clickable(enabled = !state.streamState.isStreaming) {
                                    val next = when (state.localAi.chatMode) {
                                        edu.stanford.openjarvis.android.data.model.ChatMode.SERVER -> edu.stanford.openjarvis.android.data.model.ChatMode.LOCAL_DEVICE
                                        edu.stanford.openjarvis.android.data.model.ChatMode.LOCAL_DEVICE -> edu.stanford.openjarvis.android.data.model.ChatMode.LOCAL_TERMUX
                                        edu.stanford.openjarvis.android.data.model.ChatMode.LOCAL_TERMUX -> edu.stanford.openjarvis.android.data.model.ChatMode.SERVER
                                    }
                                    viewModel.setChatMode(next)
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isOfflineMode) colors.success else colors.accent),
                            )
                            Text(
                                modeLabel,
                                fontSize = 12.sp,
                                color = if (isOfflineMode) colors.success else colors.textSecondary,
                                fontWeight = FontWeight.Medium,
                            )
                        }

                        if (!isOfflineMode) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (state.deepResearch) colors.accentSubtle else Color.Transparent)
                                    .border(1.dp, if (state.deepResearch) colors.accent else colors.border, RoundedCornerShape(50))
                                    .clickable(enabled = !state.streamState.isStreaming) {
                                        viewModel.setDeepResearch(!state.deepResearch)
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = if (state.deepResearch) colors.accent else colors.textTertiary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    "Deep Research",
                                    fontSize = 12.sp,
                                    color = if (state.deepResearch) colors.accent else colors.textTertiary,
                                    fontWeight = if (state.deepResearch) FontWeight.Medium else FontWeight.Normal,
                                )
                            }
                        }
                        if (state.deepResearch && !isOfflineMode && state.corpusSyncing && state.corpusItemsSynced > 0) {
                            Text(
                                "Searching ${state.corpusItemsSynced} items…",
                                color = colors.textTertiary,
                                fontSize = 11.sp,
                            )
                        }
                    }

                    // Composer box
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.inputBg)
                            .border(1.dp, colors.inputBorder, RoundedCornerShape(18.dp))
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 7.dp),
                        ) {
                            if (input.isEmpty()) {
                                Text(
                                    text = if (state.selectedModel.isNotBlank() || state.deepResearch) "Message OpenJarvis…" else "Pick a model first…",
                                    color = colors.textTertiary,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                            BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.text),
                                cursorBrush = SolidColor(colors.accent),
                                maxLines = 6,
                                enabled = !state.streamState.isStreaming,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (isCurrentStreaming) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(colors.error)
                                    .clickable { viewModel.stopStreaming() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Stop, "Stop", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        } else {
                            if (state.settings.speechEnabled) {
                                val micBg = if (state.isRecording) colors.error else Color.Transparent
                                val micTint = when {
                                    state.isRecording -> Color.White
                                    state.speechHealth.available -> colors.textSecondary
                                    else -> colors.textTertiary
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(micBg)
                                        .clickable(enabled = !state.isTranscribing) {
                                            if (state.isRecording) {
                                                viewModel.stopRecordingAndTranscribe { transcribed ->
                                                    input = if (input.isBlank()) transcribed else "$input $transcribed"
                                                }
                                            } else {
                                                val hasPerm = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO,
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (hasPerm) viewModel.startRecording()
                                                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (state.isTranscribing) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.accent)
                                    } else {
                                        Icon(
                                            if (state.isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                                            contentDescription = "Voice dictation",
                                            tint = micTint,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            }

                            val canSend = input.isNotBlank() && !state.streamState.isStreaming
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (canSend) colors.accent else colors.bgTertiary)
                                    .clickable(enabled = canSend) {
                                        val msg = input
                                        input = ""
                                        viewModel.sendChatMessage(msg)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Send,
                                    contentDescription = "Send",
                                    tint = if (canSend) colors.onAccent else colors.textTertiary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Landscape / tablet docked SystemPanel
            if (showSidePanel) {
                Box(
                    modifier = Modifier
                        .width(280.dp)
                        .fillMaxHeight()
                        .background(colors.bg)
                        .border(1.dp, colors.border),
                ) {
                    SystemPanelContent(
                        savings = state.savings,
                        energy = state.energy,
                        liveEnergy = state.liveEnergy,
                        telemetryStats = state.telemetryStats,
                        optInEnabled = state.settings.optInEnabled,
                        onOpenOptIn = { viewModel.setOptInModalOpen(true) },
                        onClose = { viewModel.setSystemPanelSheetOpen(false) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickHintCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = OpenJarvisTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.bgSecondary)
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(icon, null, tint = colors.accent, modifier = Modifier.size(15.dp))
        Text(label, color = colors.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    }
}

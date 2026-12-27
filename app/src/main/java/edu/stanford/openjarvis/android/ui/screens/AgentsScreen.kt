package edu.stanford.openjarvis.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import edu.stanford.openjarvis.android.data.model.AgentTemplate
import edu.stanford.openjarvis.android.data.model.ManagedAgent
import edu.stanford.openjarvis.android.ui.components.HudPanel
import edu.stanford.openjarvis.android.ui.components.OpenJarvisMarkdown
import edu.stanford.openjarvis.android.ui.components.StatusPill
import edu.stanford.openjarvis.android.ui.components.StreamingDots
import edu.stanford.openjarvis.android.ui.components.ToolCallCard
import edu.stanford.openjarvis.android.ui.components.statusTint
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.util.OpenJarvisUtils
import edu.stanford.openjarvis.android.viewmodel.MainUiState
import edu.stanford.openjarvis.android.viewmodel.OpenJarvisViewModel
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun AgentsScreen(
    state: MainUiState,
    viewModel: OpenJarvisViewModel,
    modifier: Modifier = Modifier,
) {
    var showWizard by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshManagedAgents()
    }

    val selected = state.selectedAgent
    if (selected != null) {
        AgentDetailView(
            agent = selected,
            state = state,
            viewModel = viewModel,
            onBack = { viewModel.selectAgent(null) },
            modifier = modifier,
        )
        return
    }

    val colors = OpenJarvisTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Agents", style = MaterialTheme.typography.headlineMedium, color = colors.text)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.refreshManagedAgents() }) {
                    Icon(Icons.Outlined.Refresh, "Refresh", tint = colors.textSecondary)
                }
                Button(
                    onClick = { showWizard = true },
                    enabled = state.agentManagerAvailable != false,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Agent", fontSize = 12.5.sp)
                }
            }
        }
        Text(
            "Long-running autonomous agents that can monitor sources, run tasks on a schedule, and message you through connected channels.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )

        if (state.agentManagerAvailable == false) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.amberSubtle)
                    .border(1.dp, colors.warning.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.WarningAmber, null, tint = colors.amber, modifier = Modifier.size(18.dp))
                Text(
                    "Agent manager is not enabled. Set agent_manager.enabled = true in your server config.",
                    color = colors.amber,
                    fontSize = 12.sp,
                )
            }
        }

        if (state.managedAgents.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.SmartToy, null, tint = colors.textTertiary.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                Text("No agents yet", color = colors.textSecondary, fontWeight = FontWeight.Medium)
                Text("Create your first agent to get started with autonomous task management.", color = colors.textTertiary, fontSize = 12.5.sp)
                Button(
                    onClick = { showWizard = true },
                    enabled = state.agentManagerAvailable != false,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                ) {
                    Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Launch your first agent")
                }
            }
        } else {
            state.managedAgents.forEach { agent ->
                AgentCard(
                    agent = agent,
                    onClick = { viewModel.selectAgent(agent.id) },
                    onRun = { viewModel.runAgent(agent.id) },
                    onPause = { viewModel.pauseAgent(agent.id) },
                    onResume = { viewModel.resumeAgent(agent.id) },
                    onRecover = { viewModel.recoverAgent(agent.id) },
                    onDelete = { viewModel.deleteAgent(agent.id) },
                )
            }
        }
    }

    if (showWizard) {
        LaunchAgentWizardDialog(
            state = state,
            viewModel = viewModel,
            onDismiss = { showWizard = false },
        )
    }
}

@Composable
private fun AgentCard(
    agent: ManagedAgent,
    onClick: () -> Unit,
    onRun: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRecover: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = OpenJarvisTheme.colors
    val scheduleType = agent.config["schedule_type"]?.jsonPrimitive?.content
    val scheduleValue = agent.config["schedule_value"]?.jsonPrimitive?.content

    HudPanel(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(colors.accentSubtle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.SmartToy, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(agent.name, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                    Text(agent.agentType, color = colors.textTertiary, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace)
                }
                StatusPill(agent.status.replace('_', ' '), statusTint(agent.status, colors))
            }

            if (!agent.currentActivity.isNullOrBlank()) {
                Text(agent.currentActivity, color = colors.accent, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(OpenJarvisUtils.formatSchedule(scheduleType, scheduleValue), color = colors.textSecondary, fontSize = 11.5.sp)
                Text("·", color = colors.textTertiary, fontSize = 11.5.sp)
                Text("${agent.totalRuns ?: 0} runs", color = colors.textSecondary, fontSize = 11.5.sp)
                Text("·", color = colors.textTertiary, fontSize = 11.5.sp)
                Text(OpenJarvisUtils.formatRelativeTimeFromEpochSeconds(agent.lastRunAt), color = colors.textTertiary, fontSize = 11.5.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onRun,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp),
                ) {
                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Run", fontSize = 11.5.sp)
                }
                if (agent.status == "paused") {
                    OutlinedButton(onClick = onResume, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp), modifier = Modifier.height(32.dp)) {
                        Text("Resume", fontSize = 11.5.sp)
                    }
                } else {
                    OutlinedButton(onClick = onPause, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp), modifier = Modifier.height(32.dp)) {
                        Icon(Icons.Outlined.Pause, null, Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pause", fontSize = 11.5.sp)
                    }
                }
                if (agent.status == "error" || agent.status == "stalled") {
                    OutlinedButton(onClick = onRecover, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp), modifier = Modifier.height(32.dp)) {
                        Icon(Icons.Outlined.Restore, null, Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Recover", fontSize = 11.5.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, "Delete", tint = colors.error, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun AgentDetailView(
    agent: ManagedAgent,
    state: MainUiState,
    viewModel: OpenJarvisViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    val tabs = listOf("Interact", "Overview", "Data Sources", "Channels", "Tasks", "Memory", "Learning", "Logs")
    var selectedTab by remember { mutableIntStateOf(0) }
    var messageInput by remember { mutableStateOf("") }
    var taskInput by remember { mutableStateOf("") }
    var channelInput by remember { mutableStateOf("") }
    val currentInstruction = remember(agent.id, agent.config) {
        agent.config["instruction"]?.jsonPrimitive?.content.orEmpty()
    }
    var instructionDraft by remember(agent.id) { mutableStateOf(currentInstruction) }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Column(modifier = Modifier.padding(start = 10.dp, end = 16.dp, top = 10.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = colors.textSecondary)
                }
                Column(Modifier.weight(1f)) {
                    Text(agent.name, style = MaterialTheme.typography.titleMedium, color = colors.text)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(agent.status.replace('_', ' '), statusTint(agent.status, colors))
                        Text(agent.agentType, color = colors.textTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }
                OutlinedButton(onClick = { viewModel.runAgent(agent.id) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(15.dp))
                    Text("Run", fontSize = 12.sp)
                }
            }
        }

        // Scrollable 8 tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tabs.forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Text(
                    text = label,
                    color = if (active) colors.accent else colors.textSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) colors.accentSubtle else colors.bgSecondary)
                        .clickable { selectedTab = idx }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = colors.border)

        when (selectedTab) {
            0 -> {
                // Interact
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (state.agentMessages.isEmpty() && !state.agentStreaming) {
                            Text("Send a message to trigger this agent with tools and traces.", color = colors.textTertiary, fontSize = 13.sp)
                        }
                        state.agentMessages.forEach { m ->
                            val isUser = m.direction == "user_to_agent"
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isUser) colors.userBubble else colors.surface)
                                        .border(1.dp, if (isUser) colors.accent.copy(alpha = 0.25f) else colors.border, RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                ) {
                                    if (isUser) Text(m.content, color = colors.userBubbleText, fontSize = 13.5.sp)
                                    else OpenJarvisMarkdown(m.content)
                                }
                            }
                        }
                        if (state.agentStreaming) {
                            state.agentStreamingTools.forEach { ToolCallCard(it) }
                            if (state.agentStreamingContent.isNotBlank()) OpenJarvisMarkdown(state.agentStreamingContent)
                            else StreamingDots(state.agentStreamingPhase)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { messageInput = it },
                            placeholder = { Text("Ask ${agent.name}…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                val t = messageInput
                                messageInput = ""
                                viewModel.sendAgentMessage(agent.id, t)
                            },
                            enabled = messageInput.isNotBlank() && !state.agentStreaming,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Send, "Send", Modifier.size(16.dp))
                        }
                    }
                }
            }
            1 -> {
                // Overview
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HudPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Instruction", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            OutlinedTextField(
                                value = instructionDraft,
                                onValueChange = { instructionDraft = it },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = { viewModel.updateAgentInstruction(agent.id, instructionDraft) },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            ) { Text("Save Instruction", fontSize = 12.sp) }
                        }
                    }
                    HudPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Configuration & Stats", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Total runs: ${agent.totalRuns ?: 0}", color = colors.textSecondary, fontSize = 12.5.sp)
                            Text("Total tokens: ${agent.totalTokens ?: 0}", color = colors.textSecondary, fontSize = 12.5.sp)
                            Text("Cost: ${String.format("$%.4f", agent.totalCost ?: 0.0)}", color = colors.textSecondary, fontSize = 12.5.sp)
                            Text(
                                OpenJarvisUtils.formatJsonObject(agent.config),
                                color = colors.textTertiary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
            2 -> {
                // Data Sources summary
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Connected Sources for Retrieval", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    state.connectors.forEach { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(colors.surface).border(1.dp, colors.border, RoundedCornerShape(8.dp)).padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(c.displayName, color = colors.text, fontSize = 13.sp)
                            StatusPill(if (c.connected) "Connected (${c.chunks})" else "Not connected", if (c.connected) colors.success else colors.textTertiary)
                        }
                    }
                }
            }
            3 -> {
                // Channels
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = channelInput,
                            onValueChange = { channelInput = it },
                            placeholder = { Text("channel type (e.g. slack, telegram)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = { viewModel.bindAgentChannel(agent.id, channelInput.trim()); channelInput = "" },
                            enabled = channelInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        ) { Text("Bind") }
                    }
                    state.agentChannels.forEach { ch ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(colors.surface).border(1.dp, colors.border, RoundedCornerShape(8.dp)).padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(ch.channelType, color = colors.text, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                Text(ch.routingMode, color = colors.textTertiary, fontSize = 11.sp)
                            }
                            IconButton(onClick = { viewModel.unbindAgentChannel(agent.id, ch.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, "Unbind", tint = colors.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            4 -> {
                // Tasks
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = taskInput,
                            onValueChange = { taskInput = it },
                            placeholder = { Text("Add a task for this agent…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = { viewModel.createAgentTask(agent.id, taskInput.trim()); taskInput = "" },
                            enabled = taskInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        ) { Text("Add") }
                    }
                    state.agentTasks.forEach { task ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(colors.surface).border(1.dp, colors.border, RoundedCornerShape(8.dp)).padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(task.description, color = colors.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            StatusPill(task.status, statusTint(task.status, colors))
                        }
                    }
                }
            }
            5 -> {
                // Memory
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Summary Memory", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    HudPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = agent.summaryMemory.ifBlank { "No summary memory recorded yet." },
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
            6 -> {
                // Learning
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.triggerAgentLearning(agent.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    ) { Text("Run Learning Update") }
                    if (state.agentLearningLog.isEmpty()) {
                        Text("No learning events logged yet.", color = colors.textTertiary, fontSize = 12.5.sp)
                    } else {
                        state.agentLearningLog.forEach { entry ->
                            HudPanel(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(entry.eventType, color = colors.accent, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                        Text(OpenJarvisUtils.formatRelativeTimeFromEpochSeconds(entry.createdAt), color = colors.textTertiary, fontSize = 10.5.sp)
                                    }
                                    Text(entry.description, color = colors.text, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }
            }
            7 -> {
                // Logs / Traces
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.agentTraces.isEmpty()) {
                        Text("No execution traces yet.", color = colors.textTertiary, fontSize = 12.5.sp)
                    } else {
                        state.agentTraces.forEach { tr ->
                            val isSelected = state.selectedAgentTraceDetail?.id == tr.id
                            HudPanel(
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.loadAgentTraceDetail(agent.id, tr.id) },
                                accentBorder = isSelected,
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(tr.outcome, statusTint(tr.outcome, colors))
                                        Text("${tr.steps} steps · ${OpenJarvisUtils.formatDurationSeconds(tr.duration)}", color = colors.textTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    tr.errorMessage?.let { Text(it, color = colors.error, fontSize = 11.5.sp) }
                                    AnimatedVisibility(isSelected && state.selectedAgentTraceDetail != null) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            HorizontalDivider(color = colors.borderSubtle)
                                            state.selectedAgentTraceDetail?.steps?.forEach { st ->
                                                Text(
                                                    "[${st.stepType}] (${OpenJarvisUtils.formatDurationSeconds(st.duration)}) ${st.output.take(180)}",
                                                    color = colors.textSecondary,
                                                    fontSize = 11.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LaunchAgentWizardDialog(
    state: MainUiState,
    viewModel: OpenJarvisViewModel,
    onDismiss: () -> Unit,
) {
    val colors = OpenJarvisTheme.colors
    var selectedTemplate by remember { mutableStateOf<AgentTemplate?>(null) }
    var name by remember { mutableStateOf("") }
    var instruction by remember { mutableStateOf("") }
    var scheduleType by remember { mutableStateOf("manual") }
    var scheduleValue by remember { mutableStateOf("") }
    val selectedTools = remember { mutableStateListOf<String>() }
    var creating by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 600.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("New Agent", style = MaterialTheme.typography.titleMedium, color = colors.text)

            if (state.templates.isNotEmpty()) {
                Text("Template (optional)", color = colors.textSecondary, fontSize = 12.sp)
                state.templates.forEach { tpl ->
                    val active = selectedTemplate?.id == tpl.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) colors.accentSubtle else colors.bgSecondary)
                            .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(8.dp))
                            .clickable {
                                selectedTemplate = tpl
                                if (name.isBlank()) name = tpl.name
                            }
                            .padding(10.dp),
                    ) {
                        Text(tpl.name, color = colors.text, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        Text(tpl.description, color = colors.textTertiary, fontSize = 11.5.sp)
                    }
                }
            }

            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Agent name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = instruction, onValueChange = { instruction = it }, label = { Text("Instruction / goal") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Text("Schedule", color = colors.textSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("manual", "interval", "daily", "cron").forEach { st ->
                    val active = scheduleType == st
                    Text(
                        st,
                        color = if (active) colors.onAccent else colors.textSecondary,
                        fontSize = 11.5.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) colors.accent else colors.bgSecondary)
                            .clickable { scheduleType = st }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            if (scheduleType != "manual") {
                OutlinedTextField(
                    value = scheduleValue,
                    onValueChange = { scheduleValue = it },
                    label = { Text(if (scheduleType == "interval") "Seconds (e.g. 3600)" else if (scheduleType == "daily") "HH:MM" else "Cron expression") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (state.availableTools.isNotEmpty()) {
                Text("Tools", color = colors.textSecondary, fontSize = 12.sp)
                state.availableTools.take(10).forEach { tool ->
                    val checked = tool.name in selectedTools
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (checked) selectedTools.remove(tool.name) else selectedTools.add(tool.name)
                        },
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) selectedTools.add(tool.name) else selectedTools.remove(tool.name)
                            },
                        )
                        Column {
                            Text(tool.name, color = colors.text, fontSize = 12.5.sp, fontFamily = FontFamily.Monospace)
                            Text(tool.description, color = colors.textTertiary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        creating = true
                        viewModel.createAgent(
                            name = name.trim(),
                            agentType = selectedTemplate?.agentType ?: "orchestrator",
                            templateId = selectedTemplate?.id,
                            instruction = instruction.trim(),
                            scheduleType = scheduleType,
                            scheduleValue = scheduleValue.trim(),
                            model = state.selectedModel,
                            tools = selectedTools.toList(),
                        ) { ok ->
                            creating = false
                            if (ok) onDismiss()
                        }
                    },
                    enabled = name.isNotBlank() && !creating,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.weight(1f),
                ) { Text(if (creating) "Launching…" else "Launch") }
            }
        }
    }
}

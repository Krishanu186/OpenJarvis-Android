package edu.stanford.openjarvis.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import edu.stanford.openjarvis.android.data.model.AppSettings
import edu.stanford.openjarvis.android.data.model.EnergyData
import edu.stanford.openjarvis.android.data.model.LiveEnergyMetrics
import edu.stanford.openjarvis.android.data.model.ModelInfo
import edu.stanford.openjarvis.android.data.model.OpenJarvisCatalog
import edu.stanford.openjarvis.android.data.model.PendingApproval
import edu.stanford.openjarvis.android.data.model.SavingsData
import edu.stanford.openjarvis.android.data.model.TelemetryStats
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.util.OpenJarvisUtils
import kotlin.math.roundToInt

/**
 * Replicates `CommandPalette.tsx` (Installed Models / Download / Cloud Models).
 */
@Composable
fun ModelPickerDialog(
    models: List<ModelInfo>,
    selectedModel: String,
    pulling: String?,
    deleting: String?,
    error: String?,
    success: String?,
    onSelectModel: (String) -> Unit,
    onPullModel: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = OpenJarvisTheme.colors
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var customModel by remember { mutableStateOf("") }

    val installedIds = remember(models) { models.map { it.id }.toSet() }
    val filteredInstalled = remember(models, query) {
        if (query.isBlank()) models else models.filter { it.id.contains(query, ignoreCase = true) }
    }
    val filteredCatalogue = remember(installedIds, query) {
        OpenJarvisCatalog.CATALOGUE_MODELS.filter {
            it.id !in installedIds && (query.isBlank() || it.id.contains(query, true) || it.desc.contains(query, true))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 580.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp)),
        ) {
            // Header + Tabs
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Models", style = MaterialTheme.typography.titleMedium, color = colors.text, modifier = Modifier.weight(1f))
                Text(
                    "Refresh",
                    color = colors.accent,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable(onClick = onRefresh).padding(8.dp),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.textTertiary)
                }
            }

            TabRow(
                selectedTabIndex = tab,
                containerColor = colors.surface,
                contentColor = colors.accent,
                indicator = { positions ->
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[tab]),
                        color = colors.accent,
                    )
                },
            ) {
                listOf("Installed (${models.size})", "Download", "Cloud").forEachIndexed { idx, label ->
                    Tab(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        text = {
                            Text(
                                label,
                                fontSize = 12.sp,
                                color = if (tab == idx) colors.accent else colors.textTertiary,
                                maxLines = 1,
                            )
                        },
                    )
                }
            }

            if (tab != 2) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(if (tab == 0) "Search installed models…" else "Search catalogue…", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, null, tint = colors.textTertiary, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
            }

            if (!error.isNullOrBlank()) {
                Text(
                    text = error,
                    color = colors.error,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().background(colors.errorSubtle).padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            if (!success.isNullOrBlank()) {
                Text(
                    text = "Downloaded $success",
                    color = colors.success,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().background(colors.successSubtle).padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            when (tab) {
                0 -> {
                    if (filteredInstalled.isEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                if (models.isEmpty()) "No models returned by server. Check Settings → Connection or Download tab."
                                else "No matching models.",
                                color = colors.textTertiary,
                                fontSize = 13.sp,
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                            items(filteredInstalled, key = { it.id }) { m ->
                                val isSelected = m.id == selectedModel
                                val isEmbed = OpenJarvisUtils.isEmbedOnlyModel(m.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectModel(m.id) }
                                        .background(if (isSelected) colors.accentSubtle else Color.Transparent)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Outlined.Memory, null, tint = if (isSelected) colors.accent else colors.textTertiary, modifier = Modifier.size(18.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(m.id, color = colors.text, fontSize = 13.5.sp, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal)
                                        val sub = buildString {
                                            if (m.ownedBy.isNotBlank()) append(m.ownedBy)
                                            if (isEmbed) append(if (isNotEmpty()) " · embedding" else "embedding")
                                        }
                                        if (sub.isNotBlank()) Text(sub, color = colors.textTertiary, fontSize = 11.sp)
                                    }
                                    if (isSelected) Icon(Icons.Outlined.Check, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                    if (deleting == m.id) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.error)
                                    } else {
                                        IconButton(onClick = { onDeleteModel(m.id) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Outlined.DeleteOutline, "Delete", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                HorizontalDivider(color = colors.borderSubtle)
                            }
                        }
                    }
                }
                1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = customModel,
                            onValueChange = { customModel = it },
                            placeholder = { Text("Custom model (e.g. llama3.2:3b)", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                onPullModel(customModel)
                                customModel = ""
                            },
                            enabled = customModel.isNotBlank() && pulling == null,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        ) { Text("Pull") }
                    }
                    LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                        items(filteredCatalogue, key = { it.id }) { m ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(m.id, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text("${m.desc} · ${m.size}", color = colors.textTertiary, fontSize = 11.sp)
                                }
                                if (pulling == m.id) {
                                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.accent)
                                } else {
                                    OutlinedButton(onClick = { onPullModel(m.id) }, enabled = pulling == null) {
                                        Icon(Icons.Outlined.Download, null, Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Pull", fontSize = 12.sp)
                                    }
                                }
                            }
                            HorizontalDivider(color = colors.borderSubtle)
                        }
                    }
                }
                2 -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Text(
                                "Cloud provider API keys are configured on the OpenJarvis server environment (e.g. OPENAI_API_KEY, ANTHROPIC_API_KEY, GEMINI_API_KEY). Once configured, their models appear under Installed Models.",
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                            )
                        }
                        items(OpenJarvisCatalog.CLOUD_PROVIDERS) { provider ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.bgSecondary)
                                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Outlined.Cloud, null, tint = colors.accent, modifier = Modifier.size(15.dp))
                                    Text(provider.name, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Spacer(Modifier.weight(1f))
                                    Text(provider.envKey, color = colors.textTertiary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                                provider.models.forEach { cm ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onSelectModel(cm.id) }
                                            .padding(vertical = 4.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(cm.id, color = colors.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                            Text(cm.desc, color = colors.textTertiary, fontSize = 11.sp)
                                        }
                                        Text("Use", color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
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

/**
 * Replicates `SystemPanel.tsx`.
 */
@Composable
fun SystemPanelContent(
    savings: SavingsData?,
    energy: EnergyData?,
    liveEnergy: LiveEnergyMetrics?,
    telemetryStats: TelemetryStats?,
    optInEnabled: Boolean,
    onOpenOptIn: () -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    val promptTokens = savings?.totalPromptTokens ?: 0L
    val completionTokens = savings?.totalCompletionTokens ?: 0L

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "SYSTEM",
                color = colors.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
            )
            if (onClose != null) {
                IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Close, "Close panel", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Session
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("SESSION", color = colors.textTertiary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatCard(
                    icon = Icons.Outlined.Tag,
                    label = "Requests",
                    value = (savings?.totalCalls ?: telemetryStats?.totalRequests ?: 0).toString(),
                    modifier = Modifier.weight(1f),
                )
                MiniStatCard(
                    icon = Icons.Outlined.Tag,
                    label = "Output Tok",
                    value = OpenJarvisUtils.formatCompactNumber(completionTokens.takeIf { it > 0 } ?: (telemetryStats?.totalTokens ?: 0L)),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Device telemetry
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("DEVICE", color = colors.textTertiary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
            if (energy?.cpuTempC != null || energy?.gpuTempC != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (energy.cpuTempC != null) {
                        MiniStatCard(Icons.Outlined.Thermostat, "CPU Temp", "${energy.cpuTempC.roundToInt()}", "°C", modifier = Modifier.weight(1f))
                    }
                    if (energy.gpuTempC != null) {
                        MiniStatCard(Icons.Outlined.Thermostat, "GPU Temp", "${energy.gpuTempC.roundToInt()}", "°C", modifier = Modifier.weight(1f))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatCard(
                    icon = Icons.Outlined.Bolt,
                    label = "Power",
                    value = String.format("%.1f", liveEnergy?.powerW ?: energy?.avgPowerW ?: 0.0),
                    unit = "W",
                    modifier = Modifier.weight(1f),
                )
                MiniStatCard(
                    icon = Icons.Outlined.Bolt,
                    label = "Energy",
                    value = String.format("%.1f", (liveEnergy?.energyJ ?: energy?.totalEnergyJ ?: 0.0) / 1000.0),
                    unit = "kJ",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Cost comparison
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("COST COMPARISON", color = colors.textTertiary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accentSubtle)
                    .border(1.dp, colors.accent, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Storage, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                Text("Local", color = colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text(
                    String.format("$%.4f", savings?.localCost ?: 0.0),
                    color = colors.success,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                )
            }
            OpenJarvisCatalog.CLOUD_PRICING.forEach { p ->
                val cost = OpenJarvisUtils.cloudCostUsd(promptTokens, completionTokens, p.inputPerMillion, p.outputPerMillion)
                val saved = cost - (savings?.localCost ?: 0.0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.bgSecondary)
                        .border(1.dp, if (p.primary) colors.accent.copy(alpha = 0.5f) else colors.borderSubtle, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Cloud, null, tint = colors.textTertiary, modifier = Modifier.size(15.dp))
                    Text(
                        p.name,
                        color = if (p.primary) colors.text else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (p.primary) FontWeight.Medium else FontWeight.Normal,
                        modifier = Modifier.weight(1f),
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(String.format("$%.4f", cost), color = colors.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                        if (saved > 0.0001) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Outlined.TrendingDown, null, tint = colors.success, modifier = Modifier.size(10.dp))
                                Text(String.format("$%.4f", saved), color = colors.success, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        }

        // Leaderboard
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("LEADERBOARD", color = colors.textTertiary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (optInEnabled) colors.accentSubtle else colors.bgSecondary)
                    .border(1.dp, if (optInEnabled) colors.accent else colors.border, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenOptIn)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.EmojiEvents, null, tint = if (optInEnabled) colors.accent else colors.textTertiary, modifier = Modifier.size(16.dp))
                Text(
                    if (optInEnabled) "Sharing Savings" else "Share Your Savings",
                    color = if (optInEnabled) colors.accent else colors.textSecondary,
                    fontSize = 12.5.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (optInEnabled) "ON" else "OFF",
                    color = if (optInEnabled) colors.onAccent else colors.textTertiary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (optInEnabled) colors.accent else colors.bgTertiary)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
            Row(
                modifier = Modifier
                    .clickable { openExternalUrl(context, "https://open-jarvis.github.io/OpenJarvis/leaderboard") }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.OpenInNew, null, tint = colors.textTertiary, modifier = Modifier.size(12.dp))
                Text("View Leaderboard", color = colors.textTertiary, fontSize = 11.5.sp)
            }
        }
    }
}

/**
 * Replicates `ApprovalBell.tsx`.
 */
@Composable
fun ApprovalsDialog(
    approvals: List<PendingApproval>,
    processingIds: Set<String>,
    onApprove: (String) -> Unit,
    onDeny: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = OpenJarvisTheme.colors
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 520.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.bgSecondary)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Notifications, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Text("Agent Approvals", style = MaterialTheme.typography.titleMedium, color = colors.text, modifier = Modifier.weight(1f))
                if (approvals.isNotEmpty()) {
                    StatusPill("${approvals.size} pending", colors.error)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Close, "Close", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                }
            }
            HorizontalDivider(color = colors.border)

            if (approvals.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = colors.textTertiary.copy(alpha = 0.45f), modifier = Modifier.size(30.dp))
                    Text("No pending approvals", color = colors.textSecondary, fontSize = 14.sp)
                }
            } else {
                LazyColumn {
                    items(approvals, key = { it.id }) { action ->
                        var expanded by remember { mutableStateOf(false) }
                        val busy = action.id in processingIds
                        val tierColor = when (action.tier.lowercase()) {
                            "high" -> colors.error
                            "medium" -> colors.warning
                            "low" -> colors.accent
                            else -> colors.textSecondary
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(action.actionType, color = colors.accent, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(action.tier.uppercase(), tierColor)
                                    Text(OpenJarvisUtils.formatRelativeTimeFromIso(action.createdAt), color = colors.textTertiary, fontSize = 10.sp)
                                }
                            }
                            Text(action.description, color = colors.text, fontSize = 13.5.sp)
                            if (action.payload.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.clickable { expanded = !expanded },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = colors.textTertiary, modifier = Modifier.size(14.dp))
                                    Text(if (expanded) "Hide details" else "View details", color = colors.textTertiary, fontSize = 11.sp)
                                }
                                AnimatedVisibility(expanded) {
                                    Text(
                                        text = OpenJarvisUtils.formatJsonObject(action.payload),
                                        color = colors.textSecondary,
                                        fontSize = 10.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(colors.bgTertiary).padding(10.dp),
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                                OutlinedButton(
                                    onClick = { onApprove(action.id) },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, null, tint = colors.success, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Approve", color = colors.success, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { onDeny(action.id) },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Outlined.Cancel, null, tint = colors.error, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Deny", color = colors.error, fontSize = 12.sp)
                                }
                            }
                        }
                        HorizontalDivider(color = colors.border)
                    }
                }
            }
        }
    }
}

/**
 * Replicates `OptInModal.tsx`.
 */
@Composable
fun OptInDialog(
    settings: AppSettings,
    onSave: (enabled: Boolean, name: String, email: String, analyticsEnabled: Boolean, onDone: (Result<Unit>) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = OpenJarvisTheme.colors
    var name by remember { mutableStateOf(settings.optInDisplayName) }
    var email by remember { mutableStateOf(settings.optInEmail) }
    var analytics by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.bg)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(colors.accentSubtle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.EmojiEvents, null, tint = colors.accent)
                }
                Text("Share Your Savings", style = MaterialTheme.typography.titleMedium, color = colors.text, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Close, null, tint = colors.textTertiary)
                }
            }
            Text(
                "Opt in to share anonymized local-inference savings on the OpenJarvis leaderboard.",
                color = colors.textSecondary,
                fontSize = 13.sp,
            )
            if (!error.isNullOrBlank()) {
                Text(error!!, color = colors.error, fontSize = 12.sp)
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                label = { Text("Display name (public)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; error = null },
                label = { Text("Email (not displayed)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Optional usage analytics", color = colors.textSecondary, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                Switch(checked = analytics, onCheckedChange = { analytics = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        if (name.trim().length !in 2..30) {
                            error = "Display name must be 2–30 characters."
                            return@Button
                        }
                        if (!OpenJarvisUtils.isValidEmail(email)) {
                            error = "Please enter a valid email address."
                            return@Button
                        }
                        saving = true
                        onSave(true, name, email, analytics) {
                            saving = false
                            onDismiss()
                        }
                    },
                    enabled = !saving,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.weight(1f),
                ) { Text(if (saving) "Saving…" else "Join") }
            }
        }
    }
}

package edu.stanford.openjarvis.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.stanford.openjarvis.android.data.model.OpenJarvisCatalog
import edu.stanford.openjarvis.android.data.model.TraceStep
import edu.stanford.openjarvis.android.ui.components.HudPanel
import edu.stanford.openjarvis.android.ui.components.MiniStatCard
import edu.stanford.openjarvis.android.ui.components.StatusPill
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.util.OpenJarvisUtils
import edu.stanford.openjarvis.android.viewmodel.MainUiState
import edu.stanford.openjarvis.android.viewmodel.OpenJarvisViewModel
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun DashboardScreen(
    state: MainUiState,
    viewModel: OpenJarvisViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    val stamp = remember {
        Instant.now().atOffset(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " UTC"
    }
    var selectedTraceId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshDashboard()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text("System Overview", style = MaterialTheme.typography.headlineMedium, color = colors.text)
                Text(
                    "Live telemetry for the on-device inference engine — power draw, token throughput, and cost savings versus cloud APIs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            IconButton(onClick = { viewModel.refreshDashboard() }) {
                Icon(Icons.Outlined.Refresh, "Refresh", tint = colors.textSecondary)
            }
        }
        Text(stamp, color = colors.textTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)

        // Energy Monitoring panel
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Bolt, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                    Text("Energy Monitoring", color = colors.textTertiary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                val energy = state.energy
                if (energy == null) {
                    Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        Text(
                            state.telemetryError ?: "awaiting telemetry stream…",
                            color = colors.textTertiary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        )
                    }
                } else {
                    val thermalLabel = when {
                        energy.avgPowerW < 50.0 -> "Cool"
                        energy.avgPowerW < 150.0 -> "Warm"
                        else -> "Hot"
                    }
                    val thermalColor = when (thermalLabel) {
                        "Cool" -> colors.success
                        "Warm" -> colors.warning
                        else -> colors.error
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStatCard(Icons.Outlined.Bolt, "Total Energy", String.format("%.1f", energy.totalEnergyJ / 1000.0), "kJ", modifier = Modifier.weight(1f))
                        MiniStatCard(Icons.Outlined.Speed, "Energy / Token", String.format("%.3f", energy.energyPerTokenJ), "J", modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStatCard(Icons.Outlined.Thermostat, "Avg Power", String.format("%.1f", energy.avgPowerW), "W", modifier = Modifier.weight(1f))
                        MiniStatCard(Icons.Outlined.Tag, "Requests", (state.savings?.totalCalls ?: state.telemetryStats?.totalRequests ?: 0).toString(), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStatCard(Icons.Outlined.Speed, "Thermal", thermalLabel, valueColor = thermalColor, modifier = Modifier.weight(1f))
                        MiniStatCard(
                            Icons.Outlined.Tag,
                            "Tokens Processed",
                            OpenJarvisUtils.formatCompactNumber(state.savings?.totalTokens ?: state.telemetryStats?.totalTokens ?: 0L),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (energy.samples.size > 1) {
                        val powers = energy.samples.map { it.powerW.toFloat() }
                        val maxP = (powers.maxOrNull() ?: 1f).coerceAtLeast(1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Power draw (W)", color = colors.textTertiary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.bgSecondary)
                                    .padding(12.dp),
                            ) {
                                val stepX = size.width / (powers.size - 1).coerceAtLeast(1)
                                // Horizontal guide lines
                                listOf(0f, 0.5f, 1f).forEach { frac ->
                                    val y = size.height * frac
                                    drawLine(colors.border, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                }
                                val path = Path()
                                powers.forEachIndexed { idx, p ->
                                    val x = idx * stepX
                                    val y = size.height * (1f - (p / maxP).coerceIn(0f, 1f))
                                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(
                                    path = path,
                                    color = colors.accent,
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cost Comparison panel
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.AttachMoney, null, tint = colors.success, modifier = Modifier.size(14.dp))
                    Text("Cost Comparison*", color = colors.textTertiary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                val savings = state.savings
                if (savings == null || savings.totalTokens == 0L) {
                    Box(Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
                        Text("awaiting first inference…", color = colors.textTertiary, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accentSubtle)
                            .border(1.dp, colors.accent, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.Storage, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Local (your hardware)", color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                            Text(
                                "${savings.totalCalls} requests · ${savings.totalTokens} tokens",
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(String.format("$%.4f", savings.localCost), color = colors.success, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                            Text("electricity only", color = colors.textTertiary, fontSize = 10.sp)
                        }
                    }

                    OpenJarvisCatalog.CLOUD_PRICING.forEach { p ->
                        val cost = OpenJarvisUtils.cloudCostUsd(savings.totalPromptTokens, savings.totalCompletionTokens, p.inputPerMillion, p.outputPerMillion)
                        val saved = cost - savings.localCost
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.bgSecondary)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.Cloud, null, tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                            Text(p.name, color = colors.textSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(String.format("$%.4f", cost), color = colors.text, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                                if (saved > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Icon(Icons.Outlined.TrendingDown, null, tint = colors.success, modifier = Modifier.size(11.dp))
                                        Text(String.format("$%.4f saved", saved), color = colors.success, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border)
                    Text(
                        "*Savings estimates assume local models produce roughly the same number of tokens per request, on average, as closed-source cloud models.",
                        color = colors.textTertiary,
                        fontSize = 10.5.sp,
                    )
                }
            }
        }

        // Trace Debugger panel
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.AccountTree, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                    Text("Trace Debugger", color = colors.textTertiary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                when {
                    state.tracesError != null -> {
                        Text(state.tracesError, color = colors.textTertiary, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                    state.traces.isEmpty() -> {
                        Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                            Text("No traces yet. Start making queries to see them here.", color = colors.textTertiary, fontSize = 12.5.sp)
                        }
                    }
                    else -> {
                        state.traces.forEach { trace ->
                            val isSelected = trace.id == selectedTraceId
                            val totalMs = trace.steps.sumOf { it.durationMs }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) colors.bgTertiary else colors.bgSecondary)
                                    .border(1.dp, if (isSelected) colors.accent.copy(alpha = 0.5f) else colors.borderSubtle, RoundedCornerShape(10.dp))
                                    .clickable { selectedTraceId = if (isSelected) null else trace.id }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(trace.query.ifBlank { "Untitled query" }, color = colors.text, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${trace.steps.size} steps", color = colors.textTertiary, fontSize = 11.sp)
                                    Text("·", color = colors.textTertiary, fontSize = 11.sp)
                                    Text(OpenJarvisUtils.formatDurationMs(totalMs), color = colors.textTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                    Text("·", color = colors.textTertiary, fontSize = 11.sp)
                                    Text(OpenJarvisUtils.formatRelativeTimeFromIso(trace.createdAt), color = colors.textTertiary, fontSize = 11.sp)
                                }
                                AnimatedVisibility(isSelected) {
                                    Column(
                                        modifier = Modifier.padding(top = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        trace.steps.forEachIndexed { idx, step ->
                                            TraceStepCard(index = idx + 1, step = step)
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
private fun TraceStepCard(index: Int, step: TraceStep) {
    val colors = OpenJarvisTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val stepColor = when (step.stepType) {
        "route" -> colors.accent
        "retrieve" -> colors.success
        "generate" -> colors.warning
        "tool_call", "respond" -> colors.purple
        else -> colors.textTertiary
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(8.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight, null, tint = colors.textTertiary, modifier = Modifier.size(14.dp))
            Text("$index", color = colors.textTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            StatusPill(step.stepType, stepColor)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Outlined.Schedule, null, tint = colors.textTertiary, modifier = Modifier.size(11.dp))
            Text(OpenJarvisUtils.formatDurationMs(step.durationMs), color = colors.textTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        AnimatedVisibility(expanded && step.data.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                HorizontalDivider(color = colors.borderSubtle)
                step.data.forEach { (k, v) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(k, color = colors.textTertiary, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(84.dp))
                        Text(v.toString().removeSurrounding("\""), color = colors.textSecondary, fontSize = 11.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

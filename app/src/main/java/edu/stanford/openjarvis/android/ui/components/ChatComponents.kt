package edu.stanford.openjarvis.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.stanford.openjarvis.android.data.model.ChatMessage
import edu.stanford.openjarvis.android.data.model.MessageTelemetry
import edu.stanford.openjarvis.android.data.model.ResearchSearchTrace
import edu.stanford.openjarvis.android.data.model.TokenUsage
import edu.stanford.openjarvis.android.data.model.ToolCallInfo
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.util.OpenJarvisUtils
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun StreamingDots(phase: String, modifier: Modifier = Modifier) {
    val colors = OpenJarvisTheme.colors
    val transition = rememberInfiniteTransition(label = "dots")
    Row(
        modifier = modifier.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { idx ->
                val alpha by transition.animateFloat(
                    initialValue = 0.25f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(520, delayMillis = idx * 140),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "dot$idx",
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .alpha(alpha)
                        .clip(CircleShape)
                        .background(colors.accent),
                )
            }
        }
        if (phase.isNotBlank()) {
            Text(
                text = phase,
                color = colors.textTertiary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
fun ToolCallCard(toolCall: ToolCallInfo, modifier: Modifier = Modifier) {
    val colors = OpenJarvisTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val preview = remember(toolCall.arguments) { OpenJarvisUtils.previewToolArgs(toolCall.arguments) }
    val statusColor = when (toolCall.status) {
        "success" -> colors.success
        "error" -> colors.error
        else -> colors.accent
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.bgTertiary)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(8.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(14.dp),
            )
            when (toolCall.status) {
                "running" -> CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    color = statusColor,
                    strokeWidth = 1.6.dp,
                )
                "success" -> Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(13.dp),
                )
                else -> Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = toolCall.tool,
                color = colors.text,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
            )
            if (!expanded && preview.isNotBlank()) {
                Text(
                    text = preview,
                    color = colors.textTertiary,
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (toolCall.latency != null) {
                Text(
                    text = OpenJarvisUtils.formatDurationMs(toolCall.latency),
                    color = colors.textTertiary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HorizontalDivider(color = colors.borderSubtle)
                if (toolCall.arguments.isNotBlank()) {
                    Text(
                        text = "ARGS",
                        color = colors.textTertiary,
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = OpenJarvisUtils.safeFormatJson(toolCall.arguments),
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.codeBg)
                            .padding(8.dp),
                    )
                }
                if (!toolCall.result.isNullOrBlank()) {
                    Text(
                        text = "RESULT",
                        color = colors.textTertiary,
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = toolCall.result.take(1500),
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.codeBg)
                            .padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ResearchTimeline(
    traces: List<ResearchSearchTrace>,
    isLive: Boolean,
    hasContent: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    var expanded by remember { mutableStateOf(true) }
    var prevHasContent by remember { mutableStateOf(false) }

    LaunchedEffect(hasContent) {
        if (hasContent && !prevHasContent) expanded = false
        prevHasContent = hasContent
    }

    if (isLive && traces.isEmpty() && !hasContent) {
        Row(
            modifier = modifier.padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(colors.accent))
            Text("Analyzing query…", color = colors.textTertiary, fontSize = 12.sp)
        }
        return
    }
    if (traces.isEmpty()) return

    val totalHits = traces.sumOf { it.numHits ?: 0 }
    val searchWord = if (traces.size == 1) "search" else "searches"
    val summary = if (totalHits > 0) "${traces.size} $searchWord · $totalHits results" else "${traces.size} $searchWord"

    Column(modifier = modifier.padding(bottom = 10.dp)) {
        Row(
            modifier = Modifier
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = summary, color = colors.textTertiary, fontSize = 11.5.sp)
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(14.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                traces.forEachIndexed { idx, trace ->
                    val active = trace.status == "pending" && isLive
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .padding(top = 5.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (active) colors.accent else colors.textTertiary.copy(alpha = 0.6f)),
                        )
                        Column {
                            Text(
                                text = "SEARCH ${idx + 1}",
                                color = if (active) colors.accent else colors.textTertiary,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp,
                            )
                            Text(
                                text = "“${trace.query}”",
                                color = colors.text,
                                fontSize = 13.sp,
                            )
                            val meta = listOfNotNull(
                                trace.person?.let { "person: $it" },
                                trace.timeRange?.let { "time: $it" },
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(text = meta, color = colors.textTertiary, fontSize = 11.sp)
                            }
                            if (trace.numHits != null) {
                                Text(
                                    text = "${trace.numHits} ${if (trace.numHits == 1) "result" else "results"}",
                                    color = colors.textTertiary,
                                    fontSize = 11.sp,
                                )
                            }
                            if (trace.topTitles.isNotEmpty()) {
                                Text(
                                    text = trace.topTitles.take(2).joinToString(" · "),
                                    color = colors.textTertiary.copy(alpha = 0.8f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                if (isLive && traces.all { it.status == "complete" } && !hasContent) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(colors.accent))
                        Text("Synthesizing findings…", color = colors.textTertiary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun XRayFooter(
    usage: TokenUsage?,
    telemetry: MessageTelemetry?,
    isResearch: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    var expanded by remember { mutableStateOf(false) }

    val parts = mutableListOf<String>()
    if (isResearch) {
        parts.add("Deep Research")
    } else {
        telemetry?.engine?.let { parts.add(it) }
        telemetry?.modelId?.let { parts.add(it) }
    }
    telemetry?.complexityTier?.let { parts.add(it) }
    telemetry?.totalMs?.let { parts.add(OpenJarvisUtils.formatDurationMs(it)) }
    if (usage != null && (usage.promptTokens > 0 || usage.completionTokens > 0)) {
        parts.add("${usage.promptTokens} in")
        parts.add("${usage.completionTokens} out")
    }
    if (parts.isEmpty() && (usage?.totalTokens ?: 0) == 0) return

    val summary = if (parts.isNotEmpty()) parts.joinToString(" · ") else "${usage!!.totalTokens} tokens"

    val rows = mutableListOf<Pair<String, String>>()
    if (isResearch) {
        rows.add("Mode" to "Deep Research")
    } else if (telemetry?.engine != null) {
        val m = telemetry.modelId?.let { " ($it)" }.orEmpty()
        rows.add("Engine" to "${telemetry.engine}$m")
    }
    if (usage != null) {
        var tokenStr = "${usage.completionTokens} generated · ${usage.promptTokens} prompt"
        if (telemetry?.tokensPerSec != null && telemetry.totalMs != null && usage.completionTokens > 50) {
            val est = ceil((telemetry.totalMs / 1000.0) * telemetry.tokensPerSec).toInt()
            if (usage.completionTokens > est * 1.5) {
                tokenStr += " · ~${usage.completionTokens - est} thinking"
            }
        }
        rows.add("Tokens" to tokenStr)
    }
    telemetry?.complexityTier?.let { tier ->
        val score = telemetry.complexityScore?.let { String.format(" (%.2f)", it) }.orEmpty()
        rows.add("Complexity" to "$tier$score")
    }
    telemetry?.suggestedMaxTokens?.let { rows.add("Token budget" to it.toString()) }
    telemetry?.tokensPerSec?.let { rows.add("Speed" to "${it.roundToInt()} tok/s") }
    if (telemetry?.ttftMs != null || telemetry?.totalMs != null) {
        val lat = listOfNotNull(
            telemetry.ttftMs?.let { "TTFT ${OpenJarvisUtils.formatDurationMs(it)}" },
            telemetry.totalMs?.let { "Total ${OpenJarvisUtils.formatDurationMs(it)}" },
        ).joinToString(" · ")
        rows.add("Latency" to lat)
    }

    Column(modifier = modifier.fillMaxWidth().padding(top = 6.dp)) {
        HorizontalDivider(color = colors.borderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = rows.isNotEmpty()) { expanded = !expanded }
                .padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
            Text(
                text = summary,
                color = colors.textTertiary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (rows.isNotEmpty()) {
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.bgSecondary)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                rows.forEach { (label, value) ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = label,
                            color = colors.textTertiary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(104.dp),
                        )
                        Text(
                            text = value,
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

@Composable
fun MessageBubble(
    message: ChatMessage,
    isLive: Boolean,
    voiceOutputEnabled: Boolean,
    isSpeaking: Boolean,
    isPlayingAudio: Boolean,
    onSpeakClick: () -> Unit,
    onToggleAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    val cleanContent = remember(message.content) { OpenJarvisUtils.stripThinkTags(message.content) }

    if (message.role == "user") {
        Row(
            modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 5.dp))
                    .background(colors.userBubble)
                    .padding(horizontal = 15.dp, vertical = 10.dp),
            ) {
                Text(
                    text = message.content,
                    color = colors.userBubbleText,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        return
    }

    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        if (message.isResearch || message.researchTraces.isNotEmpty()) {
            ResearchTimeline(
                traces = message.researchTraces,
                isLive = isLive,
                hasContent = cleanContent.isNotEmpty(),
            )
        }

        if (message.toolCalls.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                message.toolCalls.forEach { tc -> ToolCallCard(tc) }
            }
        }

        if (message.audio != null) {
            Row(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accentSubtle)
                    .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleAudio)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (isPlayingAudio) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                    contentDescription = "Play audio",
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (isPlayingAudio) "Playing briefing…" else "Play audio briefing",
                    color = colors.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        if (cleanContent.isNotEmpty()) {
            OpenJarvisMarkdown(
                text = cleanContent,
                sources = message.researchSources,
            )
        }

        if (!isLive && cleanContent.isNotEmpty()) {
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            copyToClipboard(context, "message", cleanContent)
                            copied = true
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        contentDescription = "Copy",
                        tint = if (copied) colors.success else colors.textTertiary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (copied) "Copied" else "Copy",
                        color = if (copied) colors.success else colors.textTertiary,
                        fontSize = 11.sp,
                    )
                }

                if (voiceOutputEnabled) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onSpeakClick)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.VolumeUp,
                            contentDescription = "Read aloud",
                            tint = if (isSpeaking) colors.accent else colors.textTertiary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (isSpeaking) "Stop" else "Read aloud",
                            color = if (isSpeaking) colors.accent else colors.textTertiary,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }

        XRayFooter(
            usage = message.usage,
            telemetry = message.telemetry,
            isResearch = message.isResearch,
        )
    }
}

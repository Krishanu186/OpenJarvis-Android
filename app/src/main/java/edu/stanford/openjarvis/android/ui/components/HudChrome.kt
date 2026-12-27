package edu.stanford.openjarvis.android.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme

/**
 * Ambient HUD background matching `.hud-backdrop` from OpenJarvis CSS.
 */
@Composable
fun HudBackdrop(modifier: Modifier = Modifier) {
    val colors = OpenJarvisTheme.colors
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // Top-left cyan radial glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.accent.copy(alpha = if (colors.isDark) 0.10f else 0.06f), Color.Transparent),
                center = Offset(w * 0.2f, 0f),
                radius = maxOf(w, h) * 0.55f,
            ),
            radius = maxOf(w, h) * 0.55f,
            center = Offset(w * 0.2f, 0f),
        )
        // Bottom-right purple radial glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.purple.copy(alpha = if (colors.isDark) 0.08f else 0.04f), Color.Transparent),
                center = Offset(w * 0.85f, h * 1.05f),
                radius = maxOf(w, h) * 0.5f,
            ),
            radius = maxOf(w, h) * 0.5f,
            center = Offset(w * 0.85f, h * 1.05f),
        )
        // Faint technical grid
        val step = 48.dp.toPx()
        val lineColor = colors.borderSubtle.copy(alpha = if (colors.isDark) 0.55f else 0.7f)
        var x = 0f
        while (x < w) {
            drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y < h) {
            drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            y += step
        }
    }
}

/**
 * 3dp top bar mirroring `SystemPulse.tsx`.
 * Priority: agent-active (purple travel) > inferencing (cyan glow) > idle (subtle cyan).
 */
@Composable
fun SystemPulseBar(
    apiReachable: Boolean?,
    isStreaming: Boolean,
    hasRunningAgent: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    if (apiReachable == false) {
        Box(modifier = modifier.fillMaxWidth().height(3.dp).background(colors.error.copy(alpha = 0.6f)))
        return
    }
    val transition = rememberInfiniteTransition(label = "pulse")
    val glowAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "glow",
    )
    val travel by transition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "travel",
    )

    val brush = when {
        hasRunningAgent -> Brush.horizontalGradient(
            colorStops = arrayOf(
                (travel - 0.3f).coerceIn(0f, 1f) to Color.Transparent,
                travel.coerceIn(0f, 1f) to colors.purple,
                (travel + 0.3f).coerceIn(0f, 1f) to Color.Transparent,
            )
        )
        isStreaming -> Brush.horizontalGradient(
            colors = listOf(Color.Transparent, colors.accent.copy(alpha = glowAlpha), colors.accent.copy(alpha = glowAlpha), Color.Transparent)
        )
        else -> Brush.horizontalGradient(
            colors = listOf(Color.Transparent, colors.accent.copy(alpha = 0.25f), colors.accent.copy(alpha = 0.25f), Color.Transparent)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(brush),
    )
}

@Composable
fun OfflineBanner(
    apiUrl: String,
    onChangeUrl: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.errorSubtle)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(colors.error),
        )
        Text(
            text = "Cannot reach OpenJarvis backend",
            color = colors.text,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "Change URL",
            color = colors.accent,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Medium,
                textDecoration = TextDecoration.Underline,
            ),
            modifier = Modifier.clickable(onClick = onChangeUrl),
        )
    }
}

@Composable
fun HudPanel(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = OpenJarvisTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier
            .border(
                BorderStroke(1.dp, if (accentBorder) colors.accent.copy(alpha = 0.55f) else colors.border),
                shape,
            ),
        shape = shape,
        color = colors.surface,
        tonalElevation = 0.dp,
    ) {
        Box(content = content)
    }
}

@Composable
fun MiniStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    unit: String? = null,
    valueColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.bgSecondary)
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(12.dp))
            Text(
                text = label,
                color = colors.textTertiary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                color = valueColor ?: colors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!unit.isNullOrBlank()) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = unit,
                    color = colors.textTertiary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

fun statusTint(status: String, colors: edu.stanford.openjarvis.android.ui.theme.OpenJarvisColors): Color =
    when (status.lowercase()) {
        "running", "active", "syncing" -> colors.accent
        "completed", "success", "connected", "idle" -> colors.success
        "paused", "warning", "needs_attention", "stopping" -> colors.warning
        "error", "failed", "budget_exceeded", "stalled" -> colors.error
        else -> colors.textTertiary
    }

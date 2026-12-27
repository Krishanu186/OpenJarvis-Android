package edu.stanford.openjarvis.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.stanford.openjarvis.android.ui.components.copyToClipboard
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.util.OpenJarvisUtils
import edu.stanford.openjarvis.android.viewmodel.MainUiState
import edu.stanford.openjarvis.android.viewmodel.OpenJarvisViewModel

@Composable
fun LogsScreen(
    state: MainUiState,
    viewModel: OpenJarvisViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    val listState = rememberLazyListState()

    LaunchedEffect(state.logEntries.size) {
        if (state.logEntries.isNotEmpty()) {
            listState.animateScrollToItem(state.logEntries.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Logs", style = MaterialTheme.typography.headlineMedium, color = colors.text)
                Text("${state.logEntries.size} entries", color = colors.textTertiary, fontSize = 12.sp)
            }
            Text(
                "Recent activity — chat events, model switches, tool calls, and system messages from this session.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                OutlinedButton(
                    onClick = {
                        val dump = state.logEntries.joinToString("\n") {
                            "${OpenJarvisUtils.formatTimeOfDay(it.timestamp)} [${it.level}] [${it.category}] ${it.message}"
                        }
                        copyToClipboard(context, "openjarvis-logs", dump)
                        viewModel.emitToast("Copied ${state.logEntries.size} log entries")
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.ContentCopy, null, Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy All", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { viewModel.clearLogs() },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, null, Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear", fontSize = 12.sp)
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .padding(12.dp),
        ) {
            if (state.logEntries.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No log entries yet. Logs appear as you chat, switch models, and interact with the app.",
                        color = colors.textTertiary,
                        fontSize = 12.5.sp,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(state.logEntries) { entry ->
                        val levelColor = when (entry.level) {
                            "error" -> colors.error
                            "warn" -> colors.warning
                            else -> colors.text
                        }
                        Text(
                            text = "${OpenJarvisUtils.formatTimeOfDay(entry.timestamp)} [${entry.category}] ${entry.message}",
                            color = levelColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }
            }
        }
    }
}

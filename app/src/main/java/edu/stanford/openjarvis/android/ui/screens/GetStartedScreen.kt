package edu.stanford.openjarvis.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.stanford.openjarvis.android.R
import edu.stanford.openjarvis.android.ui.components.HudPanel
import edu.stanford.openjarvis.android.ui.components.copyToClipboard
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.viewmodel.MainUiState
import edu.stanford.openjarvis.android.viewmodel.OpenJarvisViewModel

@Composable
fun GetStartedScreen(
    state: MainUiState,
    viewModel: OpenJarvisViewModel,
    onStartChatting: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        Image(
            painter = painterResource(R.drawable.ic_openjarvis_logo),
            contentDescription = "OpenJarvis Logo",
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(18.dp)),
        )
        Text("OpenJarvis", style = MaterialTheme.typography.headlineLarge, color = colors.text)
        Text(
            "Private AI that runs on your hardware. Chat, tools, agents, and energy profiling — connected directly from Android.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Text(
            "v1.0.1 · Apache 2.0",
            color = colors.textTertiary,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.bgTertiary)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )

        // Live server status card
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (state.apiReachable) {
                    true -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.CheckCircle, null, tint = colors.success, modifier = Modifier.size(18.dp))
                            Text("Server is running", color = colors.success, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                        Text(
                            state.settings.apiUrl,
                            color = colors.textTertiary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        Button(
                            onClick = onStartChatting,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        ) {
                            Icon(Icons.Outlined.Forum, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Start Chatting")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(16.dp))
                        }
                    }
                    false -> {
                        Text(
                            "Server is not responding at ${state.settings.apiUrl}",
                            color = colors.error,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { viewModel.refreshAll() }) { Text("Retry") }
                            Button(
                                onClick = onOpenSettings,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            ) { Text("Configure URL") }
                        }
                    }
                    null -> {
                        Text("Checking server…", color = colors.textTertiary, fontSize = 13.sp)
                    }
                }
            }
        }

        // Expandable setup guides
        ExpandableGuideSection(
            icon = Icons.Outlined.Terminal,
            title = "Connect Android to Your Host",
            defaultOpen = true,
        ) {
            Text(
                "Run the OpenJarvis server bound to your LAN / Tailscale IP, then enter that URL in Settings → Connection:",
                color = colors.textSecondary,
                fontSize = 12.5.sp,
            )
            CopyCodeBox("jarvis serve --host 0.0.0.0 --port 8000")
            Text(
                "Tip: On Android Emulator, use http://10.0.2.2:8000 to reach localhost on your computer.",
                color = colors.textTertiary,
                fontSize = 11.5.sp,
            )
        }

        ExpandableGuideSection(
            icon = Icons.Outlined.Terminal,
            title = "Command Line (macOS / Linux)",
        ) {
            Text("Install OpenJarvis and start chatting:", color = colors.textSecondary, fontSize = 12.5.sp)
            CopyCodeBox("git clone https://github.com/open-jarvis/OpenJarvis.git\ncd OpenJarvis\nuv sync")
            CopyCodeBox("jarvis init\njarvis doctor\njarvis serve --host 0.0.0.0 --port 8000")
        }

        ExpandableGuideSection(
            icon = Icons.Outlined.Public,
            title = "Docker (Cloud / VPS Deploy)",
        ) {
            Text("Deploy both the API server and Ollama with Docker Compose:", color = colors.textSecondary, fontSize = 12.5.sp)
            CopyCodeBox("git clone https://github.com/open-jarvis/OpenJarvis.git\ncd OpenJarvis\ndocker compose -f deploy/docker/docker-compose.yml up -d")
        }

        // System requirements
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Memory, null, tint = colors.textTertiary, modifier = Modifier.size(14.dp))
                    Text("SYSTEM REQUIREMENTS", color = colors.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
                }
                Text("• Android 8.0 (API 26) or newer", color = colors.textSecondary, fontSize = 12.5.sp)
                Text("• Host running OpenJarvis (Python 3.11+ & Ollama, vLLM, or cloud keys)", color = colors.textSecondary, fontSize = 12.5.sp)
                Text("• 8 GB+ RAM recommended on the inference host", color = colors.textSecondary, fontSize = 12.5.sp)
            }
        }
    }
}

@Composable
private fun ExpandableGuideSection(
    icon: ImageVector,
    title: String,
    defaultOpen: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = OpenJarvisTheme.colors
    var open by remember { mutableStateOf(defaultOpen) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .background(colors.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .background(if (open) colors.bgSecondary else colors.surface)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.accentSubtle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = colors.accent, modifier = Modifier.size(16.dp))
            }
            Text(title, color = colors.text, fontWeight = FontWeight.Medium, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
            Icon(
                if (open) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = colors.textTertiary,
            )
        }
        AnimatedVisibility(open) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { content() }
        }
    }
}

@Composable
private fun CopyCodeBox(code: String) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.bgTertiary)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = code,
            color = colors.text,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.5.sp,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.Outlined.ContentCopy,
            contentDescription = "Copy",
            tint = colors.textTertiary,
            modifier = Modifier
                .size(16.dp)
                .clickable { copyToClipboard(context, "command", code) },
        )
    }
}

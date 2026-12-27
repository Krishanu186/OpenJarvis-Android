package edu.stanford.openjarvis.android.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.stanford.openjarvis.android.data.model.ConnectRequest
import edu.stanford.openjarvis.android.data.model.ConnectorMeta
import edu.stanford.openjarvis.android.data.model.OpenJarvisCatalog
import edu.stanford.openjarvis.android.ui.components.HudPanel
import edu.stanford.openjarvis.android.ui.components.StatusPill
import edu.stanford.openjarvis.android.ui.components.openExternalUrl
import edu.stanford.openjarvis.android.ui.components.statusTint
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.viewmodel.MainUiState
import edu.stanford.openjarvis.android.viewmodel.OpenJarvisViewModel

@Composable
fun DataSourcesScreen(
    state: MainUiState,
    viewModel: OpenJarvisViewModel,
    initialTab: Int = 0,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    LaunchedEffect(activeTab) {
        when (activeTab) {
            0 -> viewModel.refreshConnectors()
            1 -> viewModel.refreshManagedAgents()
            2 -> viewModel.refreshMemory()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
            Text("Data Sources, Channels & Memory", style = MaterialTheme.typography.headlineMedium, color = colors.text)
            Text(
                "Connect personal data so OpenJarvis can search across everything, and configure messaging channels or memory.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        TabRow(
            selectedTabIndex = activeTab,
            containerColor = colors.bg,
            contentColor = colors.text,
            indicator = { positions ->
                SecondaryIndicator(modifier = Modifier.tabIndicatorOffset(positions[activeTab]), color = colors.accent)
            },
        ) {
            listOf("Data Sources", "Channels", "Memory").forEachIndexed { idx, label ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = {
                        Text(
                            label,
                            fontSize = 12.5.sp,
                            fontWeight = if (activeTab == idx) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (activeTab == idx) colors.text else colors.textSecondary,
                        )
                    },
                )
            }
        }

        when (activeTab) {
            0 -> SourcesTabContent(state = state, viewModel = viewModel)
            1 -> MessagingChannelsTabContent(state = state, viewModel = viewModel)
            2 -> MemoryTabContent(state = state, viewModel = viewModel)
        }
    }
}

@Composable
private fun SourcesTabContent(state: MainUiState, viewModel: OpenJarvisViewModel) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    var expandedId by remember { mutableStateOf<String?>(null) }
    val infoById = remember(state.connectors) { state.connectors.associateBy { it.connectorId } }

    Column(
        modifier = Modifier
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
            Text(
                "${state.connectors.count { it.connected }} connected",
                color = colors.textSecondary,
                fontSize = 12.5.sp,
            )
            IconButton(onClick = { viewModel.refreshConnectors() }) {
                Icon(Icons.Outlined.Refresh, "Refresh", tint = colors.textSecondary)
            }
        }

        if (!state.connectorsError.isNullOrBlank()) {
            Text(
                state.connectorsError,
                color = colors.error,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.errorSubtle)
                    .padding(10.dp),
            )
        }

        OpenJarvisCatalog.SOURCE_CATALOG.forEach { meta ->
            val info = infoById[meta.connectorId]
            val sync = state.syncStatuses[meta.connectorId]
            val isExpanded = expandedId == meta.connectorId
            val isConnected = info?.connected == true

            HudPanel(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = isConnected,
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedId = if (isExpanded) null else meta.connectorId },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val icon = when (meta.connectorId) {
                            "upload" -> Icons.Outlined.CloudUpload
                            "gmail_imap", "imap", "outlook" -> Icons.Outlined.Mail
                            "obsidian", "gdrive", "dropbox" -> Icons.Outlined.FolderOpen
                            "slack", "whatsapp" -> Icons.Outlined.Forum
                            else -> Icons.Outlined.Description
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isConnected) colors.accentSubtle else colors.bgSecondary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, null, tint = if (isConnected) colors.accent else colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(meta.displayName, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(meta.description, color = colors.textSecondary, fontSize = 11.5.sp)
                        }
                        when {
                            isConnected -> StatusPill("Connected", colors.success)
                            meta.macOsOnly -> StatusPill("macOS", colors.textTertiary)
                            else -> StatusPill("Setup", colors.accent)
                        }
                    }

                    if (isConnected && (info != null && info.chunks > 0 || sync != null)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val itemsLabel = when {
                                sync != null && sync.state == "syncing" ->
                                    "Syncing ${sync.itemsSynced}${if (sync.itemsTotal > 0) " / ${sync.itemsTotal}" else ""} ${meta.unitLabel}…"
                                sync != null && sync.itemsSynced > 0 ->
                                    "${sync.itemsSynced} ${meta.unitLabel} indexed"
                                info != null && info.chunks > 0 ->
                                    "${info.chunks} chunks indexed"
                                else -> "Ready to sync"
                            }
                            Text(itemsLabel, color = colors.textTertiary, fontSize = 11.5.sp)
                            if (sync != null) {
                                StatusPill(sync.state, statusTint(sync.state, colors))
                            }
                        }
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = colors.borderSubtle)

                            if (meta.connectorId == "upload") {
                                UploadPasteForm(viewModel = viewModel)
                            } else {
                                // Setup steps
                                meta.steps.forEachIndexed { idx, step ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${idx + 1}. ${step.label}", color = colors.textSecondary, fontSize = 12.sp)
                                        if (!step.url.isNullOrBlank()) {
                                            Row(
                                                modifier = Modifier
                                                    .clickable { openExternalUrl(context, step.url) }
                                                    .padding(vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(Icons.Outlined.OpenInNew, null, tint = colors.accent, modifier = Modifier.size(12.dp))
                                                Text(
                                                    step.urlLabel ?: step.url,
                                                    color = colors.accent,
                                                    fontSize = 11.5.sp,
                                                    textDecoration = TextDecoration.Underline,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (isConnected) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.triggerSync(meta.connectorId) },
                                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Outlined.Sync, null, Modifier.size(15.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Sync Now", fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.disconnectSource(meta.connectorId) },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Outlined.LinkOff, null, tint = colors.error, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Disconnect", color = colors.error, fontSize = 12.sp)
                                        }
                                    }
                                } else if (!meta.macOsOnly) {
                                    ConnectorConnectForm(meta = meta, viewModel = viewModel)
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
private fun UploadPasteForm(viewModel: OpenJarvisViewModel) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            viewModel.ingestDocumentUri(context, uri) { busy = false }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            label = { Text("Paste text to index") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    busy = true
                    viewModel.ingestPastedText(title, content) {
                        busy = false
                        if (it.isSuccess) {
                            title = ""
                            content = ""
                        }
                    }
                },
                enabled = content.isNotBlank() && !busy,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                modifier = Modifier.weight(1f),
            ) {
                Text(if (busy) "Indexing…" else "Add Text", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { filePicker.launch(arrayOf("*/*")) },
                enabled = !busy,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.CloudUpload, null, Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Upload File", fontSize = 12.sp)
            }
        }
        Text(
            "Supports .txt, .md, .csv, .pdf, and .docx.",
            color = colors.textTertiary,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun ConnectorConnectForm(meta: ConnectorMeta, viewModel: OpenJarvisViewModel) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    val values = remember(meta.connectorId) {
        mutableStateMapOf<String, String>().apply {
            meta.inputFields.forEach { f -> put(f.name, f.defaultValue) }
        }
    }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        meta.inputFields.forEach { field ->
            if (field.type == "select") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    field.options.forEach { opt ->
                        val active = values[field.name] == opt.value
                        Text(
                            text = opt.label,
                            color = if (active) colors.onAccent else colors.textSecondary,
                            fontSize = 11.5.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.accent else colors.bgSecondary)
                                .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(8.dp))
                                .clickable { values[field.name] = opt.value }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = values[field.name].orEmpty(),
                    onValueChange = { values[field.name] = it; error = null },
                    label = { Text(field.placeholder, fontSize = 12.sp) },
                    singleLine = true,
                    visualTransformation = if (field.type == "password") PasswordVisualTransformation() else VisualTransformation.None,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (!error.isNullOrBlank()) {
            Text(error!!, color = colors.error, fontSize = 12.sp)
        }
        Button(
            onClick = {
                busy = true
                error = null
                val req = ConnectRequest(
                    path = values["path"]?.takeIf { it.isNotBlank() },
                    token = values["token"]?.takeIf { it.isNotBlank() },
                    email = values["email"]?.takeIf { it.isNotBlank() },
                    password = values["password"]?.takeIf { it.isNotBlank() },
                    host = values["host"]?.takeIf { it.isNotBlank() },
                    port = values["port"]?.toIntOrNull(),
                    security = values["security"]?.takeIf { it.isNotBlank() },
                )
                viewModel.connectSource(meta.connectorId, req) { result ->
                    busy = false
                    result.onSuccess { resp ->
                        if (resp.status == "oauth_required") {
                            openExternalUrl(context, viewModel.connectorOAuthUrl(meta.connectorId, resp.oauthStart))
                            viewModel.emitToast("Finish sign-in in your browser, then return here")
                        } else {
                            viewModel.emitToast("Connected ${meta.displayName}")
                        }
                    }.onFailure { err ->
                        error = err.message ?: "Connection failed"
                    }
                }
            },
            enabled = !busy,
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onAccent)
            else {
                Icon(Icons.Outlined.Link, null, Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Connect ${meta.displayName}")
            }
        }
    }
}

@Composable
private fun MessagingChannelsTabContent(state: MainUiState, viewModel: OpenJarvisViewModel) {
    val colors = OpenJarvisTheme.colors
    var keyId by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var verifying by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("SendBlue (iMessage / SMS)", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    "Connect your SendBlue credentials to verify numbers and bind messaging channels to your agents.",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                )
                OutlinedTextField(
                    value = keyId,
                    onValueChange = { keyId = it },
                    label = { Text("API Key ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = { Text("API Secret Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        verifying = true
                        viewModel.verifySendBlue(keyId.trim(), secret.trim()) { res ->
                            verifying = false
                            status = res.fold(
                                onSuccess = { nums -> "Verified! Numbers: ${nums.joinToString()}" },
                                onFailure = { err -> "Error: ${err.message}" },
                            )
                        }
                    },
                    enabled = keyId.isNotBlank() && secret.isNotBlank() && !verifying,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (verifying) "Verifying…" else "Verify Credentials")
                }
                if (!status.isNullOrBlank()) {
                    Text(status!!, color = if (status!!.startsWith("Error")) colors.error else colors.success, fontSize = 12.sp)
                }
            }
        }

        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Agent Channel Bindings", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                if (state.managedAgents.isEmpty()) {
                    Text("No managed agents available yet. Open the Agents screen to create an agent and bind channels.", color = colors.textSecondary, fontSize = 12.sp)
                } else {
                    state.managedAgents.forEach { ag ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(ag.name, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(ag.agentType, color = colors.textTertiary, fontSize = 11.sp)
                            }
                            StatusPill(ag.status, statusTint(ag.status, colors))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryTabContent(state: MainUiState, viewModel: OpenJarvisViewModel) {
    val colors = OpenJarvisTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var folderPath by remember { mutableStateOf("") }
    var storeText by remember { mutableStateOf("") }
    var indexResult by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Memory Backend Status
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Psychology, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Text("Memory Backend", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                    IconButton(onClick = { viewModel.refreshMemory() }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.Refresh, "Refresh", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                    }
                }
                if (!state.memoryError.isNullOrBlank()) {
                    Text(state.memoryError, color = colors.error, fontSize = 12.sp)
                } else {
                    Text(
                        "Backend: ${state.memoryStats?.backend ?: state.memoryConfig?.backend ?: "unknown"} · ${state.memoryStats?.entries ?: 0} entries",
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                    state.memoryConfig?.detail?.takeIf { it.isNotBlank() }?.let {
                        Text(it, color = colors.warning, fontSize = 12.sp)
                    }
                }
            }
        }

        // Search Memory
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Search Memory", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Query semantic memory…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { viewModel.searchMemory(searchQuery) },
                        enabled = searchQuery.isNotBlank() && !state.memorySearching,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    ) {
                        Icon(Icons.Outlined.Search, null, Modifier.size(16.dp))
                    }
                }
                state.memoryResults.forEach { res ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.bgSecondary)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(String.format("score: %.3f", res.score), color = colors.accent, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                        Text(res.content, color = colors.text, fontSize = 12.5.sp)
                    }
                }
            }
        }

        // Index Folder
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Index Folder (on server host)", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                OutlinedTextField(
                    value = folderPath,
                    onValueChange = { folderPath = it },
                    placeholder = { Text("/path/to/documents") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { viewModel.indexMemoryPath(folderPath.trim()) { indexResult = it } },
                    enabled = folderPath.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Index Path") }
                if (!indexResult.isNullOrBlank()) {
                    Text(indexResult!!, color = colors.textSecondary, fontSize = 12.sp)
                }
            }
        }

        // Store Text
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Store Text", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                OutlinedTextField(
                    value = storeText,
                    onValueChange = { storeText = it },
                    placeholder = { Text("Enter a note or fact to remember…") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        viewModel.storeMemory(storeText.trim()) { ok ->
                            if (ok) storeText = ""
                        }
                    },
                    enabled = storeText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Storage, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Store in Memory")
                }
            }
        }
    }
}

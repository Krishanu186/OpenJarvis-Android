package edu.stanford.openjarvis.android.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OfflineBolt
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.stanford.openjarvis.android.R
import edu.stanford.openjarvis.android.data.model.ChatMode
import edu.stanford.openjarvis.android.data.model.ThemeMode
import edu.stanford.openjarvis.android.ui.components.ApprovalsDialog
import edu.stanford.openjarvis.android.ui.components.HudBackdrop
import edu.stanford.openjarvis.android.ui.components.ModelPickerDialog
import edu.stanford.openjarvis.android.ui.components.OfflineBanner
import edu.stanford.openjarvis.android.ui.components.OptInDialog
import edu.stanford.openjarvis.android.ui.components.SystemPanelContent
import edu.stanford.openjarvis.android.ui.components.SystemPulseBar
import edu.stanford.openjarvis.android.ui.screens.AgentsScreen
import edu.stanford.openjarvis.android.ui.screens.ChatScreen
import edu.stanford.openjarvis.android.ui.screens.DashboardScreen
import edu.stanford.openjarvis.android.ui.screens.DataSourcesScreen
import edu.stanford.openjarvis.android.ui.screens.GetStartedScreen
import edu.stanford.openjarvis.android.ui.screens.GoogleGmailScreen
import edu.stanford.openjarvis.android.ui.screens.LocalAiScreen
import edu.stanford.openjarvis.android.ui.screens.LogsScreen
import edu.stanford.openjarvis.android.ui.screens.SettingsScreen
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.viewmodel.OpenJarvisViewModel
import kotlinx.coroutines.launch

enum class AppRoute(val label: String, val icon: ImageVector) {
    CHAT("Chat", Icons.Outlined.ChatBubbleOutline),
    LOCAL_AI("Local AI", Icons.Outlined.OfflineBolt),
    GMAIL("Google & Gmail", Icons.Outlined.Mail),
    DASHBOARD("Dashboard", Icons.Outlined.BarChart),
    DATA_SOURCES("Data Sources", Icons.Outlined.Storage),
    AGENTS("Agents", Icons.Outlined.SmartToy),
    LOGS("Logs", Icons.Outlined.Description),
    SETTINGS("Settings", Icons.Outlined.Settings),
    GET_STARTED("Get Started", Icons.Outlined.RocketLaunch),
}

@Composable
fun OpenJarvisShell(viewModel: OpenJarvisViewModel) {
    val state by viewModel.uiState.collectAsState()
    val colors = OpenJarvisTheme.colors
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentRoute by remember { mutableStateOf(AppRoute.CHAT) }
    var dataSourcesInitialTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isWideScreen = screenWidthDp >= 840

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val filteredConversations = remember(state.conversations, searchQuery) {
        if (searchQuery.isBlank()) state.conversations
        else state.conversations.filter { it.title.contains(searchQuery, ignoreCase = true) }
    }

    val themeIcon = when (state.settings.theme) {
        ThemeMode.LIGHT -> Icons.Outlined.LightMode
        ThemeMode.DARK -> Icons.Outlined.DarkMode
        ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colors.bgSecondary,
                drawerContentColor = colors.text,
                modifier = Modifier.width(292.dp).fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .navigationBarsPadding(),
                ) {
                    // Drawer Header
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_openjarvis_logo),
                            contentDescription = "OpenJarvis",
                            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)),
                        )
                        Text("OpenJarvis", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.cycleTheme() }, modifier = Modifier.size(34.dp)) {
                            Icon(themeIcon, "Cycle theme", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                viewModel.createNewConversation()
                                currentRoute = AppRoute.CHAT
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.Outlined.Add, "New chat", tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Model picker badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .clickable {
                                scope.launch { drawerState.close() }
                                if (state.localAi.chatMode == ChatMode.SERVER) {
                                    viewModel.setModelPickerOpen(true)
                                } else {
                                    currentRoute = AppRoute.LOCAL_AI
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (state.modelsLoading && state.localAi.chatMode == ChatMode.SERVER) {
                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.accent)
                        } else {
                            Icon(
                                if (state.localAi.chatMode == ChatMode.LOCAL_DEVICE) Icons.Outlined.OfflineBolt else Icons.Outlined.Memory,
                                null,
                                tint = if (state.deepResearch || state.localAi.chatMode != ChatMode.SERVER) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = when {
                                state.localAi.chatMode == ChatMode.LOCAL_DEVICE -> "${state.localAi.selectedSpec.displayName} (Offline)"
                                state.localAi.chatMode == ChatMode.LOCAL_TERMUX -> "Termux llama-server"
                                state.deepResearch -> "Deep Research"
                                state.selectedModel.isNotBlank() -> state.selectedModel
                                !state.serverInfo?.model.isNullOrBlank() -> state.serverInfo!!.model
                                else -> "Select model"
                            },
                            color = if (state.deepResearch || state.localAi.chatMode != ChatMode.SERVER) colors.accent else colors.text,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Search chats input
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Outlined.Search, null, tint = colors.textTertiary, modifier = Modifier.size(15.dp))
                        Box(Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text("Search chats…", color = colors.textTertiary, fontSize = 12.5.sp)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                textStyle = androidx.compose.ui.text.TextStyle(color = colors.text, fontSize = 12.5.sp),
                                cursorBrush = SolidColor(colors.accent),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Conversation history list
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                    ) {
                        items(filteredConversations, key = { it.id }) { conv ->
                            val active = currentRoute == AppRoute.CHAT && conv.id == state.activeConversationId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) colors.accentSubtle else Color.Transparent)
                                    .clickable {
                                        viewModel.selectConversation(conv.id)
                                        currentRoute = AppRoute.CHAT
                                        scope.launch { drawerState.close() }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = conv.title.ifBlank { "New chat" },
                                    color = if (active) colors.text else colors.textSecondary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { viewModel.deleteConversation(conv.id) },
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, "Delete chat", tint = colors.textTertiary, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    // Bottom 7 route nav items matching Sidebar.tsx
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        AppRoute.entries.forEach { route ->
                            val active = currentRoute == route
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) colors.accentSubtle else Color.Transparent)
                                    .clickable {
                                        currentRoute = route
                                        scope.launch { drawerState.close() }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height(16.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(colors.accent),
                                    )
                                }
                                Icon(
                                    route.icon,
                                    contentDescription = null,
                                    tint = if (active) colors.accent else colors.textSecondary,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    route.label,
                                    color = if (active) colors.text else colors.textSecondary,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = colors.bg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            modifier = Modifier.fillMaxSize(),
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                HudBackdrop()

                Column(modifier = Modifier.fillMaxSize()) {
                    // 3dp SystemPulse status bar
                    SystemPulseBar(
                        apiReachable = state.apiReachable,
                        isStreaming = state.streamState.isStreaming,
                        hasRunningAgent = state.hasRunningAgent,
                    )

                    // Top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.Menu, "Menu", tint = colors.textSecondary)
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (currentRoute == AppRoute.CHAT) {
                                        if (state.localAi.chatMode == ChatMode.SERVER) {
                                            viewModel.setModelPickerOpen(true)
                                        } else {
                                            currentRoute = AppRoute.LOCAL_AI
                                        }
                                    }
                                },
                        ) {
                            Text(
                                text = currentRoute.label,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                            )
                            if (currentRoute == AppRoute.CHAT) {
                                Text(
                                    text = when {
                                        state.localAi.chatMode == ChatMode.LOCAL_DEVICE -> "${state.localAi.selectedSpec.displayName} (Offline)"
                                        state.localAi.chatMode == ChatMode.LOCAL_TERMUX -> "Termux llama-server"
                                        state.deepResearch -> "Deep Research"
                                        state.selectedModel.isNotBlank() -> state.selectedModel
                                        else -> "Tap to choose model"
                                    },
                                    color = if (state.deepResearch || state.localAi.chatMode != ChatMode.SERVER) colors.accent else colors.textTertiary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // ApprovalBell trigger
                        Box {
                            IconButton(onClick = { viewModel.setApprovalsSheetOpen(true) }) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = "Approvals",
                                    tint = if (state.pendingApprovals.isNotEmpty()) colors.text else colors.textSecondary,
                                )
                            }
                            if (state.pendingApprovals.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(colors.error),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (state.pendingApprovals.size > 99) "99" else state.pendingApprovals.size.toString(),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        // System panel toggle on Chat screen (remote server mode only)
                        if (currentRoute == AppRoute.CHAT && state.localAi.chatMode == ChatMode.SERVER) {
                            IconButton(onClick = { viewModel.setSystemPanelSheetOpen(!state.systemPanelSheetOpen) }) {
                                Icon(
                                    Icons.Outlined.Tune,
                                    contentDescription = "System panel",
                                    tint = if (state.systemPanelSheetOpen) colors.accent else colors.textSecondary,
                                )
                            }
                        }
                    }

                    // Backend unreachable banner (not relevant in offline on-device mode)
                    if (state.apiReachable == false && state.localAi.chatMode == ChatMode.SERVER) {
                        OfflineBanner(
                            apiUrl = state.settings.apiUrl,
                            onChangeUrl = { currentRoute = AppRoute.SETTINGS },
                        )
                    }

                    // Screen host
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (currentRoute) {
                            AppRoute.CHAT -> ChatScreen(
                                state = state,
                                viewModel = viewModel,
                                onNavigateToDataSources = { tab ->
                                    dataSourcesInitialTab = tab
                                    currentRoute = AppRoute.DATA_SOURCES
                                },
                            )
                            AppRoute.LOCAL_AI -> LocalAiScreen(state = state, viewModel = viewModel)
                            AppRoute.GMAIL -> GoogleGmailScreen(state = state, viewModel = viewModel)
                            AppRoute.DASHBOARD -> DashboardScreen(state = state, viewModel = viewModel)
                            AppRoute.DATA_SOURCES -> DataSourcesScreen(
                                state = state,
                                viewModel = viewModel,
                                initialTab = dataSourcesInitialTab,
                            )
                            AppRoute.AGENTS -> AgentsScreen(state = state, viewModel = viewModel)
                            AppRoute.LOGS -> LogsScreen(state = state, viewModel = viewModel)
                            AppRoute.SETTINGS -> SettingsScreen(state = state, viewModel = viewModel)
                            AppRoute.GET_STARTED -> GetStartedScreen(
                                state = state,
                                viewModel = viewModel,
                                onStartChatting = { currentRoute = AppRoute.CHAT },
                                onOpenSettings = { currentRoute = AppRoute.SETTINGS },
                            )
                        }
                    }
                }
            }
        }
    }

    // Overlays
    if (state.modelPickerOpen) {
        ModelPickerDialog(
            models = state.models,
            selectedModel = state.selectedModel,
            pulling = state.modelPulling,
            deleting = state.modelDeleting,
            error = state.modelError,
            success = state.modelSuccess,
            onSelectModel = { viewModel.selectModel(it) },
            onPullModel = { viewModel.pullModel(it) },
            onDeleteModel = { viewModel.deleteModel(it) },
            onRefresh = { viewModel.refreshModels() },
            onDismiss = { viewModel.setModelPickerOpen(false) },
        )
    }

    if (state.approvalsSheetOpen) {
        ApprovalsDialog(
            approvals = state.pendingApprovals,
            processingIds = state.processingApprovalIds,
            onApprove = { viewModel.approveAction(it) },
            onDeny = { viewModel.denyAction(it) },
            onDismiss = { viewModel.setApprovalsSheetOpen(false) },
        )
    }

    if (state.optInModalOpen) {
        OptInDialog(
            settings = state.settings,
            onSave = { enabled, name, email, analytics, onDone ->
                viewModel.saveOptInChoice(enabled, name, email, analytics, onDone)
            },
            onDismiss = { viewModel.setOptInModalOpen(false) },
        )
    }

    if (state.systemPanelSheetOpen && !isWideScreen && currentRoute == AppRoute.CHAT) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setSystemPanelSheetOpen(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.bg,
        ) {
            SystemPanelContent(
                savings = state.savings,
                energy = state.energy,
                liveEnergy = state.liveEnergy,
                telemetryStats = state.telemetryStats,
                optInEnabled = state.settings.optInEnabled,
                onOpenOptIn = {
                    viewModel.setSystemPanelSheetOpen(false)
                    viewModel.setOptInModalOpen(true)
                },
                onClose = { viewModel.setSystemPanelSheetOpen(false) },
                modifier = Modifier.navigationBarsPadding(),
            )
        }
    }
}

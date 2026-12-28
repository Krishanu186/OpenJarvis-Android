package edu.stanford.openjarvis.android.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import edu.stanford.openjarvis.android.data.model.GmailMessageDetail
import edu.stanford.openjarvis.android.ui.components.HudPanel
import edu.stanford.openjarvis.android.ui.components.StatusPill
import edu.stanford.openjarvis.android.ui.components.openExternalUrl
import edu.stanford.openjarvis.android.ui.theme.OpenJarvisTheme
import edu.stanford.openjarvis.android.viewmodel.MainUiState
import edu.stanford.openjarvis.android.viewmodel.OpenJarvisViewModel

@Composable
fun GoogleGmailScreen(
    state: MainUiState,
    viewModel: OpenJarvisViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = OpenJarvisTheme.colors
    val context = LocalContext.current
    val bundle = state.googleAccount

    var clientIdDraft by remember(bundle.clientId) { mutableStateOf(bundle.clientId) }
    var clientSecretDraft by remember(bundle.optionalClientSecret) { mutableStateOf(bundle.optionalClientSecret) }
    var showSetupGuide by remember { mutableStateOf(bundle.clientId.isBlank()) }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Inbox, 1 = Sent
    var searchQuery by remember { mutableStateOf("") }
    var showCompose by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<GmailMessageDetail?>(null) }

    LaunchedEffect(bundle.isConnected, activeTab) {
        if (bundle.isConnected && state.selectedGmailMessage == null) {
            val label = if (activeTab == 0) "INBOX" else "SENT"
            viewModel.loadGmailMessages(labelId = label, query = searchQuery)
        }
    }

    // ── Not Connected View ────────────────────────────────────────────────
    if (!bundle.isConnected) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Google & Gmail", style = MaterialTheme.typography.headlineMedium, color = colors.text)
            Text(
                "Connect your existing Google account with official OAuth 2.0 to read, search, compose, reply to, and organize Gmail. Your Google password is never entered or stored in this app.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )

            HudPanel(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.AccountCircle, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                        Text("Continue with Google", style = MaterialTheme.typography.titleMedium, color = colors.text)
                    }

                    OutlinedTextField(
                        value = clientIdDraft,
                        onValueChange = { clientIdDraft = it },
                        label = { Text("Google OAuth 2.0 Client ID") },
                        placeholder = { Text("123456-abc.apps.googleusercontent.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = clientSecretDraft,
                        onValueChange = { clientSecretDraft = it },
                        label = { Text("Client Secret (only if required by Desktop client)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        "Requested permissions: openid, email, profile, gmail.modify (read, search, send, reply, star, read/unread, archive, trash). Tokens are encrypted with Android Keystore AES-256-GCM.",
                        color = colors.textTertiary,
                        fontSize = 11.5.sp,
                    )

                    if (!state.gmailError.isNullOrBlank()) {
                        Text(
                            state.gmailError,
                            color = colors.error,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.errorSubtle)
                                .padding(10.dp),
                        )
                    }

                    Button(
                        onClick = { viewModel.signInWithGoogle(clientIdDraft, clientSecretDraft) },
                        enabled = !state.googleSigningIn && clientIdDraft.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.googleSigningIn) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("Waiting for Google sign-in…")
                        } else {
                            Icon(Icons.Outlined.AccountCircle, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Continue with Google")
                        }
                    }

                    if (state.googleSigningIn) {
                        OutlinedButton(
                            onClick = { viewModel.cancelGoogleSignIn() },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Cancel Sign-in") }
                    }

                    Row(
                        modifier = Modifier.clickable { showSetupGuide = !showSetupGuide }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(if (showSetupGuide) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Text("How to get a free OAuth Client ID (2 min)", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }

                    AnimatedVisibility(showSetupGuide) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("1. Create a free project in Google Cloud Console and enable the Gmail API (no billing needed).", color = colors.textSecondary, fontSize = 12.sp)
                            Text("2. Go to Credentials → Create Credentials → OAuth client ID → Desktop app.", color = colors.textSecondary, fontSize = 12.sp)
                            Text("3. Add your Gmail address as a Test User under OAuth consent screen, then paste the Client ID above.", color = colors.textSecondary, fontSize = 12.sp)
                            Row(
                                modifier = Modifier.clickable { openExternalUrl(context, "https://console.cloud.google.com/apis/library/gmail.googleapis.com") },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Outlined.OpenInNew, null, tint = colors.accent, modifier = Modifier.size(13.dp))
                                Text("Open Gmail API in Cloud Console", color = colors.accent, fontSize = 12.sp, textDecoration = TextDecoration.Underline)
                            }
                        }
                    }
                }
            }

            // Google Subscription & Billing Clarity Card
            GoogleSubscriptionInfoCard()
        }
        return
    }

    // ── Read Individual Email View ────────────────────────────────────────
    val detail = state.selectedGmailMessage
    if (detail != null) {
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { viewModel.closeGmailMessage() }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = colors.textSecondary)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { viewModel.toggleGmailStar(detail.id, detail.isStarred) }) {
                    Icon(
                        if (detail.isStarred) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                        "Star",
                        tint = if (detail.isStarred) colors.amber else colors.textSecondary,
                    )
                }
                IconButton(onClick = { viewModel.toggleGmailRead(detail.id, detail.isUnread) }) {
                    Icon(
                        if (detail.isUnread) Icons.Outlined.MarkEmailRead else Icons.Outlined.MarkEmailUnread,
                        "Toggle read",
                        tint = colors.textSecondary,
                    )
                }
                IconButton(onClick = { viewModel.archiveGmailMessage(detail.id) }) {
                    Icon(Icons.Outlined.Archive, "Archive", tint = colors.textSecondary)
                }
                IconButton(onClick = { viewModel.trashGmailMessage(detail.id) }) {
                    Icon(Icons.Outlined.DeleteOutline, "Trash", tint = colors.error)
                }
            }
            HorizontalDivider(color = colors.border)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(detail.subject, style = MaterialTheme.typography.headlineMedium, color = colors.text)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.bgSecondary)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text("From: ${detail.from}", color = colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    Text("To: ${detail.to}", color = colors.textSecondary, fontSize = 12.sp)
                    if (detail.cc.isNotBlank()) Text("Cc: ${detail.cc}", color = colors.textSecondary, fontSize = 12.sp)
                    Text(detail.date, color = colors.textTertiary, fontSize = 11.sp)
                }
                if (detail.attachmentNames.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        detail.attachmentNames.forEach { att ->
                            StatusPill(att, colors.accent)
                        }
                    }
                }
                Text(detail.bodyText, color = colors.text, style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        replyTarget = detail
                        showCompose = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Reply, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reply")
                }
            }
        }
    } else {
        // ── Connected Inbox / Sent View ───────────────────────────────────
        Box(modifier = modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Account bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.bgSecondary)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Outlined.AccountCircle, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text(bundle.displayName.ifBlank { "Google Account" }, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(bundle.email, color = colors.textTertiary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        "Reconnect",
                        color = colors.accent,
                        fontSize = 11.5.sp,
                        modifier = Modifier.clickable { viewModel.signInWithGoogle(bundle.clientId, bundle.optionalClientSecret) }.padding(6.dp),
                    )
                    Text(
                        "Disconnect",
                        color = colors.error,
                        fontSize = 11.5.sp,
                        modifier = Modifier.clickable { viewModel.disconnectGoogle() }.padding(6.dp),
                    )
                }

                // Search bar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search Gmail (e.g. from:boss receipt)", fontSize = 12.5.sp) },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = colors.textTertiary, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        viewModel.loadGmailMessages(if (activeTab == 0) "INBOX" else "SENT", searchQuery)
                    }) {
                        Icon(Icons.Outlined.Refresh, "Refresh", tint = colors.accent)
                    }
                }

                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = colors.bg,
                    contentColor = colors.accent,
                    indicator = { pos -> SecondaryIndicator(Modifier.tabIndicatorOffset(pos[activeTab]), color = colors.accent) },
                ) {
                    Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Inbox") })
                    Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Sent") })
                }

                if (!state.gmailError.isNullOrBlank()) {
                    Text(
                        state.gmailError,
                        color = colors.error,
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth().background(colors.errorSubtle).padding(12.dp),
                    )
                }

                if (state.gmailLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                } else if (state.gmailMessages.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (searchQuery.isNotBlank()) "No messages matched \"$searchQuery\"." else "No messages found.",
                            color = colors.textTertiary,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 84.dp),
                    ) {
                        items(state.gmailMessages, key = { it.id }) { msg ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.openGmailMessage(msg.id) }
                                    .background(if (msg.isUnread) colors.accentSubtle.copy(alpha = 0.5f) else colors.bg)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (msg.isUnread) {
                                    Box(Modifier.padding(top = 6.dp).size(7.dp).clip(CircleShape).background(colors.accent))
                                } else {
                                    Spacer(Modifier.width(7.dp))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (activeTab == 0) msg.from else "To: ${msg.to}",
                                        color = colors.text,
                                        fontWeight = if (msg.isUnread) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = msg.subject,
                                        color = colors.text,
                                        fontWeight = if (msg.isUnread) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = msg.snippet,
                                        color = colors.textTertiary,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    if (msg.isStarred) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Star",
                                    tint = if (msg.isStarred) colors.amber else colors.textTertiary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { viewModel.toggleGmailStar(msg.id, msg.isStarred) },
                                )
                            }
                            HorizontalDivider(color = colors.borderSubtle)
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = {
                    replyTarget = null
                    showCompose = true
                },
                containerColor = colors.accent,
                contentColor = colors.onAccent,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = "Compose email")
            }
        }
    }

    if (showCompose) {
        ComposeEmailDialog(
            replyTo = replyTarget,
            sending = state.gmailSending,
            onSend = { to, subj, body ->
                viewModel.sendGmailMessage(
                    to = to,
                    subject = subj,
                    body = body,
                    replyTarget = replyTarget,
                ) { ok ->
                    if (ok) {
                        showCompose = false
                        replyTarget = null
                    }
                }
            },
            onDismiss = {
                showCompose = false
                replyTarget = null
            },
        )
    }
}

@Composable
private fun GoogleSubscriptionInfoCard() {
    val colors = OpenJarvisTheme.colors
    HudPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.Info, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                Text("Google Subscription & Billing Check", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            }
            Text("• Gmail API: FREE for personal Google accounts within standard quotas — no paid plan or billing required.", color = colors.textSecondary, fontSize = 12.sp)
            Text("• Google AI Pro / Ultra: Consumer subscriptions do NOT grant direct third-party OAuth access to the Gemini app quota. However, Google AI Pro ($10/mo), Ultra 5x ($40/mo), and Ultra 20x ($100/mo) include monthly Gemini Developer API credits claimable manually in Google AI Studio (usually requires a $5 prepay billing setup). Google AI Plus has no API credits.", color = colors.textSecondary, fontSize = 12.sp)
            Text("• No paid services are created or charged by this app.", color = colors.success, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ComposeEmailDialog(
    replyTo: GmailMessageDetail?,
    sending: Boolean,
    onSend: (to: String, subject: String, body: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = OpenJarvisTheme.colors
    var to by remember { mutableStateOf(replyTo?.from.orEmpty()) }
    var subject by remember {
        mutableStateOf(
            if (replyTo != null) {
                if (replyTo.subject.startsWith("Re:", ignoreCase = true)) replyTo.subject
                else "Re: ${replyTo.subject}"
            } else ""
        )
    }
    var body by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(if (replyTo != null) "Reply" else "Compose Email", style = MaterialTheme.typography.titleMedium, color = colors.text, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Close, "Close", tint = colors.textTertiary)
                }
            }
            OutlinedTextField(value = to, onValueChange = { to = it }, label = { Text("To") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, minLines = 5, maxLines = 10, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = { onSend(to.trim(), subject.trim(), body) },
                    enabled = to.isNotBlank() && body.isNotBlank() && !sending,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (sending) "Sending…" else "Send")
                }
            }
        }
    }
}

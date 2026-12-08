package com.burnos.app.ui.workspace

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnos.app.R
import com.burnos.app.data.showcase.ShowcaseSpec
import com.burnos.app.ui.openui.EditorialSurface
import com.burnos.app.ui.settings.SettingsBottomSheet
import com.burnos.app.ui.theme.LocalBurnOsPalette
import kotlinx.coroutines.launch

@Composable
fun WorkspaceScreen(
    vm: WorkspaceViewModel,
    onOpenExternalUrl: (String) -> Unit,
) {
    val state by vm.uiState.collectAsState()
    val p = LocalBurnOsPalette.current
    val context = LocalContext.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusNotice) {
        val msg = state.statusNotice
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusNotice()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            BurnOsDrawer(
                state = state,
                showcaseDemos = vm.showcaseDemos,
                onNewWorkspace = {
                    vm.newWorkspace()
                    scope.launch { drawerState.close() }
                },
                onLaunchShowcase = { spec ->
                    vm.launchShowcase(spec)
                    scope.launch { drawerState.close() }
                },
                onOpenSession = { entity ->
                    vm.openSession(entity)
                    scope.launch { drawerState.close() }
                },
                onDeleteSession = vm::deleteSession,
                onOpenSettings = {
                    vm.refreshStorageStats()
                    scope.launch { drawerState.close() }
                    showSettings = true
                },
            )
        },
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(p.background)
                .safeDrawingPadding(),
            containerColor = p.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                WorkspaceTopBar(
                    state = state,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onToggleRaw = vm::toggleRawView,
                    onToggleSave = vm::toggleSavedCurrent,
                    onOpenSettings = {
                        vm.refreshStorageStats()
                        showSettings = true
                    },
                )
            },
            bottomBar = {
                PromptBottomBar(
                    input = state.promptInput,
                    isStreaming = state.isStreaming,
                    hasActiveApp = state.openUiSource.isNotBlank() && !state.isOfflineDemo,
                    onInputChange = vm::updatePromptInput,
                    onSend = { vm.submitPrompt() },
                    onStop = vm::stopStreaming,
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (state.errorBanner != null) {
                    ErrorBannerCard(
                        message = state.errorBanner!!,
                        showSettingsCta = state.missingKeyBanner,
                        onRetry = vm::retryLastPrompt,
                        onOpenSettings = {
                            vm.refreshStorageStats()
                            showSettings = true
                        },
                        onTryDemo = { vm.launchShowcase(vm.showcaseDemos.first()) },
                    )
                }

                if (state.openUiSource.isBlank() && !state.isStreaming) {
                    EmptyWorkspaceView(
                        showcaseDemos = vm.showcaseDemos,
                        hasApiKey = state.settings.hasActiveKey,
                        onLaunchShowcase = vm::launchShowcase,
                        onRunLivePrompt = { prompt -> vm.submitPrompt(prompt) },
                        onOpenSettings = {
                            vm.refreshStorageStats()
                            showSettings = true
                        },
                    )
                } else {
                    if (state.isOfflineDemo) {
                        Surface(
                            color = p.accent.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, p.accent),
                        ) {
                            Text(
                                text = "OFFLINE DEMO • Simulated stream through live OpenUI renderer",
                                color = p.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = state.showRaw,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "unburn_toggle",
                    ) { showRaw ->
                        if (showRaw) {
                            RawOpenUiViewer(
                                source = state.openUiSource,
                                isStreaming = state.isStreaming,
                                onCopy = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("OpenUI Lang", state.openUiSource))
                                },
                            )
                        } else {
                            vm.renderer.Render(
                                sessionKey = state.activeSessionId ?: "empty",
                                program = state.openUiSource,
                                isStreaming = state.isStreaming,
                                savedOpenUiStateJson = state.openUiStateJson,
                                interactionBridge = vm,
                                timerBridge = vm.timerController,
                                onAction = vm::handleUiAction,
                                onOpenUiStateUpdate = vm::onOpenUiStateChanged,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showSettings) {
        SettingsBottomSheet(
            state = state,
            onDismiss = { showSettings = false },
            onSelectProvider = vm::setProviderType,
            onUpdateGatewayModel = vm::updateGatewayModel,
            onUpdateCustomProvider = vm::updateCustomProvider,
            onSaveApiKey = vm::saveApiKey,
            onRefreshModels = vm::refreshModels,
            onToggleDarkMode = vm::toggleDarkMode,
            onClearCache = vm::clearCacheKeepSaved,
        )
    }

    state.pendingOpenUrl?.let { url ->
        val host = runCatching { Uri.parse(url).host ?: url }.getOrDefault(url)
        AlertDialog(
            onDismissRequest = vm::dismissOpenUrl,
            containerColor = p.surface,
            title = {
                Text("Open external link?", color = p.ink, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "Host: $host\n\n$url",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.dismissOpenUrl()
                        onOpenExternalUrl(url)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                ) {
                    Text("Open HTTPS", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissOpenUrl) {
                    Text("Cancel", color = p.ink)
                }
            },
        )
    }
}

@Composable
private fun WorkspaceTopBar(
    state: WorkspaceUiState,
    onMenuClick: () -> Unit,
    onToggleRaw: () -> Unit,
    onToggleSave: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    Surface(
        color = p.background,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Open navigation drawer" },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_menu),
                        contentDescription = null,
                        tint = p.ink,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        color = p.ink,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (state.isStreaming) "Streaming OpenUI Lang…"
                        else if (state.openUiSource.isNotBlank()) state.settings.providerType.label
                        else "Generative-UI Workspace",
                        color = if (state.isStreaming) p.accent else p.mutedInk,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (state.openUiSource.isNotBlank() || state.isStreaming) {
                    Surface(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleRaw)
                            .semantics { contentDescription = "Toggle raw OpenUI code" },
                        color = if (state.showRaw) p.accent else p.surfaceVariant,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (state.showRaw) p.accent else p.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_code),
                                contentDescription = null,
                                tint = if (state.showRaw) p.onAccent else p.ink,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (state.showRaw) "Live UI" else "Unburn",
                                color = if (state.showRaw) p.onAccent else p.ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "Save mini-app" },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_bookmark),
                            contentDescription = null,
                            tint = if (state.isSaved) p.accent else p.mutedInk,
                        )
                    }
                } else {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "Open settings" },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = null,
                            tint = p.ink,
                        )
                    }
                }
            }
            HorizontalDivider(color = p.border.copy(alpha = 0.2f))
        }
    }
}

@Composable
private fun PromptBottomBar(
    input: String,
    isStreaming: Boolean,
    hasActiveApp: Boolean,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    Surface(
        color = p.background,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            HorizontalDivider(color = p.border.copy(alpha = 0.2f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            if (hasActiveApp) "Refine this mini-app (e.g. \"make it 3 days\")…"
                            else "Ask anything to build a native mini-app…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                )

                if (isStreaming) {
                    Button(
                        onClick = onStop,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.ink,
                            contentColor = p.surface,
                        ),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 52.dp, minHeight = 52.dp)
                            .semantics { contentDescription = "Stop streaming" },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_stop),
                            contentDescription = null,
                            tint = p.surface,
                        )
                    }
                } else {
                    Button(
                        onClick = onSend,
                        enabled = input.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.accent,
                            contentColor = p.onAccent,
                        ),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 52.dp, minHeight = 52.dp)
                            .semantics { contentDescription = "Build mini-app" },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_send),
                            contentDescription = null,
                            tint = p.onAccent,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyWorkspaceView(
    showcaseDemos: List<ShowcaseSpec>,
    hasApiKey: Boolean,
    onLaunchShowcase: (ShowcaseSpec) -> Unit,
    onRunLivePrompt: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val p = LocalBurnOsPalette.current

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EditorialSurface(accent = true) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "BURNOS WORKSPACE",
                    color = p.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = "Every prompt builds a live native mini-app.",
                    color = p.ink,
                    fontSize = 23.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "No chat bubbles. Stream OpenUI Lang straight into interactive checklists, timers, itineraries, carousels, and explainers.",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!hasApiKey) {
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Configure OpenUI Gateway Key (BYOK)", color = p.ink, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Text(
            text = "Offline Showcase (Works immediately)",
            color = p.ink,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            showcaseDemos.forEach { demo ->
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onLaunchShowcase(demo) },
                    color = p.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(p.borderWidth, p.border),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(demo.shortChip, color = p.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Offline demo →", color = p.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (hasApiKey) {
            Text(
                text = "Try a live prompt",
                color = p.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "Help me take notes for OS exam",
                    "Set a 25-minute deep study timer",
                    "Plan a weekend in Kyoto with budget",
                ).forEach { prompt ->
                    Surface(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onRunLivePrompt(prompt) },
                        color = p.surfaceVariant,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.border),
                    ) {
                        Text(
                            text = prompt,
                            color = p.ink,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RawOpenUiViewer(
    source: String,
    isStreaming: Boolean,
    onCopy: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    Surface(
        color = p.codeBackground,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(p.borderWidth, p.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isStreaming) "OPENUI LANG • STREAMING" else "OPENUI LANG • RAW SOURCE",
                    color = p.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                TextButton(
                    onClick = onCopy,
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                ) {
                    Text("Copy", color = p.codeInk, fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = source.ifBlank { "// Waiting for stream…" },
                color = p.codeInk,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun ErrorBannerCard(
    message: String,
    showSettingsCta: Boolean,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onTryDemo: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    Surface(
        color = p.error.copy(alpha = 0.1f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.25.dp, p.error),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = message,
                color = p.ink,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showSettingsCta) {
                    Button(
                        onClick = onOpenSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Open Settings", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onTryDemo,
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Try Offline Demo", color = p.ink)
                    }
                } else {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BurnOsDrawer(
    state: WorkspaceUiState,
    showcaseDemos: List<ShowcaseSpec>,
    onNewWorkspace: () -> Unit,
    onLaunchShowcase: (ShowcaseSpec) -> Unit,
    onOpenSession: (com.burnos.app.data.db.MiniAppSessionEntity) -> Unit,
    onDeleteSession: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    ModalDrawerSheet(
        drawerContainerColor = p.background,
        modifier = Modifier.width(300.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("BurnOS", color = p.accent, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                text = "Every prompt builds a live native mini-app.",
                color = p.mutedInk,
                fontSize = 12.sp,
            )

            Button(
                onClick = onNewWorkspace,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
            ) {
                Text("+ New Workspace", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Provider & API Settings", color = p.ink, fontWeight = FontWeight.SemiBold)
            }

            HorizontalDivider(color = p.border.copy(alpha = 0.2f))
            Text("Offline Showcase", color = p.mutedInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            showcaseDemos.forEach { demo ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onLaunchShowcase(demo) },
                    color = p.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, p.border.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = demo.title,
                        color = p.ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    )
                }
            }

            val saved = state.sessions.filter { it.isSaved }
            val recent = state.sessions.filter { !it.isSaved }

            if (saved.isNotEmpty()) {
                HorizontalDivider(color = p.border.copy(alpha = 0.2f))
                Text("Saved Mini-Apps", color = p.mutedInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                saved.forEach { session ->
                    SessionDrawerRow(
                        title = session.title,
                        subtitle = if (session.isOfflineDemo) "Offline demo" else session.providerLabel,
                        isActive = session.id == state.activeSessionId,
                        onOpen = { onOpenSession(session) },
                        onDelete = { onDeleteSession(session.id) },
                    )
                }
            }

            if (recent.isNotEmpty()) {
                HorizontalDivider(color = p.border.copy(alpha = 0.2f))
                Text("Recent History", color = p.mutedInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                recent.take(20).forEach { session ->
                    SessionDrawerRow(
                        title = session.title,
                        subtitle = if (session.isOfflineDemo) "Offline demo" else session.providerLabel,
                        isActive = session.id == state.activeSessionId,
                        onOpen = { onOpenSession(session) },
                        onDelete = { onDeleteSession(session.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionDrawerRow(
    title: String,
    subtitle: String,
    isActive: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpen),
        color = if (isActive) p.accent.copy(alpha = 0.12f) else p.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isActive) p.accent else p.border.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = p.ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(text = subtitle, color = p.mutedInk, fontSize = 11.sp)
            }
            TextButton(
                onClick = onDelete,
                modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp),
            ) {
                Text("×", color = p.mutedInk, fontSize = 18.sp)
            }
        }
    }
}

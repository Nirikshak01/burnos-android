package com.burnos.app.ui.workspace

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnos.app.R
import com.burnos.app.data.db.HistoryGrouper
import com.burnos.app.data.db.MiniAppSessionEntity
import com.burnos.app.data.prefs.ProviderType
import com.burnos.app.data.showcase.ShowcaseSpec
import com.burnos.app.ui.components.ApiSetupPanel
import com.burnos.app.ui.components.GlassBackdrop
import com.burnos.app.ui.components.GlassCardSurface
import com.burnos.app.ui.components.GlassPillSurface
import com.burnos.app.ui.components.ProfileAvatarCircle
import com.burnos.app.ui.components.PromptHeaderPill
import com.burnos.app.ui.openui.MiniAppInteractionBridge
import com.burnos.app.ui.openui.NoOpMiniAppInteractionBridge
import com.burnos.app.ui.openui.NoOpTimerBridge
import com.burnos.app.ui.openui.TimerBridge
import com.burnos.app.ui.renderer.UiAction
import com.burnos.app.ui.renderer.UiRenderer
import com.burnos.app.ui.settings.SettingsScreen
import com.burnos.app.ui.theme.BurnOsLayout
import com.burnos.app.ui.theme.LocalBurnOsPalette
import kotlinx.coroutines.launch

@Composable
fun WorkspaceScreen(
    vm: WorkspaceViewModel,
    onVoiceInputClick: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
) {
    val state by vm.uiState.collectAsState()
    val avatarBitmap by vm.avatarBitmap.collectAsState()
    val p = LocalBurnOsPalette.current
    val context = LocalContext.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var renameTarget by remember { mutableStateOf<MiniAppSessionEntity?>(null) }

    LaunchedEffect(state.statusNotice) {
        val msg = state.statusNotice
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusNotice()
        }
    }

    BackHandler(enabled = drawerState.isOpen || state.destination != DrawerDestination.HOME) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            state.destination != DrawerDestination.HOME -> vm.navigateTo(DrawerDestination.HOME)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = state.destination == DrawerDestination.HOME,
        drawerContent = {
            BurnOsDrawerSheet(
                state = state,
                onSelectDestination = { dest ->
                    scope.launch { drawerState.close() }
                    if (dest == DrawerDestination.HOME) {
                        vm.newWorkspace()
                    } else {
                        vm.navigateTo(dest)
                    }
                },
                onOpenSession = { entity ->
                    vm.openSession(entity)
                    scope.launch { drawerState.close() }
                },
                onLongPressSession = { entity ->
                    renameTarget = entity
                },
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    vm.navigateTo(DrawerDestination.SETTINGS)
                },
            )
        },
    ) {
        AnimatedContent(
            targetState = state.destination,
            transitionSpec = {
                if (targetState == DrawerDestination.HOME) {
                    (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { -it / 6 }) togetherWith
                        (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 6 })
                } else {
                    (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 6 }) togetherWith
                        (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 6 })
                }
            },
            label = "burnos_destination",
        ) { dest ->
            when (dest) {
                DrawerDestination.HOME -> {
                    WorkspaceHomeContent(
                        state = state,
                        showcaseDemos = vm.showcaseDemos,
                        renderer = vm.renderer,
                        interactionBridge = vm,
                        timerBridge = vm.timerController,
                        snackbarHostState = snackbarHostState,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onNewChatClick = vm::newWorkspace,
                        onSelectModel = { provider, model ->
                            vm.setProviderType(provider)
                            if (provider == ProviderType.OPENUI_GATEWAY) {
                                vm.updateGatewayModel(model)
                            } else {
                                vm.updateCustomProvider(state.settings.customBaseUrl, model)
                            }
                        },
                        onOpenSettings = { vm.navigateTo(DrawerDestination.SETTINGS) },
                        onOpenApiKeyModal = vm::openApiKeyModal,
                        onToggleRaw = vm::toggleRawView,
                        onToggleSave = vm::toggleSavedCurrent,
                        onPromptChange = vm::updatePromptInput,
                        onSubmitPrompt = { vm.submitPrompt() },
                        onStopStreaming = vm::stopStreaming,
                        onRetry = vm::retryLastPrompt,
                        onVoiceClick = onVoiceInputClick,
                        onLaunchShowcase = vm::launchShowcase,
                        onUiAction = vm::handleUiAction,
                        onOpenUiStateUpdate = vm::onOpenUiStateChanged,
                        onCopyRaw = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("OpenUI Lang", state.openUiSource))
                            vm.showNotice("Copied OpenUI Lang.")
                        },
                    )
                }

                DrawerDestination.SETTINGS -> {
                    SettingsScreen(
                        state = state,
                        onBack = { vm.navigateTo(DrawerDestination.HOME) },
                        onUpdateProfileName = vm::setProfileName,
                        onSelectProvider = vm::setProviderType,
                        onUpdateGatewayModel = vm::updateGatewayModel,
                        onUpdateCustomProvider = vm::updateCustomProvider,
                        onSaveApiKey = vm::saveApiKey,
                        onRefreshModels = vm::refreshModels,
                        onToggleDarkMode = vm::toggleDarkMode,
                        onClearCache = vm::clearCacheKeepSaved,
                    )
                }

                DrawerDestination.PROJECTS,
                DrawerDestination.CRON,
                DrawerDestination.NOTES,
                DrawerDestination.TODO,
                DrawerDestination.SCHEDULE -> {
                    PartBPreviewScreen(
                        destination = dest,
                        onBack = { vm.navigateTo(DrawerDestination.HOME) },
                    )
                }
            }
        }
    }

    renameTarget?.let { target ->
        HistoryManageDialog(
            entity = target,
            onDismiss = { renameTarget = null },
            onRename = { newTitle ->
                vm.renameSession(target.id, newTitle)
                renameTarget = null
            },
            onDelete = {
                vm.deleteSession(target.id)
                renameTarget = null
            },
        )
    }

    if (state.showApiKeyModal) {
        AlertDialog(
            onDismissRequest = vm::dismissApiKeyModal,
            containerColor = p.surface,
            title = {
                Text("Set API key", color = p.ink, style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ApiSetupPanel(
                        baseUrl = state.settings.activeBaseUrl,
                        selectedModel = state.settings.activeModel,
                        hasSavedKey = state.settings.hasActiveKey,
                        detectedModels = state.availableModels,
                        isLoadingModels = state.isLoadingModels,
                        modelsError = state.modelsError,
                        onDetectModels = vm::detectProviderAndModels,
                        onSelectModel = vm::selectDetectedModel,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = vm::dismissApiKeyModal) {
                    Text("Done", color = p.ink, style = MaterialTheme.typography.labelLarge)
                }
            },
        )
    }

    state.pendingOpenUrl?.let { url ->
        val host = runCatching { Uri.parse(url).host ?: url }.getOrDefault(url)
        AlertDialog(
            onDismissRequest = vm::dismissOpenUrl,
            containerColor = p.surface,
            title = {
                Text("Open external link?", color = p.ink, style = MaterialTheme.typography.titleLarge)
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.primaryAction,
                        contentColor = p.onPrimaryAction,
                    ),
                ) {
                    Text("Open HTTPS", style = MaterialTheme.typography.labelLarge)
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
fun WorkspaceHomeContent(
    state: WorkspaceUiState,
    showcaseDemos: List<ShowcaseSpec>,
    renderer: UiRenderer,
    interactionBridge: MiniAppInteractionBridge = NoOpMiniAppInteractionBridge,
    timerBridge: TimerBridge = NoOpTimerBridge,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onMenuClick: () -> Unit = {},
    onNewChatClick: () -> Unit = {},
    onSelectModel: (ProviderType, String) -> Unit = { _, _ -> },
    onOpenSettings: () -> Unit = {},
    onOpenApiKeyModal: () -> Unit = {},
    onToggleRaw: () -> Unit = {},
    onToggleSave: () -> Unit = {},
    onPromptChange: (String) -> Unit = {},
    onSubmitPrompt: () -> Unit = {},
    onStopStreaming: () -> Unit = {},
    onRetry: () -> Unit = {},
    onVoiceClick: () -> Unit = {},
    onLaunchShowcase: (ShowcaseSpec) -> Unit = {},
    onUiAction: (UiAction) -> Unit = {},
    onOpenUiStateUpdate: (String) -> Unit = {},
    onCopyRaw: () -> Unit = {},
) {
    val p = LocalBurnOsPalette.current
    val hasActiveApp = state.openUiSource.isNotBlank() || state.isStreaming

    GlassBackdrop {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                WorkspaceTopBar(
                    state = state,
                    hasActiveApp = hasActiveApp,
                    onMenuClick = onMenuClick,
                    onNewChatClick = onNewChatClick,
                    onSelectModel = onSelectModel,
                    onOpenSettings = onOpenSettings,
                    onOpenApiKeyModal = onOpenApiKeyModal,
                    onToggleRaw = onToggleRaw,
                    onToggleSave = onToggleSave,
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(p.background.copy(alpha = 0.85f))
                        .padding(top = 6.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!hasActiveApp) {
                        SuggestionChipsRow(
                            demos = showcaseDemos,
                            onSelectDemo = onLaunchShowcase,
                        )
                    }
                    PillPromptInput(
                        input = state.promptInput,
                        isStreaming = state.isStreaming,
                        hasActiveLiveApp = hasActiveApp && !state.isOfflineDemo,
                        onInputChange = onPromptChange,
                        onSend = onSubmitPrompt,
                        onStop = onStopStreaming,
                        onVoiceClick = onVoiceClick,
                    )
                }
            },
        ) { innerPadding ->
            if (!hasActiveApp && state.errorBanner == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Good to see you",
                            color = p.ink,
                            style = MaterialTheme.typography.headlineLarge,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "What's on your mind today?",
                            color = p.mutedInk,
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = BurnOsLayout.MaxReadableWidth)
                            .verticalScroll(rememberScrollState())
                            .padding(
                                horizontal = BurnOsLayout.PageHorizontalPadding,
                                vertical = 12.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(BurnOsLayout.SectionSpacing),
                    ) {
                        if (state.activePrompt.isNotBlank()) {
                            PromptHeaderPill(
                                prompt = state.activePrompt,
                                isOfflineDemo = state.isOfflineDemo,
                            )
                        }

                        if (state.errorBanner != null) {
                            ErrorBannerCard(
                                message = state.errorBanner,
                                showSettingsCta = state.missingKeyBanner,
                                onRetry = onRetry,
                                onOpenSettings = onOpenSettings,
                                onTryDemo = {
                                    showcaseDemos.firstOrNull()?.let(onLaunchShowcase)
                                },
                            )
                        }

                        if (hasActiveApp) {
                            AnimatedContent(
                                targetState = state.showRaw,
                                transitionSpec = {
                                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                                },
                                label = "unburn_toggle",
                            ) { showRaw ->
                                if (showRaw) {
                                    RawOpenUiViewer(
                                        source = state.openUiSource,
                                        isStreaming = state.isStreaming,
                                        onCopy = onCopyRaw,
                                    )
                                } else {
                                    renderer.Render(
                                        sessionKey = state.activeSessionId ?: "empty",
                                        program = state.openUiSource,
                                        isStreaming = state.isStreaming,
                                        savedOpenUiStateJson = state.openUiStateJson,
                                        interactionBridge = interactionBridge,
                                        timerBridge = timerBridge,
                                        onAction = onUiAction,
                                        onOpenUiStateUpdate = onOpenUiStateUpdate,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceTopBar(
    state: WorkspaceUiState,
    hasActiveApp: Boolean,
    onMenuClick: () -> Unit,
    onNewChatClick: () -> Unit,
    onSelectModel: (ProviderType, String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenApiKeyModal: () -> Unit,
    onToggleRaw: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    var modelMenuExpanded by remember { mutableStateOf(false) }
    val hasKey = state.settings.hasActiveKey

    val modelLabel = remember(state.settings.activeModel, hasKey) {
        if (!hasKey) "Set API key"
        else formatModelDisplayName(state.settings.activeModel)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconButton(
            onClick = onMenuClick,
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = "Open sidebar" },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_sidebar),
                contentDescription = null,
                tint = p.ink,
                modifier = Modifier.size(22.dp),
            )
        }

        if (!hasActiveApp) {
            Box {
                GlassPillSurface(
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp),
                    onClick = {
                        if (!hasKey) onOpenApiKeyModal()
                        else modelMenuExpanded = true
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(p.primaryAction),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "B",
                                color = p.onPrimaryAction,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Text(
                            text = modelLabel,
                            color = p.ink,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_down),
                            contentDescription = null,
                            tint = p.mutedInk,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                ModelSelectorDropdown(
                    expanded = modelMenuExpanded,
                    state = state,
                    onDismiss = { modelMenuExpanded = false },
                    onSelectModel = { provider, model ->
                        modelMenuExpanded = false
                        onSelectModel(provider, model)
                    },
                    onOpenSettings = {
                        modelMenuExpanded = false
                        onOpenSettings()
                    },
                )
            }
            Spacer(Modifier.weight(1f))
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title,
                    color = p.ink,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = when {
                    state.isStreaming && state.isOfflineDemo -> "Offline demo • Streaming…"
                    state.isStreaming -> "$modelLabel • Streaming…"
                    state.isOfflineDemo -> "Offline demo"
                    else -> modelLabel
                }
                Text(
                    text = subtitle,
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            GlassPillSurface(
                modifier = Modifier
                    .defaultMinSize(minHeight = 38.dp)
                    .semantics { contentDescription = "Toggle raw OpenUI code" },
                selected = state.showRaw,
                onClick = onToggleRaw,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_code),
                        contentDescription = null,
                        tint = if (state.showRaw) p.onPrimaryAction else p.ink,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (state.showRaw) "UI" else "Unburn",
                        color = if (state.showRaw) p.onPrimaryAction else p.ink,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            IconButton(
                onClick = onToggleSave,
                modifier = Modifier
                    .size(44.dp)
                    .semantics { contentDescription = "Save mini-app" },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_bookmark),
                    contentDescription = null,
                    tint = if (state.isSaved) p.ink else p.mutedInk,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        IconButton(
            onClick = onNewChatClick,
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = "New chat" },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_new_chat),
                contentDescription = null,
                tint = p.ink,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ModelSelectorDropdown(
    expanded: Boolean,
    state: WorkspaceUiState,
    onDismiss: () -> Unit,
    onSelectModel: (ProviderType, String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    val gatewaySuggestions = remember(state.availableModels, state.settings.gatewayModel) {
        (listOf(state.settings.gatewayModel) + state.availableModels + listOf(
            "google/gemini-3.6-flash-free",
            "google/gemini-4-hydrogen-free",
        )).filter { it.isNotBlank() }.distinct().take(6)
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = p.surface,
    ) {
        Text(
            text = "OpenUI Gateway",
            color = p.mutedInk,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
        gatewaySuggestions.forEach { modelId ->
            val selected = state.settings.providerType == ProviderType.OPENUI_GATEWAY &&
                state.settings.gatewayModel == modelId
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (selected) "✓ ${formatModelDisplayName(modelId)}" else formatModelDisplayName(modelId),
                        color = p.ink,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                onClick = { onSelectModel(ProviderType.OPENUI_GATEWAY, modelId) },
            )
        }
        HorizontalDivider(color = p.border)
        DropdownMenuItem(
            text = {
                val selected = state.settings.providerType == ProviderType.CUSTOM_OPENAI
                Text(
                    text = if (selected) "✓ Custom (${state.settings.customModel})" else "Custom (${state.settings.customModel})",
                    color = p.ink,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            onClick = { onSelectModel(ProviderType.CUSTOM_OPENAI, state.settings.customModel) },
        )
        DropdownMenuItem(
            text = {
                Text(
                    text = "Model & API Settings…",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.labelLarge,
                )
            },
            onClick = onOpenSettings,
        )
    }
}

@Composable
private fun SuggestionChipsRow(
    demos: List<ShowcaseSpec>,
    onSelectDemo: (ShowcaseSpec) -> Unit,
) {
    val p = LocalBurnOsPalette.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(demos, key = { it.id }) { demo ->
            GlassPillSurface(
                modifier = Modifier.defaultMinSize(minHeight = 42.dp),
                onClick = { onSelectDemo(demo) },
            ) {
                Text(
                    text = demo.shortChip,
                    color = p.ink,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun PillPromptInput(
    input: String,
    isStreaming: Boolean,
    hasActiveLiveApp: Boolean,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onVoiceClick: () -> Unit,
) {
    val p = LocalBurnOsPalette.current

    GlassCardSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        elevated = true,
        radius = 28.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (input.isEmpty()) {
                    Text(
                        text = if (hasActiveLiveApp) "Refine this mini-app..." else "Ask anything...",
                        color = p.mutedInk,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = input,
                    onValueChange = onInputChange,
                    maxLines = 4,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = p.ink),
                    cursorBrush = SolidColor(p.primaryAction),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            IconButton(
                onClick = onVoiceClick,
                modifier = Modifier
                    .size(44.dp)
                    .semantics { contentDescription = "Voice input" },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_mic),
                    contentDescription = null,
                    tint = p.mutedInk,
                    modifier = Modifier.size(20.dp),
                )
            }

            val canSend = input.isNotBlank()
            val btnBg = when {
                isStreaming -> p.primaryAction
                canSend -> p.primaryAction
                else -> p.surfaceVariant
            }
            val iconTint = when {
                isStreaming || canSend -> p.onPrimaryAction
                else -> p.mutedInk
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(btnBg)
                    .clickable(enabled = isStreaming || canSend) {
                        if (isStreaming) onStop() else onSend()
                    }
                    .semantics {
                        contentDescription = if (isStreaming) "Stop streaming" else "Send prompt"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(if (isStreaming) R.drawable.ic_stop else R.drawable.ic_arrow_up),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BurnOsDrawerSheet(
    state: WorkspaceUiState,
    onSelectDestination: (DrawerDestination) -> Unit,
    onOpenSession: (MiniAppSessionEntity) -> Unit,
    onLongPressSession: (MiniAppSessionEntity) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    val groupedHistory = remember(state.sessions) {
        HistoryGrouper.groupByDay(state.sessions, timestampProvider = { it.updatedAtMs })
    }

    ModalDrawerSheet(
        drawerContainerColor = p.background,
        modifier = Modifier.width(300.dp),
    ) {
        GlassBackdrop(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
            // Top nav destinations
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val navItems = listOf(
                    DrawerDestination.HOME to R.drawable.ic_new_chat,
                    DrawerDestination.PROJECTS to R.drawable.ic_projects,
                    DrawerDestination.CRON to R.drawable.ic_cron,
                    DrawerDestination.NOTES to R.drawable.ic_notes,
                    DrawerDestination.TODO to R.drawable.ic_todo,
                    DrawerDestination.SCHEDULE to R.drawable.ic_schedule,
                )
                navItems.forEach { (dest, iconRes) ->
                    val selected = state.destination == dest &&
                        (dest != DrawerDestination.HOME || state.activeSessionId == null)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) p.surfaceVariant else Color.Transparent)
                            .clickable { onSelectDestination(dest) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = p.ink,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = dest.label,
                            color = p.ink,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            HorizontalDivider(color = p.border)

            // Middle grouped history
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (groupedHistory.isEmpty()) {
                    item {
                        Text(
                            text = "No history yet",
                            color = p.mutedInk,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        )
                    }
                } else {
                    groupedHistory.forEach { group ->
                        item(key = "header_${group.bucket.name}") {
                            Text(
                                text = group.bucket.label,
                                color = p.mutedInk,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 12.dp,
                                    bottom = 4.dp,
                                ),
                            )
                        }
                        items(group.items, key = { it.id }) { session ->
                            val isActive = session.id == state.activeSessionId &&
                                state.destination == DrawerDestination.HOME
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isActive) p.surfaceVariant else Color.Transparent)
                                    .combinedClickable(
                                        onClick = { onOpenSession(session) },
                                        onLongClick = { onLongPressSession(session) },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = session.title,
                                    color = p.ink,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (session.isSaved) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        painter = painterResource(R.drawable.ic_bookmark),
                                        contentDescription = "Saved",
                                        tint = p.mutedInk,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom fixed footer: local profile on left, settings icon on right
            HorizontalDivider(color = p.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val initial = state.settings.profileName
                        .trim()
                        .firstOrNull()
                        ?.uppercaseChar()
                        ?.toString() ?: "B"
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(p.primaryAction),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initial,
                            color = p.onPrimaryAction,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Text(
                        text = state.settings.profileName,
                        color = p.ink,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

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
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun HistoryManageDialog(
    entity: MiniAppSessionEntity,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    var titleDraft by remember(entity.id) { mutableStateOf(entity.title) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        title = {
            Text("Manage session", color = p.ink, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onRename(titleDraft) },
                enabled = titleDraft.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.primaryAction,
                    contentColor = p.onPrimaryAction,
                ),
            ) {
                Text("Rename", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDelete) {
                    Text("Delete", color = p.error)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = p.ink)
                }
            }
        },
    )
}

@Composable
private fun PartBPreviewScreen(
    destination: DrawerDestination,
    onBack: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Back to workspace" },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_back),
                        contentDescription = null,
                        tint = p.ink,
                    )
                }
                Text(
                    text = destination.label,
                    color = p.ink,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            HorizontalDivider(color = p.border)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                GlassCardSurface(modifier = Modifier.widthIn(max = 420.dp)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = destination.label,
                            color = p.ink,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "Local Room-backed ${destination.label} view arrives in Part B.",
                            color = p.mutedInk,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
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
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isStreaming) "OPENUI LANG • STREAMING" else "OPENUI LANG • RAW",
                    color = p.codeInk,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                )
                TextButton(
                    onClick = onCopy,
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                ) {
                    Text("Copy", color = p.codeInk, style = MaterialTheme.typography.labelLarge)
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
    GlassCardSurface(elevated = true) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.primaryAction,
                            contentColor = p.onPrimaryAction,
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Open Settings", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onTryDemo,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Try Offline Demo", color = p.ink, style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.primaryAction,
                            contentColor = p.onPrimaryAction,
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text("Retry", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private fun formatModelDisplayName(rawModel: String): String {
    val shortName = rawModel.substringAfterLast('/')
        .removeSuffix("-free")
        .replace('-', ' ')
        .trim()
    if (shortName.isBlank()) return "Select Model"
    return shortName.split(' ')
        .joinToString(" ") { part ->
            if (part.all { it.isDigit() || it == '.' }) part
            else part.replaceFirstChar { it.uppercaseChar() }
        }
}

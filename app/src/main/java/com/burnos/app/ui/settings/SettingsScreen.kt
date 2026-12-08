package com.burnos.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.burnos.app.R
import com.burnos.app.data.prefs.ProviderType
import com.burnos.app.ui.components.GlassBackdrop
import com.burnos.app.ui.components.GlassCardSurface
import com.burnos.app.ui.components.glassPressScale
import com.burnos.app.ui.theme.BurnOsLayout
import com.burnos.app.ui.theme.LocalBurnOsPalette
import com.burnos.app.ui.workspace.WorkspaceUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: WorkspaceUiState,
    onBack: () -> Unit,
    onUpdateProfileName: (String) -> Unit,
    onSelectProvider: (ProviderType) -> Unit,
    onUpdateGatewayModel: (String) -> Unit,
    onUpdateCustomProvider: (baseUrl: String, model: String) -> Unit,
    onSaveApiKey: (ProviderType, String) -> Unit,
    onRefreshModels: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val settings = state.settings

    var profileDraft by remember(settings.profileName) { mutableStateOf(settings.profileName) }
    var gatewayModelDraft by remember(settings.gatewayModel) { mutableStateOf(settings.gatewayModel) }
    var customBaseUrlDraft by remember(settings.customBaseUrl) { mutableStateOf(settings.customBaseUrl) }
    var customModelDraft by remember(settings.customModel) { mutableStateOf(settings.customModel) }
    var keyDraft by remember(settings.providerType) { mutableStateOf("") }

    GlassBackdrop(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
        // Top App Bar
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
                text = "Settings",
                color = p.ink,
                style = MaterialTheme.typography.titleLarge,
            )
        }
        HorizontalDivider(color = p.border)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Local Profile Section
            SettingsSection(title = "Local Profile") {
                OutlinedTextField(
                    value = profileDraft,
                    onValueChange = {
                        profileDraft = it
                        onUpdateProfileName(it)
                    },
                    label = { Text("Display name (stored locally)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Local device profile only — no account login or server sync.",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            // AI Provider Section
            SettingsSection(title = "AI Provider") {
                ProviderType.entries.forEach { provider ->
                    val selected = settings.providerType == provider
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .glassPressScale { onSelectProvider(provider) },
                        color = if (selected) p.surfaceVariant else p.glassSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) p.primaryAction else p.border,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = provider.label + if (provider == ProviderType.OPENUI_GATEWAY) " (Default)" else "",
                                color = p.ink,
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(
                                text = provider.defaultBaseUrl,
                                color = p.mutedInk,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                if (settings.providerType == ProviderType.OPENUI_GATEWAY) {
                    OutlinedTextField(
                        value = gatewayModelDraft,
                        onValueChange = {
                            gatewayModelDraft = it
                            onUpdateGatewayModel(it)
                        },
                        label = { Text("Model ID (editable)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(
                        value = customBaseUrlDraft,
                        onValueChange = {
                            customBaseUrlDraft = it
                            onUpdateCustomProvider(it, customModelDraft)
                        },
                        label = { Text("Base URL (OpenAI-compatible /v1)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = customModelDraft,
                        onValueChange = {
                            customModelDraft = it
                            onUpdateCustomProvider(customBaseUrlDraft, it)
                        },
                        label = { Text("Model ID (editable)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onRefreshModels,
                        enabled = !state.isLoadingModels,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                    ) {
                        Text(
                            text = if (state.isLoadingModels) "Loading /models…" else "Load /models",
                            color = p.ink,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    if (state.modelsError != null) {
                        Text(
                            text = state.modelsError,
                            color = p.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (state.availableModels.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.availableModels.take(12).forEach { modelId ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        if (settings.providerType == ProviderType.OPENUI_GATEWAY) {
                                            gatewayModelDraft = modelId
                                            onUpdateGatewayModel(modelId)
                                        } else {
                                            customModelDraft = modelId
                                            onUpdateCustomProvider(customBaseUrlDraft, modelId)
                                        }
                                    },
                                color = p.surfaceVariant,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, p.border),
                            ) {
                                Text(
                                    text = modelId,
                                    color = p.ink,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // API Key Section
            SettingsSection(title = "API Key (Encrypted On-Device)") {
                val hasKey = settings.hasActiveKey
                Text(
                    text = if (hasKey) "Stored encrypted via Android Keystore (AES-256-GCM)" else "No API key configured for ${settings.providerType.label}",
                    color = if (hasKey) p.success else p.mutedInk,
                    style = MaterialTheme.typography.labelMedium,
                )
                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    label = {
                        Text(
                            if (settings.providerType == ProviderType.OPENUI_GATEWAY) "Paste THESYS_API_KEY"
                            else "Paste Provider API Key"
                        )
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            if (keyDraft.isNotBlank()) {
                                onSaveApiKey(settings.providerType, keyDraft)
                                keyDraft = ""
                            }
                        },
                        enabled = keyDraft.isNotBlank(),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.primaryAction,
                            contentColor = p.onPrimaryAction,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Encrypt & Save Key", style = MaterialTheme.typography.labelLarge)
                    }
                    if (hasKey) {
                        OutlinedButton(
                            onClick = { onSaveApiKey(settings.providerType, "") },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, p.border),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Clear", color = p.error, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Appearance Section
            SettingsSection(title = "Appearance") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dark Theme", color = p.ink, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Neutral matte dark palette",
                            color = p.mutedInk,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(
                        checked = settings.darkMode,
                        onCheckedChange = { onToggleDarkMode() },
                    )
                }
            }

            // Storage Section
            SettingsSection(title = "Storage") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Used: ${state.storageStats?.formattedTotal() ?: "…"}",
                            color = p.ink,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = state.storageStats?.formattedBreakdown() ?: "Calculating…",
                            color = p.mutedInk,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    OutlinedButton(
                        onClick = onClearCache,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                    ) {
                        Text("Clear Cache", color = p.ink, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            color = p.mutedInk,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        GlassCardSurface(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(BurnOsLayout.CardPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
            }
        }
    }
}

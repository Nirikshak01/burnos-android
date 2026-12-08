package com.burnos.app.ui.settings

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.burnos.app.BuildConfig
import com.burnos.app.R
import com.burnos.app.data.prefs.ProviderType
import com.burnos.app.ui.components.ApiSetupPanel
import com.burnos.app.ui.components.GlassBackdrop
import com.burnos.app.ui.components.GlassCardSurface
import com.burnos.app.ui.components.ProfileAvatarCircle
import com.burnos.app.ui.theme.BurnOsLayout
import com.burnos.app.ui.theme.LocalBurnOsPalette
import com.burnos.app.ui.workspace.WorkspaceUiState

@Composable
fun SettingsScreen(
    state: WorkspaceUiState,
    avatarBitmap: Bitmap? = null,
    onBack: () -> Unit,
    onUpdateProfileName: (String) -> Unit,
    onPickProfileImage: (Uri) -> Unit = {},
    onClearProfileImage: () -> Unit = {},
    onDetectModels: (baseUrl: String, apiKey: String) -> Unit = { _, _ -> },
    onSelectDetectedModel: (baseUrl: String, modelId: String) -> Unit = { _, _ -> },
    onSaveApiKey: (ProviderType, String) -> Unit = { _, _ -> },
    onToggleDarkMode: () -> Unit = {},
    onClearCache: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val settings = state.settings
    var profileDraft by remember(settings.profileName) {
        mutableStateOf(settings.profileName.takeUnless { it == "Local Profile" }.orEmpty())
    }
    var editingName by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onPickProfileImage(uri)
    }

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

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = BurnOsLayout.MaxReadableWidth)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = BurnOsLayout.PageHorizontalPadding, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Centered editable profile circle + name below
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                    ) {
                        ProfileAvatarCircle(
                            name = settings.profileName,
                            avatarBitmap = avatarBitmap,
                            size = 96.dp,
                            onEditClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        )

                        if (avatarBitmap != null) {
                            TextButton(onClick = onClearProfileImage) {
                                Text("Remove photo", color = p.mutedInk, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        if (editingName) {
                            OutlinedTextField(
                                value = profileDraft,
                                onValueChange = {
                                    profileDraft = it
                                    onUpdateProfileName(it)
                                },
                                label = { Text("Display name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(0.78f),
                            )
                            TextButton(onClick = { editingName = false }) {
                                Text("Done", color = p.ink, style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Text(
                                text = settings.profileName,
                                color = p.ink,
                                style = MaterialTheme.typography.headlineMedium,
                                textAlign = TextAlign.Center,
                            )
                            TextButton(onClick = { editingName = true }) {
                                Text("Edit name", color = p.mutedInk, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // 1. Appearance
                    SettingsSection(title = "Appearance") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Dark theme", color = p.ink, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Neutral matte dark glass palette",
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

                    // 2. API & Auth
                    SettingsSection(title = "API & Auth") {
                        Text(
                            text = if (settings.hasActiveKey) {
                                "Active key encrypted with Android Keystore (AES-256-GCM)"
                            } else {
                                "No API key set — offline demos active"
                            },
                            color = if (settings.hasActiveKey) p.success else p.mutedInk,
                            style = MaterialTheme.typography.labelMedium,
                        )

                        ApiSetupPanel(
                            baseUrl = settings.activeBaseUrl,
                            selectedModel = settings.activeModel,
                            hasSavedKey = settings.hasActiveKey,
                            detectedModels = state.availableModels,
                            isLoadingModels = state.isLoadingModels,
                            modelsError = state.modelsError,
                            onDetectModels = onDetectModels,
                            onSelectModel = onSelectDetectedModel,
                        )

                        if (settings.hasActiveKey) {
                            OutlinedButton(
                                onClick = { onSaveApiKey(settings.providerType, "") },
                                shape = RoundedCornerShape(BurnOsLayout.PillRadius),
                                border = BorderStroke(1.dp, p.border),
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                            ) {
                                Text("Clear saved key", color = p.error, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    // 3. Memory (honest Coming soon)
                    SettingsSection(title = "Memory") {
                        ComingSoonRow(
                            title = "Cross-session memory",
                            subtitle = "Automatically recall preferences and facts across mini-apps.",
                        )
                    }

                    // 4. Data controls
                    SettingsSection(title = "Data controls") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Local storage: ${state.storageStats?.formattedTotal() ?: "…"}",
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
                                shape = RoundedCornerShape(BurnOsLayout.PillRadius),
                                border = BorderStroke(1.dp, p.border),
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                            ) {
                                Text("Clear Cache", color = p.ink, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        HorizontalDivider(color = p.border)
                        ComingSoonRow(
                            title = "Export & cloud backup",
                            subtitle = "Encrypted backup is disabled; all data stays on-device.",
                        )
                    }

                    // 5. About
                    SettingsSection(title = "About") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("BurnOS", color = p.ink, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                color = p.mutedInk,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        Text(
                            text = "OpenUI Compose runtime • Local Room persistence • No telemetry.",
                            color = p.mutedInk,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ComingSoonRow(
    title: String,
    subtitle: String,
) {
    val p = LocalBurnOsPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, color = p.ink, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = p.mutedInk, style = MaterialTheme.typography.bodySmall)
        }
        Surface(
            color = p.surfaceVariant,
            shape = RoundedCornerShape(BurnOsLayout.PillRadius),
            border = BorderStroke(1.dp, p.border),
        ) {
            Text(
                text = "Coming soon",
                color = p.mutedInk,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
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

package com.burnos.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnos.app.data.prefs.ProviderType
import com.burnos.app.ui.theme.LocalBurnOsPalette
import com.burnos.app.ui.workspace.WorkspaceUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsBottomSheet(
    state: WorkspaceUiState,
    onDismiss: () -> Unit,
    onSelectProvider: (ProviderType) -> Unit,
    onUpdateGatewayModel: (String) -> Unit,
    onUpdateCustomProvider: (baseUrl: String, model: String) -> Unit,
    onSaveApiKey: (ProviderType, String) -> Unit,
    onRefreshModels: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onClearCache: () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val settings = state.settings

    var gatewayModelDraft by remember(settings.gatewayModel) { mutableStateOf(settings.gatewayModel) }
    var customBaseUrlDraft by remember(settings.customBaseUrl) { mutableStateOf(settings.customBaseUrl) }
    var customModelDraft by remember(settings.customModel) { mutableStateOf(settings.customModel) }
    var keyDraft by remember(settings.providerType) { mutableStateOf("") }

    LaunchedEffect(Unit) {
        keyDraft = ""
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Provider & App Settings",
                    color = p.ink,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Done", color = p.accent, fontWeight = FontWeight.Bold)
                }
            }

            // Provider selection (OpenUI Gateway first & default)
            Text(
                text = "AI Provider",
                color = p.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProviderType.entries.forEach { provider ->
                    val selected = settings.providerType == provider
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectProvider(provider) },
                        color = if (selected) p.accent.copy(alpha = 0.12f) else p.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) p.accent else p.border,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = provider.label + if (provider == ProviderType.OPENUI_GATEWAY) " (Default)" else "",
                                color = p.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                            Text(
                                text = provider.defaultBaseUrl,
                                color = p.mutedInk,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            if (settings.providerType == ProviderType.OPENUI_GATEWAY) {
                Text(
                    text = "OpenUI Gateway auto-validates & fixes streaming OpenUI Lang and supports free *-free models.",
                    color = p.mutedInk,
                    fontSize = 12.sp,
                )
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onRefreshModels,
                    enabled = !state.isLoadingModels,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, p.border),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(
                        text = if (state.isLoadingModels) "Loading /models…" else "Load /models",
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (state.modelsError != null) {
                    Text(
                        text = state.modelsError,
                        color = p.error,
                        fontSize = 12.sp,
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
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            // Encrypted API key input
            HorizontalDivider(color = p.border.copy(alpha = 0.25f))
            val hasKey = settings.hasActiveKey
            Text(
                text = if (hasKey) "API Key: Encrypted & stored on device (AES-GCM)" else "API Key: Not configured",
                color = if (hasKey) p.success else p.warning,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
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
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Encrypt & Save Key", fontWeight = FontWeight.Bold)
                }
                if (hasKey) {
                    OutlinedButton(
                        onClick = { onSaveApiKey(settings.providerType, "") },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Clear", color = p.error, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Appearance
            HorizontalDivider(color = p.border.copy(alpha = 0.25f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Dark Matte Theme", color = p.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Switch between Light Editorial and Dark Matte", color = p.mutedInk, fontSize = 12.sp)
                }
                Switch(
                    checked = settings.darkMode,
                    onCheckedChange = { onToggleDarkMode() },
                )
            }

            // Storage & Cache
            HorizontalDivider(color = p.border.copy(alpha = 0.25f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Storage Used: ${state.storageStats?.formattedTotal() ?: "…"}",
                        color = p.ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = state.storageStats?.formattedBreakdown() ?: "Calculating…",
                        color = p.mutedInk,
                        fontSize = 12.sp,
                    )
                }
                OutlinedButton(
                    onClick = onClearCache,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, p.border),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Clear Cache", color = p.ink, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

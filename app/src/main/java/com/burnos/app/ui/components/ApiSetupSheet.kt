package com.burnos.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.burnos.app.data.prefs.ProviderType
import com.burnos.app.ui.theme.BurnOsLayout
import com.burnos.app.ui.theme.LocalBurnOsPalette

/**
 * Reusable OpenAI-compatible API setup card with base URL, encrypted key entry,
 * GET {baseUrl}/models detection, and a searchable model selection box.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApiSetupPanel(
    baseUrl: String,
    selectedModel: String,
    hasSavedKey: Boolean,
    detectedModels: List<String>,
    isLoadingModels: Boolean,
    modelsError: String?,
    onDetectModels: (baseUrl: String, apiKey: String) -> Unit,
    onSelectModel: (baseUrl: String, modelId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    var baseUrlDraft by rememberSaveable(baseUrl) { mutableStateOf(baseUrl) }
    var apiKeyDraft by rememberSaveable { mutableStateOf("") }
    var modelSearch by rememberSaveable { mutableStateOf("") }

    val filteredModels = remember(detectedModels, modelSearch) {
        val q = modelSearch.trim()
        if (q.isEmpty()) detectedModels
        else detectedModels.filter { it.contains(q, ignoreCase = true) }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "OpenUI Gateway" to ProviderType.OPENUI_GATEWAY.defaultBaseUrl,
                "OpenAI" to ProviderType.CUSTOM_OPENAI.defaultBaseUrl,
            ).forEach { (label, presetUrl) ->
                val isSelected = baseUrlDraft.trim().trimEnd('/').equals(presetUrl, ignoreCase = true)
                GlassPillSurface(
                    selected = isSelected,
                    onClick = { baseUrlDraft = presetUrl },
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) p.onPrimaryAction else p.ink,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }

        OutlinedTextField(
            value = baseUrlDraft,
            onValueChange = { baseUrlDraft = it },
            label = { Text("Base URL (e.g. https://api.thesys.dev/v1)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = apiKeyDraft,
            onValueChange = { apiKeyDraft = it },
            label = {
                Text(
                    if (hasSavedKey && apiKeyDraft.isBlank()) "API Key (encrypted on device — paste to replace)"
                    else "API Key (Bearer)"
                )
            },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = { onDetectModels(baseUrlDraft.trim().trimEnd('/'), apiKeyDraft.trim()) },
                enabled = !isLoadingModels && baseUrlDraft.isNotBlank() && (apiKeyDraft.isNotBlank() || hasSavedKey),
                shape = RoundedCornerShape(BurnOsLayout.PillRadius),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.primaryAction,
                    contentColor = p.onPrimaryAction,
                ),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp),
            ) {
                Text(
                    text = if (isLoadingModels) "Detecting models…" else "Detect Models",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        if (!modelsError.isNullOrBlank()) {
            Surface(
                color = p.error.copy(alpha = 0.08f),
                shape = RoundedCornerShape(BurnOsLayout.InnerRadius),
                border = BorderStroke(1.dp, p.error.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = modelsError,
                    color = p.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (detectedModels.isNotEmpty()) {
            GlassCardSurface {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "DETECTED MODELS (${detectedModels.size})",
                        color = p.mutedInk,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    OutlinedTextField(
                        value = modelSearch,
                        onValueChange = { modelSearch = it },
                        placeholder = { Text("Search models…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(filteredModels, key = { it }) { modelId ->
                            val isSelected = modelId == selectedModel
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSelectModel(baseUrlDraft.trim().trimEnd('/'), modelId)
                                    },
                                color = if (isSelected) p.surfaceVariant else p.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) p.primaryAction else p.border,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = modelId,
                                        color = p.ink,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isSelected) {
                                        Text(
                                            text = "Selected",
                                            color = p.success,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (selectedModel.isNotBlank()) {
            Text(
                text = "Current model: $selectedModel",
                color = p.mutedInk,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

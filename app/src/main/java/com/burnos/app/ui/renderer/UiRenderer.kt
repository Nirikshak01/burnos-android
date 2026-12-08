package com.burnos.app.ui.renderer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Abstraction over the OpenUI Lang renderer so the parser + Compose tree
 * implementation can be swapped without touching the workspace or agent layer.
 */
interface UiRenderer {
    @Composable
    fun Render(
        program: String,
        isStreaming: Boolean,
        modifier: Modifier,
        onAction: (UiAction) -> Unit,
    )
}

sealed interface UiAction {
    data class Save(val payload: String? = null) : UiAction
    data class StartTimer(val seconds: Long, val label: String) : UiAction
    data class Toggle(val key: String, val value: Boolean) : UiAction
    data class OpenUrl(val url: String) : UiAction
    data class Refine(val prompt: String) : UiAction
}

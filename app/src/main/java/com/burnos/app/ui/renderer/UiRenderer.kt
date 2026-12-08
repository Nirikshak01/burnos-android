package com.burnos.app.ui.renderer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.burnos.app.ui.openui.MiniAppInteractionBridge
import com.burnos.app.ui.openui.NoOpMiniAppInteractionBridge
import com.burnos.app.ui.openui.NoOpTimerBridge
import com.burnos.app.ui.openui.TimerBridge

/**
 * Abstraction over the OpenUI Lang renderer so the parser + Compose tree
 * implementation can be swapped without touching the workspace or agent layer.
 */
interface UiRenderer {
    @Composable
    fun Render(
        sessionKey: String,
        program: String,
        isStreaming: Boolean,
        savedOpenUiStateJson: String?,
        interactionBridge: MiniAppInteractionBridge = NoOpMiniAppInteractionBridge,
        timerBridge: TimerBridge = NoOpTimerBridge,
        modifier: Modifier = Modifier,
        onAction: (UiAction) -> Unit = {},
        onOpenUiStateUpdate: (String) -> Unit = {},
        onErrorsChanged: (List<String>) -> Unit = {},
    )
}

sealed interface UiAction {
    data class Save(val title: String? = null) : UiAction
    data class StartTimer(val seconds: Long, val label: String) : UiAction
    data class Toggle(val key: String, val value: Boolean) : UiAction
    data class OpenUrl(val url: String) : UiAction
    data class Refine(val prompt: String) : UiAction
}

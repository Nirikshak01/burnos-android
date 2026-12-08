package com.burnos.app.ui.renderer

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.burnos.app.ui.openui.AppLibrary
import com.openui.compose.OpenUIActionEvent
import com.openui.compose.OpenUIView
import com.openui.compose.rememberOpenUIState

class OfficialOpenUiRenderer : UiRenderer {
    @Composable
    override fun Render(
        program: String,
        isStreaming: Boolean,
        modifier: Modifier,
        onAction: (UiAction) -> Unit,
    ) {
        val state = rememberOpenUIState()
        Box(modifier = modifier) {
            OpenUIView(
                program,
                isStreaming,
                AppLibrary,
                state = state,
                onAction = { event ->
                    when (event) {
                        is OpenUIActionEvent.ContinueConversation ->
                            onAction(UiAction.Refine(event.message))
                        is OpenUIActionEvent.OpenUrl ->
                            onAction(UiAction.OpenUrl(event.url))
                        is OpenUIActionEvent.Custom -> Unit
                    }
                },
            )
        }
    }
}

package com.burnos.app.ui.renderer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnos.app.data.llm.SseParser
import com.burnos.app.ui.components.StreamingShimmerSkeleton
import com.burnos.app.ui.openui.AppLibrary
import com.burnos.app.ui.openui.LocalMiniAppInteraction
import com.burnos.app.ui.openui.LocalSafeUrlOpener
import com.burnos.app.ui.openui.LocalTimerBridge
import com.burnos.app.ui.openui.MiniAppInteractionBridge
import com.burnos.app.ui.openui.SaveMiniAppAction
import com.burnos.app.ui.openui.StartTimerAction
import com.burnos.app.ui.openui.TimerBridge
import com.burnos.app.ui.openui.ToggleStateAction
import com.burnos.app.ui.theme.BurnOsLayout
import com.burnos.app.ui.theme.LocalBurnOsPalette
import com.openui.compose.OpenUIActionEvent
import com.openui.compose.OpenUIView
import com.openui.compose.openUIActions
import com.openui.compose.rememberOpenUIState

class OfficialOpenUiRenderer : UiRenderer {
    @Composable
    override fun Render(
        sessionKey: String,
        program: String,
        isStreaming: Boolean,
        savedOpenUiStateJson: String?,
        interactionBridge: MiniAppInteractionBridge,
        timerBridge: TimerBridge,
        modifier: Modifier,
        onAction: (UiAction) -> Unit,
        onOpenUiStateUpdate: (String) -> Unit,
        onErrorsChanged: (List<String>) -> Unit,
    ) {
        val p = LocalBurnOsPalette.current
        val parsed = remember(program) { SseParser.extractOpenUiAndNarrative(program) }

        key(sessionKey) {
            val state = rememberOpenUIState(savedOpenUiStateJson)
            var renderErrors by remember { mutableStateOf<List<String>>(emptyList()) }

            val appActions = remember(onAction) {
                openUIActions {
                    on(SaveMiniAppAction) { act ->
                        onAction(UiAction.Save(act.title))
                    }
                    on(StartTimerAction) { act ->
                        onAction(UiAction.StartTimer(act.durationSeconds, act.label))
                    }
                    on(ToggleStateAction) { act ->
                        onAction(UiAction.Toggle(act.key, act.value))
                    }
                }
            }

            CompositionLocalProvider(
                LocalMiniAppInteraction provides interactionBridge,
                LocalTimerBridge provides timerBridge,
                LocalSafeUrlOpener provides { url -> onAction(UiAction.OpenUrl(url)) },
            ) {
                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            )
                        ),
                    verticalArrangement = Arrangement.spacedBy(BurnOsLayout.SectionSpacing),
                ) {
                    if (isStreaming && parsed.openUiProgram.isBlank() && parsed.narrativePreamble.isBlank()) {
                        StreamingShimmerSkeleton()
                    } else {
                        if (parsed.narrativePreamble.isNotBlank()) {
                            Text(
                                text = parsed.narrativePreamble,
                                color = p.ink,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                            )
                        }

                        if (parsed.openUiProgram.isNotBlank()) {
                            OpenUIView(
                                parsed.openUiProgram,
                                isStreaming,
                                AppLibrary,
                                state = state,
                                actions = appActions,
                                onAction = { event ->
                                    when (event) {
                                        is OpenUIActionEvent.ContinueConversation ->
                                            onAction(UiAction.Refine(event.message))
                                        is OpenUIActionEvent.OpenUrl ->
                                            onAction(UiAction.OpenUrl(event.url))
                                        is OpenUIActionEvent.Custom -> Unit
                                    }
                                },
                                onError = { errors ->
                                    val msgs = errors.map { err ->
                                        "${err.code.wire}${err.component?.let { " ($it)" } ?: ""}: ${err.message}"
                                    }
                                    renderErrors = msgs
                                    onErrorsChanged(msgs)
                                },
                                onStateUpdate = { snapshot ->
                                    onOpenUiStateUpdate(snapshot.toJson())
                                },
                            )
                        }

                        AnimatedVisibility(
                            visible = isStreaming && parsed.openUiProgram.isNotBlank(),
                            enter = fadeIn(tween(200)),
                            exit = fadeOut(tween(180)),
                        ) {
                            StreamingShimmerSkeleton(compact = true)
                        }

                        if (!isStreaming && renderErrors.isNotEmpty() && parsed.openUiProgram.isNotBlank()) {
                            Surface(
                                color = p.surfaceVariant,
                                shape = RoundedCornerShape(BurnOsLayout.InnerRadius),
                                border = BorderStroke(1.dp, p.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Partial render notice",
                                        color = p.warning,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                    renderErrors.take(3).forEach { msg ->
                                        Text(
                                            text = "• $msg",
                                            color = p.mutedInk,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

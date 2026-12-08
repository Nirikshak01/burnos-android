package com.burnos.app.ui.openui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnos.app.ui.components.GlassCardSurface
import com.burnos.app.ui.theme.BurnOsLayout
import com.burnos.app.ui.theme.LocalBurnOsPalette
import com.openui.annotations.OpenUIAction
import com.openui.annotations.OpenUIComponent
import com.openui.annotations.OpenUIModel
import com.openui.annotations.OpenUIName
import com.openui.compose.LocalOpenUIIsStreaming
import com.openui.compose.LocalOpenUITrigger
import com.openui.compose.OpenUIActionPlan
import com.openui.compose.OpenUIChildren
import java.util.Locale

// ---- Enums & Models ----

enum class ButtonStyle { primary, secondary, ghost }
enum class TextTone { body, muted, accent, code }
enum class ChipTone { neutral, accent, success, warning }

/** One editable checklist entry inside a Checklist component. */
@OpenUIModel
data class ChecklistItem(
    val id: String,
    val label: String,
    val done: Boolean = false,
)

/** One numbered step inside a Steps walkthrough. */
@OpenUIModel
data class StepItem(
    val title: String,
    val detail: String,
)

/** One media item inside a PosterCarousel. */
@OpenUIModel
data class PosterItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val score: String,
    val imageUrl: String? = null,
    val synopsis: String,
)

// ---- Custom Allow-Listed Actions ----

/** Save the active mini-app to local storage. */
@OpenUIName("Save")
@OpenUIAction
data class SaveMiniApp(val title: String? = null)

/** Start or resume the Focus Timer with a duration in seconds and label. */
@OpenUIName("StartTimer")
@OpenUIAction
data class StartTimer(val durationSeconds: Long, val label: String)

/** Toggle a named boolean option in mini-app state. */
@OpenUIName("Toggle")
@OpenUIAction
data class ToggleState(val key: String, val value: Boolean)

// ---- Minimal Neutral Surface & Progress Helpers ----

private val LocalInsideCard = compositionLocalOf { false }

@Composable
internal fun MinimalCardSurface(
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    GlassCardSurface(
        modifier = modifier,
        elevated = accent,
        radius = BurnOsLayout.CardRadius,
        onClick = onClick,
        content = content,
    )
}

@Composable
internal fun MinimalProgressTrack(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(p.surfaceVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(p.primaryAction),
        )
    }
}

// ---- Core Components ----

/** Vertical stack of mini-app sections and components. */
@OpenUIComponent
@Composable
fun Stack(
    children: OpenUIChildren,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BurnOsLayout.SectionSpacing),
    ) {
        children.forEach { it.Content() }
    }
}

/** Wrapping horizontal row for chips, badges, weather tags, and action buttons. */
@OptIn(ExperimentalLayoutApi::class)
@OpenUIName("Row")
@OpenUIComponent
@Composable
fun AppRow(
    children: OpenUIChildren,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        children.forEach { it.Content() }
    }
}

/** Clean card container with optional title and subtle tinted variant. */
@OpenUIComponent
@Composable
fun Card(
    children: OpenUIChildren,
    title: String? = null,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    MinimalCardSurface(modifier = modifier, accent = accent) {
        CompositionLocalProvider(LocalInsideCard provides true) {
            Column(
                modifier = Modifier.padding(BurnOsLayout.CardPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        color = p.ink,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
                children.forEach { it.Content() }
            }
        }
    }
}

/** Top header block for a mini-app or major section. badge is a short uppercase pill like "OFFLINE" or "TRAVEL". */
@OpenUIComponent
@Composable
fun Header(
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (!badge.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .background(p.surfaceVariant, RoundedCornerShape(999.dp))
                    .border(1.dp, p.border, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = badge.uppercase(Locale.US),
                    color = p.mutedInk,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                )
            }
        }
        Text(
            text = title,
            color = p.ink,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Medium,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = p.mutedInk,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Rich body or muted text paragraph. tone can be "body", "muted", "accent", or "code". */
@OpenUIName("Text")
@OpenUIComponent
@Composable
fun AppText(
    content: String,
    tone: TextTone = TextTone.body,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val insideCard = LocalInsideCard.current
    when (tone) {
        TextTone.code -> Surface(
            modifier = modifier.fillMaxWidth(),
            color = p.codeBackground,
            shape = RoundedCornerShape(BurnOsLayout.InnerRadius),
        ) {
            Text(
                text = content,
                color = p.codeInk,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                modifier = Modifier.padding(12.dp),
            )
        }
        else -> {
            val color = when (tone) {
                TextTone.body -> p.ink
                TextTone.muted -> p.mutedInk
                TextTone.accent -> p.primaryAction
                TextTone.code -> p.codeInk
            }
            Text(
                text = content,
                color = color,
                style = MaterialTheme.typography.bodyMedium,
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (insideCard) 0.dp else 4.dp),
            )
        }
    }
}

/** Pill status chip, optionally clickable to trigger an action. */
@OpenUIComponent
@Composable
fun Chip(
    label: String,
    tone: ChipTone = ChipTone.neutral,
    action: OpenUIActionPlan? = null,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val trigger = LocalOpenUITrigger.current
    val isStreaming = LocalOpenUIIsStreaming.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && action != null && !isStreaming) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "chip_press",
    )
    val (bg, fg, borderCol) = when (tone) {
        ChipTone.neutral -> Triple(p.glassSurface, p.ink, p.border)
        ChipTone.accent -> Triple(p.surfaceVariant, p.ink, p.border)
        ChipTone.success -> Triple(p.success.copy(alpha = 0.11f), p.success, p.success.copy(alpha = 0.34f))
        ChipTone.warning -> Triple(p.warning.copy(alpha = 0.11f), p.warning, p.warning.copy(alpha = 0.34f))
    }
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 34.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(999.dp))
            .then(
                if (action != null && !isStreaming) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                    ) { trigger(label, action, validateForm = false) }
                } else {
                    Modifier
                }
            ),
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, borderCol),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Action button. style is "primary", "secondary", or "ghost". Pass an action like @ToAssistant(...) or @Save(). */
@OpenUIName("Button")
@OpenUIComponent
@Composable
fun AppButton(
    label: String,
    action: OpenUIActionPlan? = null,
    style: ButtonStyle = ButtonStyle.primary,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val trigger = LocalOpenUITrigger.current
    val isStreaming = LocalOpenUIIsStreaming.current
    val shape = RoundedCornerShape(999.dp)
    val clickHandler = { trigger(label, action, validateForm = false) }

    when (style) {
        ButtonStyle.primary -> Button(
            onClick = clickHandler,
            enabled = !isStreaming,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = p.primaryAction,
                contentColor = p.onPrimaryAction,
            ),
            modifier = modifier.defaultMinSize(minHeight = 46.dp),
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
        ButtonStyle.secondary -> OutlinedButton(
            onClick = clickHandler,
            enabled = !isStreaming,
            shape = shape,
            border = BorderStroke(p.borderWidth, p.border),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = p.surface,
                contentColor = p.ink,
            ),
            modifier = modifier.defaultMinSize(minHeight = 46.dp),
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
        ButtonStyle.ghost -> TextButton(
            onClick = clickHandler,
            enabled = !isStreaming,
            shape = shape,
            colors = ButtonDefaults.textButtonColors(contentColor = p.ink),
            modifier = modifier.defaultMinSize(minHeight = 46.dp),
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

// ---- Persistent Notes & Checklist Components ----

/** Interactive, persistent checklist that saves ticks, edits, and added tasks to local Room storage. */
@OpenUIComponent
@Composable
fun Checklist(
    id: String,
    title: String,
    items: List<ChecklistItem>,
    allowAdd: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val bridge = LocalMiniAppInteraction.current
    val defaultItems = remember(items) {
        items.map { PersistedChecklistItem(id = it.id, label = it.label, done = it.done) }
    }
    val currentItems = bridge.userState.checklists[id] ?: defaultItems
    val doneCount = currentItems.count { it.done }
    var newTaskText by rememberSaveable(id) { mutableStateOf("") }
    var editingItemId by rememberSaveable(id) { mutableStateOf<String?>(null) }
    var editingText by rememberSaveable(id) { mutableStateOf("") }

    MinimalCardSurface(modifier = modifier) {
        CompositionLocalProvider(LocalInsideCard provides true) {
            Column(
                modifier = Modifier.padding(BurnOsLayout.CardPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    color = p.ink,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$doneCount/${currentItems.size}",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            currentItems.forEach { item ->
                val isEditing = editingItemId == item.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = item.done,
                        onCheckedChange = {
                            bridge.toggleChecklistItem(id, item.id, defaultItems)
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = p.primaryAction,
                            uncheckedColor = p.mutedInk,
                            checkmarkColor = p.onPrimaryAction,
                        ),
                    )
                    if (isEditing) {
                        OutlinedTextField(
                            value = editingText,
                            onValueChange = { editingText = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                val trimmed = editingText.trim()
                                if (trimmed.isNotEmpty()) {
                                    bridge.editChecklistItem(id, item.id, trimmed, defaultItems)
                                }
                                editingItemId = null
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Save", color = p.ink, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Text(
                            text = item.label,
                            color = if (item.done) p.mutedInk else p.ink,
                            textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    editingItemId = item.id
                                    editingText = item.label
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                        )
                        TextButton(
                            onClick = { bridge.deleteChecklistItem(id, item.id, defaultItems) },
                            modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp),
                        ) {
                            Text("×", color = p.mutedInk, fontSize = 18.sp)
                        }
                    }
                }
            }

            if (allowAdd) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newTaskText,
                        onValueChange = { newTaskText = it },
                        placeholder = { Text("Add checklist item…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            val trimmed = newTaskText.trim()
                            if (trimmed.isNotEmpty()) {
                                bridge.addChecklistItem(id, trimmed, defaultItems)
                                newTaskText = ""
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.primaryAction,
                            contentColor = p.onPrimaryAction,
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Add", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            }
        }
    }
}

/** Structured study/reference note card that supports inline editing and local persistence. */
@OpenUIComponent
@Composable
fun NoteCard(
    id: String,
    title: String,
    body: String,
    tag: String? = null,
    editable: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val bridge = LocalMiniAppInteraction.current
    val savedNote = bridge.userState.notes[id]
    val displayTitle = savedNote?.title ?: title
    val displayBody = savedNote?.body ?: body

    var isEditing by rememberSaveable(id) { mutableStateOf(false) }
    var draftTitle by rememberSaveable(id) { mutableStateOf(displayTitle) }
    var draftBody by rememberSaveable(id) { mutableStateOf(displayBody) }

    LaunchedEffect(displayTitle, displayBody) {
        if (!isEditing) {
            draftTitle = displayTitle
            draftBody = displayBody
        }
    }

    MinimalCardSurface(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!tag.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .background(p.surfaceVariant, RoundedCornerShape(999.dp))
                            .border(1.dp, p.border, RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = tag,
                            color = p.mutedInk,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (editable) {
                    TextButton(
                        onClick = {
                            if (isEditing) {
                                bridge.saveNoteEdit(
                                    noteId = id,
                                    title = draftTitle.trim().ifEmpty { displayTitle },
                                    body = draftBody,
                                )
                            }
                            isEditing = !isEditing
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text(
                            text = if (isEditing) "Save Note" else "Edit",
                            color = p.ink,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            if (isEditing) {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draftBody,
                    onValueChange = { draftBody = it },
                    label = { Text("Notes") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(
                    text = displayTitle,
                    color = p.ink,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = displayBody,
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 21.sp,
                )
            }
        }
    }
}

// ---- System Focus Timer Component ----

/** Live interactive countdown timer backed by persistent endTimestampMs and Android AlarmManager notifications. */
@OpenUIComponent
@Composable
fun Timer(
    id: String,
    label: String,
    durationSeconds: Long,
    autoStart: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val timerBridge = LocalTimerBridge.current
    val snapshot = timerBridge.snapshot

    LaunchedEffect(id, label, durationSeconds, autoStart) {
        timerBridge.bindTimer(id, label, durationSeconds.coerceAtLeast(1L), autoStart)
    }

    val isThisTimer = snapshot.timerId == id
    val totalMs = (durationSeconds.coerceAtLeast(1L)) * 1000L
    val remainingMs = if (isThisTimer) snapshot.remainingMs else totalMs
    val status = if (isThisTimer) snapshot.status else TimerRunStatus.IDLE
    val progress = ((totalMs - remainingMs).toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)

    val totalSecondsLeft = (remainingMs + 999L) / 1000L
    val hours = totalSecondsLeft / 3600L
    val minutes = (totalSecondsLeft % 3600L) / 60L
    val seconds = totalSecondsLeft % 60L
    val formatted = if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    MinimalCardSurface(modifier = modifier) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    color = p.ink,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                val badgeText = when (status) {
                    TimerRunStatus.RUNNING -> "RUNNING"
                    TimerRunStatus.PAUSED -> "PAUSED"
                    TimerRunStatus.FINISHED -> "DONE"
                    TimerRunStatus.IDLE -> "READY"
                }
                Text(
                    text = badgeText,
                    color = if (status == TimerRunStatus.RUNNING) p.success else p.mutedInk,
                    style = MaterialTheme.typography.labelSmall,
                )
            }

            Text(
                text = formatted,
                color = p.ink,
                fontSize = 44.sp,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                modifier = Modifier.semantics {
                    contentDescription = "Focus timer remaining $formatted"
                },
            )

            MinimalProgressTrack(progress = progress)

            if (!snapshot.notificationPermissionGranted) {
                Surface(
                    color = p.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, p.border),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Enable notifications for background timer alerts.",
                            color = p.mutedInk,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { timerBridge.requestNotificationPermission() },
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                        ) {
                            Text("Enable", color = p.ink, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (snapshot.exactAlarmWarning) {
                Text(
                    text = "Exact alarm permission not granted; using battery-safe fallback alarm.",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        if (status == TimerRunStatus.RUNNING) {
                            timerBridge.pause()
                        } else {
                            timerBridge.startOrResume(id, label, durationSeconds.coerceAtLeast(1L))
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.primaryAction,
                        contentColor = p.onPrimaryAction,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(
                        text = when (status) {
                            TimerRunStatus.RUNNING -> "Pause"
                            TimerRunStatus.PAUSED -> "Resume"
                            TimerRunStatus.FINISHED -> "Restart"
                            TimerRunStatus.IDLE -> "Start"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = { timerBridge.reset(id, label, durationSeconds.coerceAtLeast(1L)) },
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(p.borderWidth, p.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = p.ink),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Reset", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

// ---- Showcase & Discovery Components ----

/** Horizontal swipeable carousel of media posters with tap-to-inspect bottom sheet details. */
@OptIn(ExperimentalMaterial3Api::class)
@OpenUIComponent
@Composable
fun PosterCarousel(
    items: List<PosterItem>,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { items.size })
    var inspectedItem by remember { mutableStateOf<PosterItem?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(end = 36.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val item = items[page]
            MinimalCardSurface(
                onClick = { inspectedItem = item },
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF27272A), Color(0xFF111111)),
                                )
                            )
                            .padding(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.BottomStart),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "★ ${item.score}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                            Text(
                                text = item.title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = item.subtitle,
                        color = p.mutedInk,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        text = item.synopsis,
                        color = p.mutedInk,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Tap for synopsis & details →",
                        color = p.ink,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(items.size) { idx ->
                val selected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (selected) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) p.primaryAction else p.border),
                )
            }
        }
    }

    inspectedItem?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { inspectedItem = null },
            containerColor = p.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = item.title,
                    color = p.ink,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "${item.subtitle} • ★ ${item.score}",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.labelLarge,
                )
                HorizontalDivider(color = p.border)
                Text(
                    text = item.synopsis,
                    color = p.ink,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp,
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** Expandable detail summary sheet/card for deep explanations or metadata. */
@OpenUIComponent
@Composable
fun DetailSheet(
    title: String,
    subtitle: String? = null,
    body: String,
    tag: String? = null,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    var expanded by rememberSaveable(title) { mutableStateOf(false) }

    MinimalCardSurface(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (!tag.isNullOrBlank()) {
                        Text(
                            text = tag.uppercase(Locale.US),
                            color = p.mutedInk,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    Text(
                        text = title,
                        color = p.ink,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = p.mutedInk,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Text(
                    text = if (expanded) "Hide" else "Read",
                    color = p.ink,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Text(
                    text = body,
                    color = p.ink,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

/** Category budget allocation progress bar. Stacked cleanly so labels and amounts never collide. */
@OpenUIComponent
@Composable
fun BudgetBar(
    category: String,
    amount: Double,
    totalBudget: Double,
    currency: String = "₹",
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val insideCard = LocalInsideCard.current
    val safeTotal = totalBudget.coerceAtLeast(1.0)
    val fraction = (amount / safeTotal).toFloat().coerceIn(0f, 1f)
    val pct = (fraction * 100f).toInt()

    val barContent: @Composable (Modifier) -> Unit = { barMod ->
        Column(
            modifier = barMod.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = category,
                color = p.ink,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$currency${amount.toLong()} / $currency${safeTotal.toLong()}",
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = "$pct%",
                    color = p.ink,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                )
            }
            MinimalProgressTrack(progress = fraction)
        }
    }

    if (insideCard) {
        barContent(modifier)
    } else {
        MinimalCardSurface(modifier = modifier) {
            barContent(Modifier.padding(BurnOsLayout.CardPadding))
        }
    }
}

/** Compact weather status pill for travel plans. */
@OpenUIComponent
@Composable
fun WeatherChip(
    location: String,
    tempC: Double,
    condition: String,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    Surface(
        modifier = modifier.defaultMinSize(minHeight = 36.dp),
        color = p.surface,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, p.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${tempC.toInt()}°C",
                color = p.ink,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = "$location • $condition",
                color = p.mutedInk,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** Stay / hotel recommendation card. Marks prices as Estimate when isEstimate is true. */
@OpenUIComponent
@Composable
fun HotelCard(
    name: String,
    neighborhood: String,
    pricePerNight: String,
    rating: String? = null,
    isEstimate: Boolean = true,
    url: String? = null,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val safeOpenUrl = LocalSafeUrlOpener.current
    val insideCard = LocalInsideCard.current

    val rowContent: @Composable (Modifier) -> Unit = { rowMod ->
        Row(
            modifier = rowMod
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = name,
                    color = p.ink,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = neighborhood + (rating?.let { " • ★ $it" } ?: ""),
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (!url.isNullOrBlank() && url.startsWith("https://")) {
                    Text(
                        text = "View listing ↗",
                        color = p.ink,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 32.dp)
                            .clickable { safeOpenUrl(url) }
                            .padding(top = 4.dp),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = pricePerNight,
                    color = p.ink,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (isEstimate) {
                    Text(
                        text = "Estimate",
                        color = p.warning,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }

    if (insideCard) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = p.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(BurnOsLayout.InnerRadius),
            border = BorderStroke(1.dp, p.border),
        ) {
            rowContent(Modifier)
        }
    } else {
        MinimalCardSurface(modifier = modifier) {
            rowContent(Modifier)
        }
    }
}

/** One tab inside Tabs. Put TabItem elements directly inside Tabs([...]). */
@OpenUIComponent
@Composable
fun TabItem(
    title: String,
    children: OpenUIChildren,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        children.forEach { it.Content() }
    }
}

/** Tabbed container holding TabItem children. */
@OpenUIComponent
@Composable
fun Tabs(
    children: OpenUIChildren,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val tabNodes = children.mapNotNull { child ->
        val tab = child.component(TabItemComponent)
        if (tab != null) tab to child else null
    }
    var selectedIndex by rememberSaveable(tabNodes.size) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, (tabNodes.size - 1).coerceAtLeast(0))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tabNodes.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.surfaceVariant, RoundedCornerShape(12.dp))
                    .border(1.dp, p.border, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabNodes.forEachIndexed { index, (tab, _) ->
                    val selected = index == safeIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) p.surface else Color.Transparent)
                            .then(
                                if (selected) Modifier.border(1.dp, p.border, RoundedCornerShape(9.dp))
                                else Modifier
                            )
                            .clickable { selectedIndex = index }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tab.title,
                            color = if (selected) p.ink else p.mutedInk,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            tabNodes[safeIndex].second.Content()
        } else {
            children.forEach { it.Content() }
        }
    }
}

/** Numbered step-by-step sequence. */
@OpenUIComponent
@Composable
fun Steps(
    items: List<StepItem>,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    val insideCard = LocalInsideCard.current
    val stepsContent: @Composable (Modifier) -> Unit = { colMod ->
        Column(
            modifier = colMod.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items.forEachIndexed { index, step ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(p.primaryAction),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${index + 1}",
                            color = p.onPrimaryAction,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = step.title,
                            color = p.ink,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = step.detail,
                            color = p.mutedInk,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }

    if (insideCard) {
        stepsContent(modifier)
    } else {
        MinimalCardSurface(modifier = modifier) {
            stepsContent(Modifier.padding(BurnOsLayout.CardPadding))
        }
    }
}

/** Interactive multiple-choice quiz question with immediate feedback. correctIndex is 0-based. */
@OpenUIComponent
@Composable
fun Quiz(
    question: String,
    options: List<String>,
    correctIndex: Int,
    explanation: String? = null,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    var pickedIndex by rememberSaveable(question) { mutableIntStateOf(-1) }
    val answered = pickedIndex >= 0

    MinimalCardSurface(modifier = modifier) {
        CompositionLocalProvider(LocalInsideCard provides true) {
            Column(
                modifier = Modifier.padding(BurnOsLayout.CardPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            Text(
                text = "QUICK CHECK",
                color = p.mutedInk,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 0.8.sp,
            )
            Text(
                text = question,
                color = p.ink,
                style = MaterialTheme.typography.titleMedium,
            )
            options.forEachIndexed { idx, opt ->
                val isPicked = pickedIndex == idx
                val isCorrect = idx == correctIndex
                val targetBg = when {
                    !answered -> p.surfaceVariant
                    isCorrect -> p.success.copy(alpha = 0.12f)
                    isPicked -> p.error.copy(alpha = 0.12f)
                    else -> p.surfaceVariant
                }
                val targetBorder = when {
                    !answered -> p.border
                    isCorrect -> p.success
                    isPicked -> p.error
                    else -> p.border
                }
                val bg by animateColorAsState(targetValue = targetBg, label = "quiz_bg_$idx")
                val borderCol by animateColorAsState(targetValue = targetBorder, label = "quiz_border_$idx")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { pickedIndex = idx },
                    color = bg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, borderCol),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = opt,
                            color = p.ink,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        if (answered && isCorrect) {
                            Text("✓", color = p.success, style = MaterialTheme.typography.labelLarge)
                        } else if (answered && isPicked) {
                            Text("✕", color = p.error, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            if (answered && !explanation.isNullOrBlank()) {
                Text(
                    text = explanation,
                    color = p.mutedInk,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 18.sp,
                )
            }
            }
        }
    }
}

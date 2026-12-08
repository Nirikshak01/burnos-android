package com.burnos.app.ui.openui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

// ---- Editorial Container Helpers ----

@Composable
internal fun EditorialSurface(
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    content: @Composable () -> Unit,
) {
    val p = LocalBurnOsPalette.current
    val shape = RoundedCornerShape(16.dp)
    val bg = if (accent) p.surfaceVariant else p.surface
    Box(modifier = modifier.fillMaxWidth()) {
        if (p.hardShadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = p.hardShadowOffset, y = p.hardShadowOffset)
                    .background(p.border, shape),
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = bg,
            shape = shape,
            border = BorderStroke(p.borderWidth, p.border),
        ) {
            content()
        }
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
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

/** Tactile editorial card container with optional title and accent background. */
@OpenUIComponent
@Composable
fun Card(
    children: OpenUIChildren,
    title: String? = null,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val p = LocalBurnOsPalette.current
    EditorialSurface(modifier = modifier, accent = accent) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    color = p.ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                )
            }
            children.forEach { it.Content() }
        }
    }
}

/** Top header block for a mini-app or major section. badge is a short uppercase pill like "OFFLINE" or "LIVE". */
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
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (!badge.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .background(p.accent.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                    .border(1.dp, p.accent, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = badge.uppercase(Locale.US),
                    color = p.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
            }
        }
        Text(
            text = title,
            color = p.ink,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.ExtraBold,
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
    when (tone) {
        TextTone.code -> Surface(
            modifier = modifier.fillMaxWidth(),
            color = p.codeBackground,
            shape = RoundedCornerShape(10.dp),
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
                TextTone.accent -> p.accent
                TextTone.code -> p.codeInk
            }
            Text(
                text = content,
                color = color,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 22.sp,
                modifier = modifier.fillMaxWidth(),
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
    val (bg, fg, borderCol) = when (tone) {
        ChipTone.neutral -> Triple(p.surfaceVariant, p.ink, p.border)
        ChipTone.accent -> Triple(p.accent.copy(alpha = 0.14f), p.accent, p.accent)
        ChipTone.success -> Triple(p.success.copy(alpha = 0.14f), p.success, p.success)
        ChipTone.warning -> Triple(p.warning.copy(alpha = 0.14f), p.warning, p.warning)
    }
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(999.dp))
            .then(
                if (action != null && !isStreaming) {
                    Modifier.clickable { trigger(label, action, validateForm = false) }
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
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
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
    val shape = RoundedCornerShape(12.dp)
    val clickHandler = { trigger(label, action, validateForm = false) }

    when (style) {
        ButtonStyle.primary -> Button(
            onClick = clickHandler,
            enabled = !isStreaming,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = p.accent,
                contentColor = p.onAccent,
            ),
            modifier = modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Text(text = label, fontWeight = FontWeight.Bold)
        }
        ButtonStyle.secondary -> OutlinedButton(
            onClick = clickHandler,
            enabled = !isStreaming,
            shape = shape,
            border = BorderStroke(p.borderWidth, p.border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = p.ink),
            modifier = modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Text(text = label, fontWeight = FontWeight.SemiBold)
        }
        ButtonStyle.ghost -> TextButton(
            onClick = clickHandler,
            enabled = !isStreaming,
            shape = shape,
            colors = ButtonDefaults.textButtonColors(contentColor = p.accent),
            modifier = modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Text(text = label, fontWeight = FontWeight.SemiBold)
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

    EditorialSurface(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$doneCount/${currentItems.size}",
                    color = p.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }

            currentItems.forEach { item ->
                val isEditing = editingItemId == item.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = item.done,
                        onCheckedChange = {
                            bridge.toggleChecklistItem(id, item.id, defaultItems)
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = p.accent,
                            uncheckedColor = p.ink,
                            checkmarkColor = p.onAccent,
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
                            Text("Save", color = p.accent, fontWeight = FontWeight.Bold)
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
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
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
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.accent,
                            contentColor = p.onAccent,
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Add", fontWeight = FontWeight.Bold)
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

    EditorialSurface(modifier = modifier) {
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
                            color = p.ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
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
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(
                            text = if (isEditing) "Save Note" else "Edit",
                            color = p.accent,
                            fontWeight = FontWeight.Bold,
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
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = displayBody,
                    color = p.ink.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp,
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

    EditorialSurface(modifier = modifier, accent = true) {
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
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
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
                    color = if (status == TimerRunStatus.RUNNING) p.accent else p.mutedInk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }

            Text(
                text = formatted,
                color = p.ink,
                fontSize = 44.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.semantics {
                    contentDescription = "Focus timer remaining $formatted"
                },
            )

            LinearProgressIndicator(
                progress = { progress },
                color = p.accent,
                trackColor = p.border.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )

            if (!snapshot.notificationPermissionGranted) {
                Surface(
                    color = p.warning.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, p.warning),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Notifications disabled — timer alarm won't alert when backgrounded.",
                            color = p.ink,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { timerBridge.requestNotificationPermission() },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Enable", color = p.accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (snapshot.exactAlarmWarning) {
                Text(
                    text = "Exact alarm permission not granted; using battery-safe fallback alarm.",
                    color = p.mutedInk,
                    fontSize = 12.sp,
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
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.accent,
                        contentColor = p.onAccent,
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
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedButton(
                    onClick = { timerBridge.reset(id, label, durationSeconds.coerceAtLeast(1L)) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(p.borderWidth, p.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = p.ink),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Reset", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ---- Showcase & P1 Components (usable in Showcase + Live generation) ----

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
            EditorialSurface(
                modifier = Modifier.clickable { inspectedItem = item },
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(p.accent.copy(alpha = 0.85f), p.codeBackground),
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
                                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "★ ${item.score}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = item.title,
                                color = Color.White,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = item.subtitle,
                        color = p.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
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
                        .size(if (selected) 10.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) p.accent else p.mutedInk.copy(alpha = 0.35f)),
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
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "${item.subtitle} • ★ ${item.score}",
                    color = p.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
                HorizontalDivider(color = p.border.copy(alpha = 0.25f))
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

    EditorialSurface(modifier = modifier) {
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
                            color = p.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = title,
                        color = p.ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = p.mutedInk,
                            fontSize = 13.sp,
                        )
                    }
                }
                Text(
                    text = if (expanded) "Hide" else "Read",
                    color = p.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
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

/** Category budget allocation progress bar. amount and totalBudget must be in the same currency unit. */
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
    val safeTotal = totalBudget.coerceAtLeast(1.0)
    val fraction = (amount / safeTotal).toFloat().coerceIn(0f, 1f)
    val pct = (fraction * 100f).toInt()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = category,
                color = p.ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Text(
                text = "$currency${amount.toLong()} / $currency${safeTotal.toLong()} ($pct%)",
                color = p.mutedInk,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            color = p.accent,
            trackColor = p.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
        )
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
        modifier = modifier.defaultMinSize(minHeight = 40.dp),
        color = p.surfaceVariant,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, p.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${tempC.toInt()}°C",
                color = p.accent,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
            )
            Text(
                text = "$location • $condition",
                color = p.ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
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

    EditorialSurface(modifier = modifier) {
        Row(
            modifier = Modifier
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
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = neighborhood + (rating?.let { " • ★ $it" } ?: ""),
                    color = p.mutedInk,
                    fontSize = 13.sp,
                )
                if (!url.isNullOrBlank() && url.startsWith("https://")) {
                    Text(
                        text = "View listing ↗",
                        color = p.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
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
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                )
                if (isEstimate) {
                    Text(
                        text = "Estimate",
                        color = p.warning,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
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
                            .background(if (selected) p.accent else Color.Transparent)
                            .clickable { selectedIndex = index }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tab.title,
                            color = if (selected) p.onAccent else p.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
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
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items.forEachIndexed { index, step ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(p.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${index + 1}",
                        color = p.onAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = step.title,
                        color = p.ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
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

    EditorialSurface(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "QUICK CHECK",
                color = p.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            Text(
                text = question,
                color = p.ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            options.forEachIndexed { idx, opt ->
                val isPicked = pickedIndex == idx
                val isCorrect = idx == correctIndex
                val bg = when {
                    !answered -> p.surfaceVariant
                    isCorrect -> p.success.copy(alpha = 0.16f)
                    isPicked -> p.error.copy(alpha = 0.16f)
                    else -> p.surfaceVariant
                }
                val borderCol = when {
                    !answered -> p.border
                    isCorrect -> p.success
                    isPicked -> p.error
                    else -> p.border.copy(alpha = 0.35f)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { pickedIndex = idx },
                    color = bg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.25.dp, borderCol),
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
                            Text("✓", color = p.success, fontWeight = FontWeight.ExtraBold)
                        } else if (answered && isPicked) {
                            Text("✕", color = p.error, fontWeight = FontWeight.ExtraBold)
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

package com.burnos.app.ui.openui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Pure Kotlin Compose bridge between OpenUI components and app persistence / system controllers.
 * Intentionally has zero android.* imports so `openuiExportSpec` succeeds on the JVM.
 */
@Immutable
data class PersistedChecklistItem(
    val id: String,
    val label: String,
    val done: Boolean,
)

@Immutable
data class PersistedNote(
    val id: String,
    val title: String,
    val body: String,
)

@Immutable
data class MiniAppUserState(
    val checklists: Map<String, List<PersistedChecklistItem>> = emptyMap(),
    val notes: Map<String, PersistedNote> = emptyMap(),
    val toggles: Map<String, Boolean> = emptyMap(),
)

interface MiniAppInteractionBridge {
    val userState: MiniAppUserState
    fun toggleChecklistItem(checklistId: String, itemId: String, defaults: List<PersistedChecklistItem>)
    fun editChecklistItem(checklistId: String, itemId: String, newLabel: String, defaults: List<PersistedChecklistItem>)
    fun addChecklistItem(checklistId: String, label: String, defaults: List<PersistedChecklistItem>)
    fun deleteChecklistItem(checklistId: String, itemId: String, defaults: List<PersistedChecklistItem>)
    fun saveNoteEdit(noteId: String, title: String, body: String)
}

object NoOpMiniAppInteractionBridge : MiniAppInteractionBridge {
    override val userState: MiniAppUserState = MiniAppUserState()
    override fun toggleChecklistItem(checklistId: String, itemId: String, defaults: List<PersistedChecklistItem>) = Unit
    override fun editChecklistItem(checklistId: String, itemId: String, newLabel: String, defaults: List<PersistedChecklistItem>) = Unit
    override fun addChecklistItem(checklistId: String, label: String, defaults: List<PersistedChecklistItem>) = Unit
    override fun deleteChecklistItem(checklistId: String, itemId: String, defaults: List<PersistedChecklistItem>) = Unit
    override fun saveNoteEdit(noteId: String, title: String, body: String) = Unit
}

enum class TimerRunStatus { IDLE, RUNNING, PAUSED, FINISHED }

@Immutable
data class TimerSnapshot(
    val timerId: String = "default",
    val label: String = "Focus Session",
    val durationSeconds: Long = 1500L,
    val remainingMs: Long = 1500_000L,
    val status: TimerRunStatus = TimerRunStatus.IDLE,
    val notificationPermissionGranted: Boolean = true,
    val exactAlarmWarning: Boolean = false,
)

interface TimerBridge {
    val snapshot: TimerSnapshot
    fun bindTimer(timerId: String, label: String, durationSeconds: Long, autoStart: Boolean)
    fun startOrResume(timerId: String, label: String, durationSeconds: Long)
    fun pause()
    fun reset(timerId: String, label: String, durationSeconds: Long)
    fun requestNotificationPermission()
}

object NoOpTimerBridge : TimerBridge {
    override val snapshot: TimerSnapshot = TimerSnapshot()
    override fun bindTimer(timerId: String, label: String, durationSeconds: Long, autoStart: Boolean) = Unit
    override fun startOrResume(timerId: String, label: String, durationSeconds: Long) = Unit
    override fun pause() = Unit
    override fun reset(timerId: String, label: String, durationSeconds: Long) = Unit
    override fun requestNotificationPermission() = Unit
}

val LocalMiniAppInteraction = staticCompositionLocalOf<MiniAppInteractionBridge> { NoOpMiniAppInteractionBridge }
val LocalTimerBridge = staticCompositionLocalOf<TimerBridge> { NoOpTimerBridge }
val LocalSafeUrlOpener = staticCompositionLocalOf<(String) -> Unit> { {} }

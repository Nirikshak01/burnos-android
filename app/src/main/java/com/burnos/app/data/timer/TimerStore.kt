package com.burnos.app.data.timer

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.burnos.app.ui.openui.TimerRunStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.timerDataStore: DataStore<Preferences> by preferencesDataStore(name = "burnos_timer")

data class PersistedTimerData(
    val timerId: String = "default",
    val label: String = "Focus Session",
    val durationSeconds: Long = 1500L,
    val endTimestampMs: Long = 0L,
    val remainingWhenPausedMs: Long = 1500_000L,
    val status: TimerRunStatus = TimerRunStatus.IDLE,
    val exactAlarmWarning: Boolean = false,
)

class TimerStore(private val context: Context) {
    private object Keys {
        val TIMER_ID = stringPreferencesKey("timer_id")
        val LABEL = stringPreferencesKey("label")
        val DURATION_SECONDS = longPreferencesKey("duration_seconds")
        val END_TIMESTAMP_MS = longPreferencesKey("end_timestamp_ms")
        val REMAINING_PAUSED_MS = longPreferencesKey("remaining_paused_ms")
        val STATUS = stringPreferencesKey("status")
        val EXACT_ALARM_WARNING = booleanPreferencesKey("exact_alarm_warning")
    }

    val timerFlow: Flow<PersistedTimerData> = context.timerDataStore.data.map { prefs ->
        val durationSec = prefs[Keys.DURATION_SECONDS] ?: 1500L
        val status = prefs[Keys.STATUS]
            ?.let { runCatching { TimerRunStatus.valueOf(it) }.getOrNull() }
            ?: TimerRunStatus.IDLE
        PersistedTimerData(
            timerId = prefs[Keys.TIMER_ID] ?: "default",
            label = prefs[Keys.LABEL] ?: "Focus Session",
            durationSeconds = durationSec,
            endTimestampMs = prefs[Keys.END_TIMESTAMP_MS] ?: 0L,
            remainingWhenPausedMs = prefs[Keys.REMAINING_PAUSED_MS] ?: (durationSec * 1000L),
            status = status,
            exactAlarmWarning = prefs[Keys.EXACT_ALARM_WARNING] ?: false,
        )
    }

    suspend fun save(data: PersistedTimerData) {
        context.timerDataStore.edit { prefs ->
            prefs[Keys.TIMER_ID] = data.timerId
            prefs[Keys.LABEL] = data.label
            prefs[Keys.DURATION_SECONDS] = data.durationSeconds
            prefs[Keys.END_TIMESTAMP_MS] = data.endTimestampMs
            prefs[Keys.REMAINING_PAUSED_MS] = data.remainingWhenPausedMs
            prefs[Keys.STATUS] = data.status.name
            prefs[Keys.EXACT_ALARM_WARNING] = data.exactAlarmWarning
        }
    }

    suspend fun markFinished(timerId: String) {
        context.timerDataStore.edit { prefs ->
            if (prefs[Keys.TIMER_ID] == timerId || prefs[Keys.TIMER_ID] == null) {
                prefs[Keys.STATUS] = TimerRunStatus.FINISHED.name
                prefs[Keys.END_TIMESTAMP_MS] = 0L
                prefs[Keys.REMAINING_PAUSED_MS] = 0L
            }
        }
    }
}

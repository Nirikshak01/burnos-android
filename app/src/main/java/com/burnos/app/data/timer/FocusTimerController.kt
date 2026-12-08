package com.burnos.app.data.timer

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.burnos.app.ui.openui.TimerBridge
import com.burnos.app.ui.openui.TimerRunStatus
import com.burnos.app.ui.openui.TimerSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FocusTimerController(
    private val context: Context,
    private val scope: CoroutineScope,
) : TimerBridge {
    private val store = TimerStore(context.applicationContext)
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val _snapshotFlow = MutableStateFlow(
        TimerSnapshot(notificationPermissionGranted = hasNotificationPermission())
    )
    val snapshotFlow: StateFlow<TimerSnapshot> = _snapshotFlow.asStateFlow()

    override val snapshot: TimerSnapshot
        get() = _snapshotFlow.value

    private var onRequestNotificationPermission: (() -> Unit)? = null
    private var tickerJob: Job? = null
    private var currentData: PersistedTimerData = PersistedTimerData()

    init {
        scope.launch {
            store.timerFlow.collect { data ->
                currentData = data
                emitSnapshot(data)
                if (data.status == TimerRunStatus.RUNNING) {
                    ensureTickerRunning()
                } else {
                    tickerJob?.cancel()
                    tickerJob = null
                }
            }
        }
    }

    fun attachPermissionRequester(requester: () -> Unit) {
        onRequestNotificationPermission = requester
    }

    fun refreshPermissions() {
        emitSnapshot(currentData)
    }

    override fun requestNotificationPermission() {
        onRequestNotificationPermission?.invoke()
    }

    override fun bindTimer(timerId: String, label: String, durationSeconds: Long, autoStart: Boolean) {
        scope.launch {
            val latest = store.timerFlow.first()
            // Preserve an already-running or paused timer for the same ID across rotation/recreation.
            if (latest.timerId == timerId && latest.status != TimerRunStatus.IDLE) {
                return@launch
            }
            if (latest.status == TimerRunStatus.RUNNING && latest.timerId != timerId) {
                return@launch
            }
            if (autoStart) {
                startInternal(timerId, label, durationSeconds * 1000L, durationSeconds)
            } else {
                store.save(
                    PersistedTimerData(
                        timerId = timerId,
                        label = label,
                        durationSeconds = durationSeconds,
                        endTimestampMs = 0L,
                        remainingWhenPausedMs = durationSeconds * 1000L,
                        status = TimerRunStatus.IDLE,
                        exactAlarmWarning = false,
                    )
                )
            }
        }
    }

    override fun startOrResume(timerId: String, label: String, durationSeconds: Long) {
        if (!hasNotificationPermission()) {
            onRequestNotificationPermission?.invoke()
        }
        scope.launch {
            val latest = store.timerFlow.first()
            val remainingMs = if (latest.timerId == timerId && latest.status == TimerRunStatus.PAUSED && latest.remainingWhenPausedMs > 0L) {
                latest.remainingWhenPausedMs
            } else {
                durationSeconds * 1000L
            }
            startInternal(timerId, label, remainingMs, durationSeconds)
        }
    }

    override fun pause() {
        scope.launch {
            val latest = store.timerFlow.first()
            if (latest.status != TimerRunStatus.RUNNING) return@launch
            cancelAlarm(latest.timerId, latest.label)
            val remaining = (latest.endTimestampMs - System.currentTimeMillis()).coerceAtLeast(0L)
            store.save(
                latest.copy(
                    endTimestampMs = 0L,
                    remainingWhenPausedMs = remaining,
                    status = if (remaining == 0L) TimerRunStatus.FINISHED else TimerRunStatus.PAUSED,
                )
            )
        }
    }

    override fun reset(timerId: String, label: String, durationSeconds: Long) {
        scope.launch {
            cancelAlarm(timerId, label)
            store.save(
                PersistedTimerData(
                    timerId = timerId,
                    label = label,
                    durationSeconds = durationSeconds,
                    endTimestampMs = 0L,
                    remainingWhenPausedMs = durationSeconds * 1000L,
                    status = TimerRunStatus.IDLE,
                    exactAlarmWarning = false,
                )
            )
        }
    }

    private suspend fun startInternal(
        timerId: String,
        label: String,
        remainingMs: Long,
        durationSeconds: Long,
    ) {
        val endTimestampMs = System.currentTimeMillis() + remainingMs.coerceAtLeast(1000L)
        val exactWarning = scheduleAlarm(timerId, label, endTimestampMs)
        store.save(
            PersistedTimerData(
                timerId = timerId,
                label = label,
                durationSeconds = durationSeconds,
                endTimestampMs = endTimestampMs,
                remainingWhenPausedMs = remainingMs,
                status = TimerRunStatus.RUNNING,
                exactAlarmWarning = exactWarning,
            )
        )
    }

    private fun scheduleAlarm(timerId: String, label: String, triggerAtMs: Long): Boolean {
        val pendingIntent = buildAlarmPendingIntent(timerId, label)
        alarmManager.cancel(pendingIntent)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        return if (canExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                false
            }.getOrElse {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                true
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            true
        }
    }

    private fun cancelAlarm(timerId: String, label: String) {
        alarmManager.cancel(buildAlarmPendingIntent(timerId, label))
    }

    private fun buildAlarmPendingIntent(timerId: String, label: String): PendingIntent {
        val intent = Intent(context.applicationContext, TimerAlarmReceiver::class.java).apply {
            putExtra(TimerAlarmReceiver.EXTRA_TIMER_ID, timerId)
            putExtra(TimerAlarmReceiver.EXTRA_LABEL, label)
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun ensureTickerRunning() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch(Dispatchers.Main.immediate) {
            while (currentData.status == TimerRunStatus.RUNNING) {
                val remaining = (currentData.endTimestampMs - System.currentTimeMillis()).coerceAtLeast(0L)
                emitSnapshot(currentData)
                if (remaining == 0L) {
                    store.markFinished(currentData.timerId)
                    break
                }
                delay(250L)
            }
        }
    }

    private fun emitSnapshot(data: PersistedTimerData) {
        val remaining = when (data.status) {
            TimerRunStatus.RUNNING -> (data.endTimestampMs - System.currentTimeMillis()).coerceAtLeast(0L)
            TimerRunStatus.PAUSED -> data.remainingWhenPausedMs
            TimerRunStatus.IDLE -> data.durationSeconds * 1000L
            TimerRunStatus.FINISHED -> 0L
        }
        _snapshotFlow.value = TimerSnapshot(
            timerId = data.timerId,
            label = data.label,
            durationSeconds = data.durationSeconds,
            remainingMs = remaining,
            status = data.status,
            notificationPermissionGranted = hasNotificationPermission(),
            exactAlarmWarning = data.exactAlarmWarning,
        )
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context.applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}

package com.burnos.app.data.schedule

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.burnos.app.R
import com.burnos.app.data.db.ScheduleEventEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class ScheduleReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: return Result.success()
        val timeLabel = inputData.getString(KEY_TIME).orEmpty()
        val eventId = inputData.getString(KEY_EVENT_ID) ?: "event"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "BurnOS Schedule Reminders",
            NotificationManager.IMPORTANCE_HIGH,
        )
        nm.createNotificationChannel(channel)

        val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_schedule)
            .setContentTitle(title)
            .setContentText(if (timeLabel.isNotBlank()) "Scheduled at $timeLabel" else "Upcoming event reminder")
            .setAutoCancel(true)
            .build()

        nm.notify(eventId.hashCode(), notif)
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "burnos_schedule_reminders"
        const val KEY_EVENT_ID = "event_id"
        const val KEY_TITLE = "title"
        const val KEY_TIME = "time"
    }
}

class ScheduleReminderScheduler(private val context: Context) {
    fun scheduleReminder(event: ScheduleEventEntity) {
        val delayMs = computeDelayMs(event.dateIso, event.timeHm, event.reminderMinutesBefore)
        val uniqueName = "schedule_reminder_${event.id}"
        val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return

        if (delayMs == null || delayMs <= 0L) {
            wm.cancelUniqueWork(uniqueName)
            return
        }

        val request = OneTimeWorkRequestBuilder<ScheduleReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    ScheduleReminderWorker.KEY_EVENT_ID to event.id,
                    ScheduleReminderWorker.KEY_TITLE to event.title,
                    ScheduleReminderWorker.KEY_TIME to event.timeHm,
                )
            )
            .build()

        wm.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelReminder(eventId: String) {
        runCatching {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork("schedule_reminder_$eventId")
        }
    }

    companion object {
        fun computeDelayMs(
            dateIso: String,
            timeHm: String,
            reminderMinutesBefore: Int,
            nowMs: Long = System.currentTimeMillis(),
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): Long? {
            if (reminderMinutesBefore < 0) return null
            val date = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return null
            val time = runCatching { LocalTime.parse(timeHm) }.getOrNull() ?: return null
            val triggerAt = LocalDateTime.of(date, time)
                .minusMinutes(reminderMinutesBefore.toLong())
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
            return (triggerAt - nowMs).takeIf { it > 0L }
        }
    }
}

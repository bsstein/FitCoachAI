package kz.zkatu.fitcoachai.data.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class WorkoutReminderWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        createChannel()
        val title = inputData.getString(KEY_PROGRAM_TITLE).orEmpty().ifBlank { "тренировки" }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Пора на тренировку")
            .setContentText("Сегодня по плану: $title")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(inputData.getInt(KEY_NOTIFICATION_ID, 0), notification)
        return Result.success()
    }

    private fun createChannel() {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Напоминания о тренировках", NotificationManager.IMPORTANCE_DEFAULT))
    }

    companion object {
        const val CHANNEL_ID = "workout_reminders"
        const val KEY_PROGRAM_TITLE = "program_title"
        const val KEY_NOTIFICATION_ID = "notification_id"
    }
}

object WorkoutReminderScheduler {
    fun schedule(context: Context, programId: Long, programTitle: String, days: Set<DayOfWeek>, hour: Int = 18, minute: Int = 0) {
        val manager = WorkManager.getInstance(context)
        cancel(context, programId)
        days.forEach { day ->
            val data = Data.Builder().putString(WorkoutReminderWorker.KEY_PROGRAM_TITLE, programTitle)
                .putInt(WorkoutReminderWorker.KEY_NOTIFICATION_ID, (programId * 10 + day.value).toInt()).build()
            val request = PeriodicWorkRequestBuilder<WorkoutReminderWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(delayUntil(day, hour, minute), TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build()
            manager.enqueueUniquePeriodicWork(workName(programId, day), ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }

    fun cancel(context: Context, programId: Long) = DayOfWeek.entries.forEach { WorkManager.getInstance(context).cancelUniqueWork(workName(programId, it)) }

    private fun delayUntil(day: DayOfWeek, hour: Int, minute: Int): Long {
        val now = ZonedDateTime.now()
        var next = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        while (next.dayOfWeek != day || !next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next).toMillis()
    }

    private fun workName(programId: Long, day: DayOfWeek) = "workout_reminder_${programId}_${day.value}"
}

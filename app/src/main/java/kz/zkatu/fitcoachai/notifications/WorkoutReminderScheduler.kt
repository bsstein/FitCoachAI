package kz.zkatu.fitcoachai.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kz.zkatu.fitcoachai.MainActivity
import kz.zkatu.fitcoachai.R
import kz.zkatu.fitcoachai.FitCoachApplication
import kz.zkatu.fitcoachai.data.preferences.ActiveProgramStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

class WorkoutReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val channel = "workout_reminders"
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(channel, "Напоминания о тренировках", NotificationManager.IMPORTANCE_DEFAULT))
        val intent = Intent(applicationContext, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }
        val pending = PendingIntent.getActivity(applicationContext, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(R.mipmap.ic_launcher).setContentTitle("Время тренировки — FitCoach AI")
            .setContentText("Запланирована тренировка по расписанию. Не забудьте разминку!")
            .setContentIntent(pending).setAutoCancel(true).build()
        return try { NotificationManagerCompat.from(applicationContext).notify(1001, notification); Result.success() } catch (_: SecurityException) { Result.success() }
    }
}

object WorkoutReminderScheduler {
    private const val UNIQUE_WORK = "fitcoach_workout_reminder"
    fun scheduleWeeklyReminders(context: Context, enabled: Boolean, days: Set<Int>, hour: Int, minute: Int) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled || days.isEmpty()) { workManager.cancelUniqueWork(UNIQUE_WORK); return }
        val now = Calendar.getInstance(); val next = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0); if (before(now)) add(Calendar.DAY_OF_YEAR, 1) }
        val delay = (next.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
        val request = PeriodicWorkRequestBuilder<WorkoutReminderWorker>(24, TimeUnit.HOURS).setInitialDelay(delay, TimeUnit.MILLISECONDS).build()
        workManager.enqueueUniquePeriodicWork(UNIQUE_WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
    fun sendTestNotification(context: Context) { WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<WorkoutReminderWorker>().build()) }
    /** Keeps the existing program's reminderDays field aligned without changing the Room schema. */
    fun syncActiveProgramDays(context: Context, days: Set<Int>) {
        CoroutineScope(Dispatchers.IO).launch {
            val app = context.applicationContext as? FitCoachApplication ?: return@launch
            val id = ActiveProgramStore(context.applicationContext).selection.first().programId
            if (id > 0) app.database.workoutProgramDao().getById(id)?.let { program ->
                app.database.workoutProgramDao().update(program.copy(reminderDays = days.sorted().joinToString(",")))
            }
        }
    }
}

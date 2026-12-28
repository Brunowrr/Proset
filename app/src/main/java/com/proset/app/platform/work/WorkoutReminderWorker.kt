package com.proset.app.platform.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import com.proset.app.ProSetApplication
import com.proset.app.platform.notify.NotificationHelper
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/** Aviso no dia de treino, fim da tarde. */
class WorkoutReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? ProSetApplication
            ?: ProSetApplication.instance
            ?: return Result.success()
        val prefs = app.container.preferences
        if (!prefs.workoutReminderEnabled()) return Result.success()
        val config = prefs.currentConfig() ?: return Result.success()
        val today = LocalDate.now()
        if (today.dayOfWeek !in config.trainingDays) return Result.success()
        val day = app.container.workoutRepository.dayOn(today)
        if (day?.completed == true) return Result.success()
        val title = day?.let { "Treino ${it.letter} · ${it.title}" } ?: "Treino de hoje"
        NotificationHelper.notifyNow(
            context = applicationContext,
            id = NotificationHelper.ID_WORKOUT,
            channel = NotificationHelper.CHANNEL_WORKOUT,
            title = "Hora de treinar",
            body = "$title. Abre o ProSet e começa.",
            open = NotificationHelper.OPEN_TODAY
        )
        return Result.success()
    }

    companion object {
        const val UNIQUE = "proset_workout_reminder"
        private val PING = LocalTime.of(17, 30)

        fun schedule(context: Context, at: LocalTime = PING) {
            val ping = LocalTime.of(at.hour.coerceIn(5, 22), if (at.minute >= 30) 30 else 0)
            val request = PeriodicWorkRequestBuilder<WorkoutReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delayUntilNextPing(ping).toMillis(), TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE)
            NotificationHelper.cancel(context, NotificationHelper.ID_WORKOUT)
        }

        private fun delayUntilNextPing(ping: LocalTime): Duration {
            val now = LocalDateTime.now()
            var next = now.toLocalDate().atTime(ping)
            if (!now.toLocalTime().isBefore(ping)) next = next.plusDays(1)
            return Duration.between(now, next)
        }
    }
}

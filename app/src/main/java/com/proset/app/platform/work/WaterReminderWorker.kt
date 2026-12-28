package com.proset.app.platform.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import com.proset.app.ProSetApplication
import com.proset.app.domain.nutrition.WaterGoal
import com.proset.app.platform.notify.NotificationHelper
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Lembrete periódico de água. Só dispara de dia e se a meta ainda não fechou.
 */
class WaterReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? ProSetApplication
            ?: ProSetApplication.instance
            ?: return Result.success()
        val prefs = app.container.preferences
        if (!prefs.waterReminderEnabled()) return Result.success()
        val hour = LocalTime.now().hour
        if (hour < DAY_START || hour >= DAY_END) return Result.success()
        val config = prefs.currentConfig()
        val training = config != null && LocalDate.now().dayOfWeek in config.trainingDays
        val goal = WaterGoal.milliliters(config?.weightKg ?: 75f, training)
        val now = prefs.waterMlToday()
        if (now >= goal) return Result.success()
        val glass = prefs.currentWaterGlass()
        NotificationHelper.notifyNow(
            context = applicationContext,
            id = NotificationHelper.ID_WATER,
            channel = NotificationHelper.CHANNEL_WATER,
            title = "Hora de beber água",
            body = "Você está em $now ml de $goal ml. Um toque soma $glass ml.",
            open = NotificationHelper.OPEN_NUTRITION,
            actions = listOf(NotificationHelper.waterAddAction(applicationContext, glass))
        )
        return Result.success()
    }

    companion object {
        const val UNIQUE = "proset_water_reminder"
        const val INTERVAL_HOURS = 2L
        private const val DAY_START = 8
        private const val DAY_END = 22

        fun schedule(context: Context, intervalHours: Long = INTERVAL_HOURS) {
            val request = PeriodicWorkRequestBuilder<WaterReminderWorker>(
                intervalHours.coerceAtLeast(1),
                TimeUnit.HOURS
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE)
            NotificationHelper.cancel(context, NotificationHelper.ID_WATER)
        }
    }
}

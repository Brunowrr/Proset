package com.proset.app.platform.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import com.proset.app.ProSetApplication
import com.proset.app.platform.notify.RestTimerNotification
import java.util.concurrent.TimeUnit

/** Dispara o alerta de descanso quando o timer acaba com o app em segundo plano. */
class RestTimerWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? ProSetApplication
            ?: ProSetApplication.instance
            ?: return Result.success()
        if (!app.container.preferences.restAlertEnabled()) return Result.success()
        RestTimerNotification.alertFinished(applicationContext)
        return Result.success()
    }

    companion object {
        const val UNIQUE = "proset_rest_timer"

        fun schedule(context: Context, delaySeconds: Int) {
            val request = OneTimeWorkRequestBuilder<RestTimerWorker>()
                .setInitialDelay(delaySeconds.coerceAtLeast(1).toLong(), TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE)
        }
    }
}

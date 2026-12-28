package com.proset.app.platform.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.proset.app.platform.notify.NotificationHelper

/** Disparo único agendado por [NotificationHelper.notifyLater]. */
class DeferredNotifyWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getInt(KEY_ID, -1)
        val channel = inputData.getString(KEY_CHANNEL) ?: return Result.success()
        val title = inputData.getString(KEY_TITLE).orEmpty()
        val body = inputData.getString(KEY_BODY).orEmpty()
        val open = inputData.getString(KEY_OPEN) ?: NotificationHelper.OPEN_TODAY
        if (id < 0 || title.isBlank()) return Result.success()
        NotificationHelper.notifyNow(
            context = applicationContext,
            id = id,
            channel = channel,
            title = title,
            body = body,
            open = open
        )
        return Result.success()
    }

    companion object {
        const val KEY_ID = "id"
        const val KEY_CHANNEL = "channel"
        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
        const val KEY_OPEN = "open"
    }
}

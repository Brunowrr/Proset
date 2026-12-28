package com.proset.app.platform.notify

import android.content.Context
import androidx.core.app.NotificationCompat

/**
 * Descanso entre séries: notificação persistente enquanto conta,
 * heads-up quando o timer acaba — mesmo com o app em segundo plano.
 */
object RestTimerNotification {

    fun showRunning(context: Context, seconds: Int) {
        NotificationHelper.notifyNow(
            context = context,
            id = NotificationHelper.ID_REST_RUNNING,
            channel = NotificationHelper.CHANNEL_REST,
            title = "Descanso",
            body = "Eu conto os ${seconds}s. Não precisa olhar a tela.",
            open = NotificationHelper.OPEN_TODAY,
            ongoing = true,
            autoCancel = false,
            category = NotificationCompat.CATEGORY_PROGRESS
        )
    }

    fun alertFinished(context: Context, nextHint: String? = null) {
        NotificationHelper.cancel(context, NotificationHelper.ID_REST_RUNNING)
        val body = nextHint?.takeIf { it.isNotBlank() }
            ?: "Próxima série. Volta ao ProSet."
        NotificationHelper.notifyNow(
            context = context,
            id = NotificationHelper.ID_REST_DONE,
            channel = NotificationHelper.CHANNEL_REST,
            title = "Descanso acabou",
            body = body,
            open = NotificationHelper.OPEN_TODAY,
            ongoing = false,
            autoCancel = true,
            category = NotificationCompat.CATEGORY_ALARM
        )
    }

    fun dismiss(context: Context) {
        NotificationHelper.cancel(context, NotificationHelper.ID_REST_RUNNING)
        NotificationHelper.cancel(context, NotificationHelper.ID_REST_DONE)
    }
}

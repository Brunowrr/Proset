package com.proset.app.platform.notify

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.proset.app.MainActivity
import com.proset.app.R
import com.proset.app.platform.work.DeferredNotifyWorker
import com.proset.app.domain.nutrition.WaterGoal
import java.util.concurrent.TimeUnit

/**
 * Canais e disparo de notificações locais. Sem nuvem.
 */
object NotificationHelper {

    const val CHANNEL_WORKOUT = "proset_workout"
    const val CHANNEL_WATER = "proset_water"
    const val CHANNEL_REST = "proset_rest"

    const val ID_WATER = 1001
    const val ID_WORKOUT = 1002
    const val ID_REST_RUNNING = 1003
    const val ID_REST_DONE = 1004

    const val EXTRA_OPEN = "proset_open"
    const val OPEN_TODAY = "today"
    const val OPEN_NUTRITION = "nutrition"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_WORKOUT,
                "Lembrete de treino",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Aviso no dia de treinar."
                enableVibration(true)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_WATER,
                "Lembrete de água",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Lembrete para beber água durante o dia."
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REST,
                "Descanso entre séries",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerta quando o timer de descanso acaba."
                enableVibration(true)
            }
        )
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun notifyNow(
        context: Context,
        id: Int,
        channel: String,
        title: String,
        body: String,
        open: String = OPEN_TODAY,
        ongoing: Boolean = false,
        autoCancel: Boolean = true,
        category: String = NotificationCompat.CATEGORY_REMINDER,
        actions: List<NotificationCompat.Action> = emptyList()
    ) {
        ensureChannels(context)
        if (!canPost(context)) return
        val notification = build(
            context = context,
            channel = channel,
            title = title,
            body = body,
            open = open,
            ongoing = ongoing,
            autoCancel = autoCancel,
            category = category,
            actions = actions
        )
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }

    /** Agenda um disparo único daqui a [delaySeconds]. */
    fun notifyLater(
        context: Context,
        delaySeconds: Int,
        id: Int,
        channel: String,
        title: String,
        body: String,
        open: String = OPEN_TODAY
    ) {
        val data = Data.Builder()
            .putInt(DeferredNotifyWorker.KEY_ID, id)
            .putString(DeferredNotifyWorker.KEY_CHANNEL, channel)
            .putString(DeferredNotifyWorker.KEY_TITLE, title)
            .putString(DeferredNotifyWorker.KEY_BODY, body)
            .putString(DeferredNotifyWorker.KEY_OPEN, open)
            .build()
        val request = OneTimeWorkRequestBuilder<DeferredNotifyWorker>()
            .setInitialDelay(delaySeconds.coerceAtLeast(1).toLong(), TimeUnit.SECONDS)
            .setInputData(data)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "proset_deferred_$id",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context, id: Int) {
        NotificationManagerCompat.from(context).cancel(id)
        WorkManager.getInstance(context).cancelUniqueWork("proset_deferred_$id")
    }

    fun build(
        context: Context,
        channel: String,
        title: String,
        body: String,
        open: String,
        ongoing: Boolean,
        autoCancel: Boolean,
        category: String,
        actions: List<NotificationCompat.Action>
    ): Notification {
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp(context, open))
            .setAutoCancel(autoCancel)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(ongoing)
            .setCategory(category)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(0xFFC8F542.toInt())
        if (channel == CHANNEL_REST && !ongoing) {
            builder.priority = NotificationCompat.PRIORITY_HIGH
        }
        actions.forEach { builder.addAction(it) }
        return builder.build()
    }

    fun openApp(context: Context, open: String, requestCode: Int = open.hashCode()): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN, open)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun waterAddAction(context: Context, ml: Int = WaterGoal.GLASS_ML): NotificationCompat.Action {
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_ADD_WATER
        }
        val pending = PendingIntent.getBroadcast(
            context,
            44,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Action.Builder(
            R.drawable.ic_stat_notify,
            "+ $ml ml",
            pending
        ).build()
    }
}

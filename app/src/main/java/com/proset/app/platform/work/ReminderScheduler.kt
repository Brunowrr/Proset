package com.proset.app.platform.work

import android.content.Context
import com.proset.app.ProSetApplication
import com.proset.app.platform.notify.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Liga ou cancela workers conforme as preferências gravadas. */
object ReminderScheduler {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun sync(context: Context) {
        val app = context.applicationContext
        NotificationHelper.ensureChannels(app)
        scope.launch {
            val prefs = (app as? ProSetApplication)?.container?.preferences
                ?: ProSetApplication.instance?.container?.preferences
                ?: return@launch
            if (prefs.waterReminderEnabled()) WaterReminderWorker.schedule(app)
            else WaterReminderWorker.cancel(app)
            if (prefs.workoutReminderEnabled()) WorkoutReminderWorker.schedule(app, prefs.workoutRemindTime())
            else WorkoutReminderWorker.cancel(app)
        }
    }

    fun cancelAll(context: Context) {
        WaterReminderWorker.cancel(context)
        WorkoutReminderWorker.cancel(context)
        RestTimerWorker.cancel(context)
    }
}

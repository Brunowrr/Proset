package com.proset.app.platform.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.proset.app.ProSetApplication
import com.proset.app.widget.WidgetBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_ADD_WATER) return
        val pending = goAsync()
        scope.launch {
            runCatching {
                val app = context.applicationContext as? ProSetApplication
                    ?: ProSetApplication.instance
                app?.container?.preferences?.addWaterGlass()
                WidgetBridge.refresh()
                NotificationHelper.cancel(context, NotificationHelper.ID_WATER)
            }
            pending.finish()
        }
    }

    companion object {
        const val ACTION_ADD_WATER = "com.proset.app.action.ADD_WATER"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

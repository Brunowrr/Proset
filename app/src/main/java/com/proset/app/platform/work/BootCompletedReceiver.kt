package com.proset.app.platform.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Religa lembretes de treino e água depois de reiniciar o celular. */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        ReminderScheduler.sync(context)
    }
}

package com.gokula.health.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gokula.health.GokulaApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Alarms are erased when the phone restarts, so we create them again from the database. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as GokulaApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.repository.rescheduleAllReminders()
            } finally {
                pendingResult.finish()
            }
        }
    }
}

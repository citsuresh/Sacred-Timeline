package com.suresh.sacredtimeline.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.suresh.sacredtimeline.data.RemindersRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            Log.d("BootReceiver", "Device rebooted. Rescheduling all enabled reminders.")
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val remindersRepo = RemindersRepository(appContext)
                    val enabledReminders = remindersRepo.getAllReminders().filter { it.isEnabled }
                    enabledReminders.forEach { reminder ->
                        ReminderWorker.scheduleReminder(appContext, reminder)
                    }
                    Log.d("BootReceiver", "Successfully rescheduled ${enabledReminders.size} reminders after reboot.")
                } catch (e: Exception) {
                    e.printStackTrace()
                    Log.e("BootReceiver", "Error rescheduling reminders after reboot", e)
                }
            }
        }
    }
}

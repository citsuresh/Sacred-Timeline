package com.suresh.sacredtimeline.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import com.suresh.sacredtimeline.MainActivity
import com.suresh.sacredtimeline.data.RemindersRepository
import com.suresh.sacredtimeline.model.Reminder
import com.suresh.sacredtimeline.model.ReminderType
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class ReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val KEY_REMINDER_ID = "key_reminder_id"
        const val KEY_EVENT_TITLE = "key_event_title"
        const val KEY_EVENT_CATEGORY = "key_event_category"
        const val KEY_EVENT_DATE = "key_event_date"
        const val KEY_TIME_DISPLAY = "key_time_display"
        const val KEY_REMINDER_TYPE = "key_reminder_type"

        fun scheduleReminder(context: Context, reminder: Reminder) {
            var targetReminder = reminder
            var triggerMillis = targetReminder.triggerTime.toEpochMilli()
            var delayMillis = triggerMillis - System.currentTimeMillis()
            if (delayMillis <= 0) {
                if (targetReminder.isRecurring) {
                    val today = LocalDate.now()
                    val nextDate = when (targetReminder.eventCategory.uppercase()) {
                        "TAMIL_FESTIVAL" -> {
                            if (targetReminder.eventTitle.contains("1st of Every Tamil Month")) {
                                var found = today.plusDays(1)
                                for (i in 0..35) {
                                    val testDate = today.plusDays(1 + i.toLong())
                                    try {
                                        if (com.suresh.sacredtimeline.logic.TamilCalendarUtils.getTamilDate(testDate).day == 1) {
                                            found = testDate
                                            break
                                        }
                                    } catch (_: Exception) {}
                                }
                                found
                            } else {
                                today.plusYears(1)
                            }
                        }
                        "CUSTOM" -> {
                            today.plusYears(1)
                        }
                        "TITHI" -> {
                            var foundDate = today.plusDays(1)
                            for (i in 1..40) {
                                val testDate = today.plusDays(i.toLong())
                                try {
                                    val lunarInfo = com.suresh.sacredtimeline.logic.LunarCalendarUtils.getLunarDayInfo(testDate)
                                    if (lunarInfo.tithis.any { context.getString(it.resId).equals(targetReminder.eventTitle, ignoreCase = true) || targetReminder.eventTitle.contains(context.getString(it.resId), ignoreCase = true) }) {
                                        foundDate = testDate
                                        break
                                    }
                                } catch (_: Exception) {}
                            }
                            foundDate
                        }
                        "NAKSHATRA" -> {
                            var foundDate = today.plusDays(1)
                            for (i in 1..35) {
                                val testDate = today.plusDays(i.toLong())
                                try {
                                    val lunarInfo = com.suresh.sacredtimeline.logic.LunarCalendarUtils.getLunarDayInfo(testDate)
                                    if (lunarInfo.nakshatras.any { context.getString(it.resId).equals(targetReminder.eventTitle, ignoreCase = true) || targetReminder.eventTitle.contains(context.getString(it.resId), ignoreCase = true) }) {
                                        foundDate = testDate
                                        break
                                    }
                                } catch (_: Exception) {}
                            }
                            foundDate
                        }
                        "CHANDRASHTAMAM" -> {
                            var foundDate = today.plusDays(1)
                            for (i in 1..35) {
                                val testDate = today.plusDays(i.toLong())
                                try {
                                    val rasis = com.suresh.sacredtimeline.logic.LunarCalendarUtils.getMoonRasiInfo(testDate)
                                    if (rasis.any { targetReminder.eventTitle.contains(context.getString(it.resId), ignoreCase = true) }) {
                                        foundDate = testDate
                                        break
                                    }
                                } catch (_: Exception) {}
                            }
                            foundDate
                        }
                        else -> {
                            today.plusDays(1)
                        }
                    }

                    val zoneId = ZoneId.systemDefault()
                    val resolvedStartTime = try {
                        when (targetReminder.eventCategory.uppercase()) {
                            "NAKSHATRA" -> {
                                val lunarInfo = com.suresh.sacredtimeline.logic.LunarCalendarUtils.getLunarDayInfo(nextDate, "AMANTA")
                                lunarInfo.nakshatras.find { context.getString(it.resId).equals(targetReminder.eventTitle, ignoreCase = true) || targetReminder.eventTitle.contains(context.getString(it.resId), ignoreCase = true) }?.startTime?.atZone(zoneId)?.toLocalTime()
                            }
                            "TITHI" -> {
                                val lunarInfo = com.suresh.sacredtimeline.logic.LunarCalendarUtils.getLunarDayInfo(nextDate, "AMANTA")
                                lunarInfo.tithis.find { context.getString(it.resId).equals(targetReminder.eventTitle, ignoreCase = true) || targetReminder.eventTitle.contains(context.getString(it.resId), ignoreCase = true) }?.startTime?.atZone(zoneId)?.toLocalTime()
                            }
                            else -> null
                        }
                    } catch (_: Exception) { null } ?: try { LocalTime.parse(targetReminder.timeDisplay, DateTimeFormatter.ofPattern("hh:mm a")) } catch (_: Exception) { LocalTime.of(6, 0) }

                    val triggerDateTime = when (targetReminder.reminderType) {
                        ReminderType.START_RELATIVE, ReminderType.END_RELATIVE -> {
                            nextDate.atTime(resolvedStartTime).minusDays(targetReminder.offsetDays.toLong()).minusHours(targetReminder.offsetHours.toLong()).minusMinutes(targetReminder.offsetMinutes.toLong())
                        }
                        ReminderType.CUSTOM_ABSOLUTE -> {
                            val ct = try { LocalTime.parse(targetReminder.timeDisplay) } catch (_: Exception) { resolvedStartTime }
                            nextDate.minusDays(targetReminder.offsetDays.toLong()).atTime(ct)
                        }
                    }
                    val nextTrigger = triggerDateTime.atZone(zoneId).toInstant()
                    val newTimeDisplay = resolvedStartTime.format(DateTimeFormatter.ofPattern("hh:mm a"))

                    targetReminder = targetReminder.copy(
                        eventDate = nextDate,
                        triggerTime = nextTrigger,
                        timeDisplay = newTimeDisplay
                    )
                    RemindersRepository(context).addReminder(targetReminder)
                    triggerMillis = targetReminder.triggerTime.toEpochMilli()
                    delayMillis = triggerMillis - System.currentTimeMillis()
                    if (delayMillis <= 0) return
                } else {
                    return // Do not schedule past non-recurring reminders
                }
            }

            val inputData = workDataOf(
                KEY_REMINDER_ID to targetReminder.id,
                KEY_EVENT_TITLE to targetReminder.eventTitle,
                KEY_EVENT_CATEGORY to targetReminder.eventCategory,
                KEY_EVENT_DATE to targetReminder.eventDate.toString(),
                KEY_TIME_DISPLAY to targetReminder.timeDisplay,
                KEY_REMINDER_TYPE to targetReminder.reminderType.name
            )

            val workRequest = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(inputData)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "reminder_${targetReminder.id}",
                ExistingWorkPolicy.REPLACE,
                workRequest
            )
            // Also schedule exact AlarmManager via ReminderReceiver for 100% reliability when app is closed
            ReminderReceiver.scheduleReminder(context, targetReminder)
            Log.d("ReminderWorker", "Scheduled WorkManager & AlarmManager reminder '${targetReminder.eventTitle}' with delay ${delayMillis}ms")
        }

        fun cancelReminder(context: Context, reminderId: String) {
            WorkManager.getInstance(context).cancelUniqueWork("reminder_$reminderId")
            ReminderReceiver.cancelReminder(context, reminderId)
            Log.d("ReminderWorker", "Cancelled WorkManager & AlarmManager reminder $reminderId")
        }

        private const val DEDUP_PREFS_NAME = "reminder_dedup_prefs"
        private const val DEDUP_WINDOW_MS = 12 * 60 * 60 * 1000L // 12 hours

        /**
         * Returns true if a notification for [reminderId] and [eventDateStr] was already posted
         * within [DEDUP_WINDOW_MS], preventing duplicate notifications from WorkManager and AlarmManager.
         */
        @Synchronized
        fun shouldSkipDuplicateNotification(
            context: Context,
            reminderId: String,
            eventDateStr: String
        ): Boolean {
            val prefs = context.getSharedPreferences(DEDUP_PREFS_NAME, Context.MODE_PRIVATE)
            val key = "${reminderId}_$eventDateStr"
            val now = System.currentTimeMillis()
            val lastNotified = prefs.getLong(key, 0L)
            if (lastNotified > 0L && (now - lastNotified) < DEDUP_WINDOW_MS) {
                return true
            }
            prefs.edit().putLong(key, now).apply()
            return false
        }
    }

    override suspend fun doWork(): Result {
        val reminderId = inputData.getString(KEY_REMINDER_ID) ?: return Result.failure()
        val eventTitle = inputData.getString(KEY_EVENT_TITLE) ?: "Timeline Event"
        val eventCategory = inputData.getString(KEY_EVENT_CATEGORY) ?: "UNIVERSAL"
        val eventDateStr = inputData.getString(KEY_EVENT_DATE) ?: LocalDate.now().toString()
        val timeDisplay = inputData.getString(KEY_TIME_DISPLAY) ?: ""
        val reminderType = inputData.getString(KEY_REMINDER_TYPE) ?: "START_RELATIVE"

        Log.d("ReminderWorker", "doWork executing for reminderId=$reminderId, title=$eventTitle")

        val channelId = getChannelIdForCategory(eventCategory)
        createNotificationChannel(context, channelId, eventCategory)

        val clickIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("target_date", eventDateStr)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            reminderId.hashCode(),
            clickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val eventDate = LocalDate.parse(eventDateStr)
        val today = LocalDate.now()
        val contentText = buildString {
            append(eventTitle)
            if (timeDisplay.isNotEmpty()) {
                val action = if (reminderType == "END_RELATIVE") "Ends at" else "Starts at"
                if (today == eventDate) {
                    append(" • $action $timeDisplay")
                } else if (eventDate == today.plusDays(1)) {
                    append(" • $action tomorrow at $timeDisplay")
                } else {
                    val dateFormatted = eventDate.format(DateTimeFormatter.ofPattern("MMM dd"))
                    append(" • $action $dateFormatted at $timeDisplay")
                }
            }
        }

        val colorInt = when (eventCategory.uppercase()) {
            "GOWRI" -> 0xFF4CAF50.toInt()
            "CHANDRASHTAMAM" -> 0xFFE53935.toInt()
            "NAKSHATRA" -> 0xFFFFD700.toInt()
            "MUHURTHAM" -> 0xFF1976D2.toInt()
            "NERAM" -> 0xFFFF9800.toInt()
            "HORA" -> 0xFF9C27B0.toInt()
            "TITHI" -> 0xFF00BCD4.toInt()
            "TAMIL_FESTIVAL" -> 0xFFE91E63.toInt()
            "YOGAM" -> 0xFF3F51B5.toInt()
            "THARA_BALAM" -> 0xFF009688.toInt()
            else -> 0xFF6750A4.toInt()
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Sacred Timeline")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setOngoing(false)
            .setAutoCancel(true)
            .setColor(colorInt)
            .setContentIntent(pendingIntent)
            .build()

        if (!shouldSkipDuplicateNotification(context, reminderId, eventDateStr)) {
            try {
                NotificationManagerCompat.from(context).notify(reminderId.hashCode(), notification)
            Log.d("ReminderWorker", "Notification posted successfully for $eventTitle")
            } catch (e: SecurityException) {
                e.printStackTrace()
                Log.e("ReminderWorker", "SecurityException posting notification", e)
            }
        }

        // Handle recurring
        val repo = RemindersRepository(context)
        val reminder = repo.getAllReminders().find { it.id == reminderId }
        if (reminder != null && reminder.isRecurring) {
            val today = java.time.LocalDate.now()
            val nextDate = when (reminder.eventCategory.uppercase()) {
                "TAMIL_FESTIVAL" -> {
                    if (reminder.eventTitle.contains("1st of Every Tamil Month")) {
                        var found = today.plusDays(1)
                        for (i in 0..35) {
                            val testDate = today.plusDays(1 + i.toLong())
                            try {
                                if (com.suresh.sacredtimeline.logic.TamilCalendarUtils.getTamilDate(testDate).day == 1) {
                                    found = testDate
                                    break
                                }
                            } catch (_: Exception) {}
                        }
                        found
                    } else {
                        today.plusYears(1)
                    }
                }
                "CUSTOM" -> {
                    today.plusYears(1)
                }
                "TITHI" -> {
                    var foundDate = today.plusDays(1)
                    for (i in 1..40) {
                        val testDate = today.plusDays(i.toLong())
                        try {
                            val lunarInfo = com.suresh.sacredtimeline.logic.LunarCalendarUtils.getLunarDayInfo(testDate)
                            if (lunarInfo.tithis.any { context.getString(it.resId).equals(reminder.eventTitle, ignoreCase = true) || reminder.eventTitle.contains(context.getString(it.resId), ignoreCase = true) }) {
                                foundDate = testDate
                                break
                            }
                        } catch (_: Exception) {}
                    }
                    foundDate
                }
                "NAKSHATRA" -> {
                    var foundDate = today.plusDays(1)
                    for (i in 1..35) {
                        val testDate = today.plusDays(i.toLong())
                        try {
                            val lunarInfo = com.suresh.sacredtimeline.logic.LunarCalendarUtils.getLunarDayInfo(testDate)
                            if (lunarInfo.nakshatras.any { context.getString(it.resId).equals(reminder.eventTitle, ignoreCase = true) || reminder.eventTitle.contains(context.getString(it.resId), ignoreCase = true) }) {
                                foundDate = testDate
                                break
                            }
                        } catch (_: Exception) {}
                    }
                    foundDate
                }
                "CHANDRASHTAMAM" -> {
                    var foundDate = today.plusDays(1)
                    for (i in 1..35) {
                        val testDate = today.plusDays(i.toLong())
                        try {
                            com.suresh.sacredtimeline.logic.LunarCalendarUtils.getMoonRasiInfo(testDate)
                            if (reminder.eventTitle.contains("Chandrashtamam", ignoreCase = true)) {
                                foundDate = testDate
                                break
                            }
                        } catch (_: Exception) {}
                    }
                    foundDate
                }
                else -> {
                    today.plusDays(1)
                }
            }

            val zoneId = java.time.ZoneId.systemDefault()
            val resolvedStartTime = try {
                when (reminder.eventCategory.uppercase()) {
                    "NAKSHATRA" -> {
                        val lunarInfo = com.suresh.sacredtimeline.logic.LunarCalendarUtils.getLunarDayInfo(nextDate, "AMANTA")
                        lunarInfo.nakshatras.find { context.getString(it.resId).equals(reminder.eventTitle, ignoreCase = true) || reminder.eventTitle.contains(context.getString(it.resId), ignoreCase = true) }?.startTime?.atZone(zoneId)?.toLocalTime()
                    }
                    "TITHI" -> {
                        val lunarInfo = com.suresh.sacredtimeline.logic.LunarCalendarUtils.getLunarDayInfo(nextDate, "AMANTA")
                        lunarInfo.tithis.find { context.getString(it.resId).equals(reminder.eventTitle, ignoreCase = true) || reminder.eventTitle.contains(context.getString(it.resId), ignoreCase = true) }?.startTime?.atZone(zoneId)?.toLocalTime()
                    }
                    else -> null
                }
            } catch (_: Exception) { null } ?: try { LocalTime.parse(reminder.timeDisplay, DateTimeFormatter.ofPattern("hh:mm a")) } catch (_: Exception) { LocalTime.of(6, 0) }

            val triggerDateTime = when (reminder.reminderType) {
                ReminderType.START_RELATIVE, ReminderType.END_RELATIVE -> {
                    nextDate.atTime(resolvedStartTime).minusDays(reminder.offsetDays.toLong()).minusHours(reminder.offsetHours.toLong()).minusMinutes(reminder.offsetMinutes.toLong())
                }
                ReminderType.CUSTOM_ABSOLUTE -> {
                    val ct = try { LocalTime.parse(reminder.timeDisplay) } catch (_: Exception) { resolvedStartTime }
                    nextDate.minusDays(reminder.offsetDays.toLong()).atTime(ct)
                }
            }
            val nextTrigger = triggerDateTime.atZone(zoneId).toInstant()
            val newTimeDisplay = resolvedStartTime.format(DateTimeFormatter.ofPattern("hh:mm a"))

            val nextReminder = reminder.copy(
                eventDate = nextDate,
                triggerTime = nextTrigger,
                timeDisplay = newTimeDisplay
            )
            repo.addReminder(nextReminder)
            scheduleReminder(context, nextReminder)
        }

        return Result.success()
    }

    private fun getChannelIdForCategory(category: String): String {
        return when (category.uppercase()) {
            "NAKSHATRA" -> "channel_nakshatra"
            "CHANDRASHTAMAM" -> "channel_chandrashtamam"
            "GOWRI" -> "channel_gowri"
            "MUHURTHAM" -> "channel_muhurtham"
            "NERAM" -> "channel_neram"
            "HORA" -> "channel_hora"
            "TITHI" -> "channel_tithi"
            "TAMIL_FESTIVAL" -> "channel_festival"
            "SOLAR" -> "channel_solar"
            "YOGAM" -> "channel_yogam"
            "THARA_BALAM" -> "channel_tharabalam"
            "CUSTOM" -> "channel_custom"
            else -> "channel_default"
        }
    }

    private fun createNotificationChannel(context: Context, channelId: String, category: String) {
        val channelName = when (channelId) {
            "channel_nakshatra" -> "Nakshatra Reminders"
            "channel_chandrashtamam" -> "Chandrashtamam Warnings"
            "channel_gowri" -> "Gowri Neram Reminders"
            "channel_muhurtham" -> "Muhurtham Reminders"
            "channel_neram" -> "Neram Reminders"
            "channel_hora" -> "Horai Reminders"
            "channel_tithi" -> "Tithi Reminders"
            "channel_festival" -> "Tamil Festival Reminders"
            "channel_solar" -> "Solar & Sun Reminders"
            "channel_yogam" -> "Yogam Reminders"
            "channel_tharabalam" -> "Thara Balam Reminders"
            "channel_custom" -> "Custom Reminders"
            else -> "General Notifications"
        }
        val channelDescription = "Reminders and alerts for $category events"
        val importance = NotificationManager.IMPORTANCE_HIGH
        val channel = NotificationChannel(channelId, channelName, importance).apply {
            description = channelDescription
            enableVibration(true)
        }
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.createNotificationChannel(channel)
    }
}

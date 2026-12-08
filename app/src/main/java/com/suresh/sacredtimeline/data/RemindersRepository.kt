package com.suresh.sacredtimeline.data

import android.content.Context
import com.suresh.sacredtimeline.model.Reminder
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class RemindersContainer(
    val version: Int = 1,
    val reminders: List<Reminder> = emptyList()
)

class RemindersRepository(private val context: Context) {
    private val fileName = "reminders_v1.json"
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
    }

    private fun getFile(): File = File(context.filesDir, fileName)

    fun getAllReminders(): List<Reminder> {
        return try {
            val file = getFile()
            if (!file.exists()) return emptyList()
            val content = file.readText()
            val container = json.decodeFromString<RemindersContainer>(content)
            val today = java.time.LocalDate.now()
            var modified = false
            val updatedReminders = container.reminders.map { r ->
                var reminder = r.copy(eventTitle = r.eventTitle.trim())
                if (reminder.isRecurring && reminder.eventDate.isBefore(today)) {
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
                                var target = java.time.LocalDate.of(today.year, reminder.eventDate.month, reminder.eventDate.dayOfMonth)
                                if (target.isBefore(today) || target == today) target = target.plusYears(1)
                                target
                            }
                        }
                        "CUSTOM" -> {
                            var target = java.time.LocalDate.of(today.year, reminder.eventDate.month, reminder.eventDate.dayOfMonth)
                            if (target.isBefore(today) || target == today) target = target.plusYears(1)
                            target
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
                        else -> today.plusDays(1)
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
                    } catch (_: Exception) { null } ?: try { java.time.LocalTime.parse(reminder.timeDisplay, java.time.format.DateTimeFormatter.ofPattern("hh:mm a")) } catch (_: Exception) { java.time.LocalTime.of(6, 0) }

                    val triggerDateTime = when (reminder.reminderType) {
                        com.suresh.sacredtimeline.model.ReminderType.START_RELATIVE, com.suresh.sacredtimeline.model.ReminderType.END_RELATIVE -> {
                            nextDate.atTime(resolvedStartTime).minusDays(reminder.offsetDays.toLong()).minusHours(reminder.offsetHours.toLong()).minusMinutes(reminder.offsetMinutes.toLong())
                        }
                        com.suresh.sacredtimeline.model.ReminderType.CUSTOM_ABSOLUTE -> {
                            val ct = try { java.time.LocalTime.parse(reminder.timeDisplay) } catch (_: Exception) { resolvedStartTime }
                            nextDate.minusDays(reminder.offsetDays.toLong()).atTime(ct)
                        }
                    }
                    val nextTrigger = triggerDateTime.atZone(zoneId).toInstant()
                    val newTimeDisplay = resolvedStartTime.format(java.time.format.DateTimeFormatter.ofPattern("hh:mm a"))

                    reminder = reminder.copy(
                        eventDate = nextDate,
                        triggerTime = nextTrigger,
                        timeDisplay = newTimeDisplay
                    )
                    modified = true
                }
                reminder
            }
            if (modified) {
                saveReminders(updatedReminders)
            }
            updatedReminders
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun saveReminders(reminders: List<Reminder>) {
        try {
            val container = RemindersContainer(reminders = reminders)
            val content = json.encodeToString(container)
            val file = getFile()
            val tempFile = File(context.filesDir, "$fileName.tmp")
            tempFile.writeText(content)
            if (file.exists()) {
                file.delete()
            }
            if (tempFile.exists()) {
                tempFile.renameTo(file)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun addReminder(reminder: Reminder) {
        val current = getAllReminders().toMutableList()
        current.removeIf { it.id == reminder.id }
        current.add(reminder)
        saveReminders(current)
    }

    fun removeReminder(id: String) {
        val current = getAllReminders().toMutableList()
        current.removeIf { it.id == id }
        saveReminders(current)
    }

    fun toggleReminder(id: String, isEnabled: Boolean) {
        val current = getAllReminders().map {
            if (it.id == id) it.copy(isEnabled = isEnabled) else it
        }
        saveReminders(current)
    }
}

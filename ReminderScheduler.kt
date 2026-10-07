package com.gokula.health.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.gokula.health.util.DateUtils

/**
 * Offline reminders using AlarmManager (no internet needed).
 * For every due date two alarms are set at 8:00 AM:
 *   slot 0 = on the due day, slot 1 = one day before.
 */
object ReminderScheduler {
    const val CHANNEL_ID = "gokula_reminders"
    const val KIND_VACCINE = 1
    const val KIND_HEAT = 2

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_TEXT = "extra_text"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Cattle reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Vaccination and heat cycle reminders"
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    fun schedule(context: Context, kind: Int, refId: Long, dueDay: Long, title: String, text: String) {
        val now = System.currentTimeMillis()
        val today = DateUtils.today()

        // Alarm on the due day at 8 AM (if 8 AM has passed but it is still today, fire shortly)
        var dueTrigger = DateUtils.triggerMillis(dueDay)
        if (dueTrigger <= now && dueDay == today) dueTrigger = now + 10_000
        if (dueTrigger > now) {
            setAlarm(context, requestCode(kind, refId, 0), dueTrigger, title, text)
        }

        // Alarm one day before at 8 AM
        val earlyTrigger = DateUtils.triggerMillis(dueDay - 1)
        if (earlyTrigger > now) {
            setAlarm(context, requestCode(kind, refId, 1), earlyTrigger, "Tomorrow: $title", text)
        }
    }

    fun cancel(context: Context, kind: Int, refId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (slot in 0..1) {
            val pending = PendingIntent.getBroadcast(
                context,
                requestCode(kind, refId, slot),
                Intent(context, ReminderReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }

    private fun setAlarm(context: Context, code: Int, triggerAt: Long, title: String, text: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_TEXT, text)
            putExtra(EXTRA_NOTIFICATION_ID, code)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Inexact alarm that still works in Doze mode - needs no special permission.
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    private fun requestCode(kind: Int, refId: Long, slot: Int): Int =
        (kind * 10_000_000L + refId * 10L + slot).toInt()
}

package com.example.dayline

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.time.ZoneId

internal fun TaskEntity.nextReminder(now: Long = System.currentTimeMillis()): Long? {
    if (isCompleted || (kind != "special" && reminderMinutes == 0)) return null
    val zone = ZoneId.systemDefault()
    val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val originalDate = LocalDate.parse(date)
    val start = maxOf(today, originalDate)
    val yearly = kind == "special" && repeatYearly
    val weekly = kind == "event" && repeatOption == 1
    val daily = kind == "event" && repeatOption == 2
    var day = when {
        yearly -> originalDate.withYear(start.year)
        weekly -> start.with(TemporalAdjusters.nextOrSame(originalDate.dayOfWeek))
        daily -> start
        else -> originalDate
    }
    val timeOfDay = if (kind == "special" || allDay || time.isEmpty()) LocalTime.of(9, 0) else LocalTime.parse(time)
    val daysBefore = if (kind == "special") when (reminderOption) { 1 -> 1L; 2 -> 7L; else -> 0L } else 0L
    while (true) {
        val at = day.minusDays(daysBefore).atTime(timeOfDay).atZone(zone)
            .minusMinutes(if (kind == "special") 0 else reminderMinutes.toLong()).toInstant().toEpochMilli()
        if (at > now) return at
        day = when {
            yearly -> originalDate.withYear(day.year + 1)
            weekly -> day.plusWeeks(1)
            daily -> day.plusDays(1)
            else -> return null
        }
    }
}

internal object Reminders {
    private fun pending(context: Context, id: Long) = PendingIntent.getBroadcast(
        context, 0, Intent(context, ReminderReceiver::class.java)
            .setAction("${context.packageName}.REMINDER.$id").putExtra("id", id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun cancel(context: Context, id: Long) {
        context.getSystemService(AlarmManager::class.java).cancel(pending(context, id))
        context.getSystemService(NotificationManager::class.java).cancel(id.toString(), 0)
    }

    fun schedule(context: Context, item: TaskEntity) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        val pending = pending(context, item.id)
        alarm.cancel(pending)
        val time = item.nextReminder() ?: return
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val restore = action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_TIME_CHANGED || action == Intent.ACTION_TIMEZONE_CHANGED
        val reminderId = intent.getLongExtra("id", -1)
        if (!restore && (reminderId <= 0 || action != "${context.packageName}.REMINDER.$reminderId")) return
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppStorage.getInstance(context).taskDao()
                val id = reminderId
                if (restore) {
                    dao.getTasks().forEach { Reminders.schedule(context, it) }
                    return@launch
                }
                val item = dao.getTask(id)?.takeUnless { it.isCompleted } ?: return@launch
                val manager = context.getSystemService(NotificationManager::class.java)
                manager.createNotificationChannel(NotificationChannel("reminders", "Напоминания", NotificationManager.IMPORTANCE_DEFAULT))
                val allowed = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                if (allowed) {
                    val open = PendingIntent.getActivity(context, id.toInt(), Intent(context, MainActivity::class.java).putExtra("entryId", id), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    manager.notify(id.toString(), 0, NotificationCompat.Builder(context, "reminders")
                        .setSmallIcon(R.drawable.ic_calendar_active).setContentTitle(item.title)
                        .setContentText(if (item.kind == "special" || item.allDay) "Важная дата • ${item.date}" else "${item.date} • ${item.time.ifEmpty { "09:00" }}")
                        .setContentIntent(open).setAutoCancel(true).build())
                }
                Reminders.schedule(context, item)
            } catch (e: Exception) {
                android.util.Log.e("Reminders", "Не удалось показать напоминание", e)
            } finally { result.finish() }
        }
    }
}

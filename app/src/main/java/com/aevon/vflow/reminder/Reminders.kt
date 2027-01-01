package com.aevon.vflow.reminder

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.aevon.vflow.MainActivity
import com.aevon.vflow.R
import com.aevon.vflow.data.ScheduleEntity
import com.aevon.vflow.data.TaskEntity
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.aevon.vflow.VFlowApplication

private const val CHANNEL = "reminders"
private const val PREFS = "reminders"
private const val KEYS = "keys"
private const val SCHEDULE_MINUTES = "scheduleMinutes"
private const val TASK_MINUTES = "taskMinutes"

private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

fun scheduleLeadMinutes(context: Context) =
    prefs(context).getLong(SCHEDULE_MINUTES, SCHEDULE_LEAD.toMinutes())

fun taskLeadMinutes(context: Context) =
    prefs(context).getLong(TASK_MINUTES, TASK_LEAD.toMinutes())

/** Saves the chosen lead times and re-creates the alarms. */
suspend fun saveLeadMinutes(context: Context, schedule: Long, task: Long) {
    prefs(context).edit().putLong(SCHEDULE_MINUTES, schedule).putLong(TASK_MINUTES, task).apply()
    val app = context.applicationContext as VFlowApplication
    val dao = app.database.dao()
    syncReminders(app, dao.observeSchedules().first(), dao.observe().first())
}

fun leadLabel(minutes: Long) = if (minutes < 60) "$minutes menit" else "${minutes / 60} jam"

private fun alarmIntent(context: Context, key: String, title: String = "", isTask: Boolean = false, minutes: Long = 0) =
    PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java)
            .setData(Uri.parse("vflow://reminder/$key"))
            .putExtra("title", title)
            .putExtra("task", isTask)
            .putExtra("minutes", minutes),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

/** Makes the system alarms match the current data. */
@Synchronized
fun syncReminders(context: Context, schedules: List<ScheduleEntity>, tasks: List<TaskEntity>) {
    val alarms = context.getSystemService(AlarmManager::class.java)
    val prefs = prefs(context)
    val scheduleMinutes = scheduleLeadMinutes(context)
    val taskMinutes = taskLeadMinutes(context)
    val now = Instant.now()
    val plan = planReminders(
        schedules, tasks, now,
        Duration.ofMinutes(scheduleMinutes), Duration.ofMinutes(taskMinutes),
    )
    val valid = plan.map { it.key }.toSet()

    (prefs.getStringSet(KEYS, emptySet()).orEmpty() - valid)
        .forEach { alarms.cancel(alarmIntent(context, it)) }

    plan.filter { it.fireAt.isAfter(now) }.forEach {
        // Inexact alarm: may arrive a few minutes late, but needs no special permission.
        alarms.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            it.fireAt.toEpochMilli(),
            alarmIntent(context, it.key, it.title, it.isTask, if (it.isTask) taskMinutes else scheduleMinutes),
        )
    }
    prefs.edit().putStringSet(KEYS, valid).apply()
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Pengingat", NotificationManager.IMPORTANCE_HIGH)
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val isTask = intent.getBooleanExtra("task", false)
        val lead = leadLabel(intent.getLongExtra("minutes", 0))
        manager.notify(
            intent.dataString.hashCode(),
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(intent.getStringExtra("title"))
                .setContentText(if (isTask) "Deadline task sekitar $lead lagi" else "Jadwal dimulai sekitar $lead lagi")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }
}

/** Alarms are lost on reboot, so set them again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val app = context.applicationContext as VFlowApplication
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = app.database.dao()
                syncReminders(app, dao.observeSchedules().first(), dao.observe().first())
            } finally {
                pending.finish()
            }
        }
    }
}

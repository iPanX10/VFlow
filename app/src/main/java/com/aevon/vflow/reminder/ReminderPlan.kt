package com.aevon.vflow.reminder

import com.aevon.vflow.data.ScheduleEntity
import com.aevon.vflow.data.TaskEntity
import com.aevon.vflow.domain.isActiveTask
import java.time.Duration
import java.time.Instant

val SCHEDULE_LEAD: Duration = Duration.ofMinutes(15)
val TASK_LEAD: Duration = Duration.ofHours(1)
private const val MAX_REMINDERS = 100

data class Reminder(val key: String, val title: String, val isTask: Boolean, val fireAt: Instant)

/** Reminders for events that have not started / are not yet due. */
fun planReminders(
    schedules: List<ScheduleEntity>,
    tasks: List<TaskEntity>,
    now: Instant,
    scheduleLead: Duration = SCHEDULE_LEAD,
    taskLead: Duration = TASK_LEAD,
): List<Reminder> {
    val fromSchedules = schedules
        .filter { it.deletedAt == null && it.startAt.isAfter(now) }
        .map {
            Reminder("s/${it.id}/${it.startAt.toEpochMilli()}", it.title, false, it.startAt.minus(scheduleLead))
        }
    val fromTasks = tasks
        .filter { isActiveTask(it) && it.dueAt?.isAfter(now) == true }
        .map {
            val due = it.dueAt!!
            Reminder("t/${it.id}/${due.toEpochMilli()}", it.title, true, due.minus(taskLead))
        }
    return (fromSchedules + fromTasks).sortedBy { it.fireAt }.take(MAX_REMINDERS)
}

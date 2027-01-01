package com.aevon.vflow.domain

import com.aevon.vflow.data.TaskEntity
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

fun greetingFor(hour: Int): String = when (hour) {
    in 4..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..17 -> "Selamat sore"
    else -> "Selamat malam"
}

fun isActiveTask(task: TaskEntity): Boolean =
    task.deletedAt == null && (task.status == TaskStatus.TODO || task.status == TaskStatus.IN_PROGRESS)

fun isOverdue(task: TaskEntity, now: Instant): Boolean =
    isActiveTask(task) && task.dueAt?.isBefore(now) == true

data class DailyProgress(val completedToday: Int, val dueAndOpen: Int) {
    val total: Int get() = completedToday + dueAndOpen
    val fraction: Float get() = if (total == 0) 0f else completedToday.toFloat() / total
}

/**
 * PRD 3.2: completed today / (completed today + still-open tasks due up to today).
 * Overdue open tasks count as due up to today, which keeps the denominator honest.
 */
fun dailyProgress(
    tasks: List<TaskEntity>,
    now: Instant,
    zone: ZoneId = ZoneId.systemDefault(),
): DailyProgress {
    val today = now.atZone(zone).toLocalDate()
    val endOfToday = today.plusDays(1).atStartOfDay(zone).toInstant()
    val completedToday = tasks.count {
        it.deletedAt == null && it.status == TaskStatus.COMPLETED &&
            it.completedAt?.atZone(zone)?.toLocalDate() == today
    }
    val dueAndOpen = tasks.count {
        isActiveTask(it) && it.dueAt != null && it.dueAt.isBefore(endOfToday)
    }
    return DailyProgress(completedToday, dueAndOpen)
}

data class SevenDaySummary(
    val completed: Int,
    val pending: Int,
    val overdue: Int,
)

/** Local-device summary used by the dashboard's Productivity Overview. */
fun sevenDaySummary(tasks: List<TaskEntity>, now: Instant): SevenDaySummary {
    val since = now.minus(Duration.ofDays(7))
    return SevenDaySummary(
        completed = tasks.count {
            it.deletedAt == null && it.status == TaskStatus.COMPLETED &&
                it.completedAt != null && !it.completedAt.isBefore(since) && !it.completedAt.isAfter(now)
        },
        pending = tasks.count { isActiveTask(it) },
        overdue = tasks.count { isOverdue(it, now) },
    )
}

fun pendingDeadlines(tasks: List<TaskEntity>, now: Instant): List<TaskEntity> {
    val until = now.plus(Duration.ofHours(24))
    return tasks.filter {
        isActiveTask(it) && it.dueAt != null && !it.dueAt.isAfter(until)
    }.sortedBy { it.dueAt }
}

fun upcomingTasks(tasks: List<TaskEntity>, now: Instant): List<TaskEntity> {
    val until = now.plus(Duration.ofDays(7))
    return tasks.filter {
        isActiveTask(it) && it.dueAt != null && it.dueAt.isAfter(now) && !it.dueAt.isAfter(until)
    }.sortedBy { it.dueAt }.take(5)
}

package com.aevon.vflow

import com.aevon.vflow.data.PriorityMode
import com.aevon.vflow.data.TaskEntity
import com.aevon.vflow.domain.Priority
import com.aevon.vflow.domain.TaskStatus
import com.aevon.vflow.domain.dailyProgress
import com.aevon.vflow.domain.greetingFor
import com.aevon.vflow.domain.isOverdue
import com.aevon.vflow.domain.pendingDeadlines
import com.aevon.vflow.domain.sevenDaySummary
import com.aevon.vflow.domain.upcomingTasks
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardRulesTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private val now = Instant.parse("2027-01-01T05:00:00Z") // 12:00 WIB

    private fun task(
        id: String,
        status: TaskStatus = TaskStatus.TODO,
        dueAt: Instant? = null,
        completedAt: Instant? = null,
        priority: Priority = Priority.LOW,
    ) = TaskEntity(
        id = id,
        categoryId = "personal",
        title = id,
        description = "",
        priority = priority,
        priorityMode = PriorityMode.AUTO,
        status = status,
        dueAt = dueAt,
        completedAt = completedAt,
        createdAt = now.minus(Duration.ofDays(10)),
        updatedAt = now.minus(Duration.ofDays(1)),
    )

    @Test fun greetingMatchesPrdBoundaries() {
        assertEquals("Selamat pagi", greetingFor(4))
        assertEquals("Selamat pagi", greetingFor(10))
        assertEquals("Selamat siang", greetingFor(11))
        assertEquals("Selamat siang", greetingFor(14))
        assertEquals("Selamat sore", greetingFor(15))
        assertEquals("Selamat sore", greetingFor(17))
        assertEquals("Selamat malam", greetingFor(18))
        assertEquals("Selamat malam", greetingFor(3))
    }

    @Test fun dailyProgressUsesCompletedTodayAndDueUpToToday() {
        val tasks = listOf(
            task("done", TaskStatus.COMPLETED, completedAt = now.minus(Duration.ofHours(1))),
            task("overdue", dueAt = now.minus(Duration.ofHours(2))),
            task("laterToday", dueAt = Instant.parse("2027-01-01T16:59:00Z")),
            task("tomorrow", dueAt = Instant.parse("2027-01-02T01:00:00Z")),
            task("cancelled", TaskStatus.CANCELLED, dueAt = now.minus(Duration.ofHours(1))),
        )
        val progress = dailyProgress(tasks, now, zone)
        assertEquals(1, progress.completedToday)
        assertEquals(2, progress.dueAndOpen)
        assertEquals(3, progress.total)
        assertEquals(1f / 3f, progress.fraction, 0.0001f)
    }

    @Test fun completedYesterdayDoesNotCountToday() {
        val completed = task(
            "yesterday",
            TaskStatus.COMPLETED,
            completedAt = Instant.parse("2026-12-31T15:00:00Z"), // 22:00 WIB
        )
        assertEquals(0, dailyProgress(listOf(completed), now, zone).completedToday)
    }

    @Test fun dailyProgressIsZeroWhenNothingIsDue() {
        val progress = dailyProgress(listOf(task("future", dueAt = now.plus(Duration.ofDays(2)))), now, zone)
        assertEquals(0, progress.total)
        assertEquals(0f, progress.fraction, 0.0f)
    }

    @Test fun overdueIsComputedNotStored() {
        assertTrue(isOverdue(task("late", dueAt = now.minusSeconds(1)), now))
        assertFalse(isOverdue(task("completed", TaskStatus.COMPLETED, dueAt = now.minusSeconds(1)), now))
        assertFalse(isOverdue(task("cancelled", TaskStatus.CANCELLED, dueAt = now.minusSeconds(1)), now))
        assertFalse(isOverdue(task("future", TaskStatus.IN_PROGRESS, dueAt = now.plusSeconds(1)), now))
    }

    @Test fun pendingDeadlinesIncludesOverdueAndNext24HoursOnly() {
        val tasks = listOf(
            task("late", dueAt = now.minus(Duration.ofDays(2))),
            task("edge", dueAt = now.plus(Duration.ofHours(24))),
            task("beyond", dueAt = now.plus(Duration.ofHours(24).plusSeconds(1))),
            task("done", TaskStatus.COMPLETED, dueAt = now.plus(Duration.ofHours(1))),
        )
        assertEquals(listOf("late", "edge"), pendingDeadlines(tasks, now).map { it.id })
    }

    @Test fun upcomingTasksAreActiveFutureTasksWithinSevenDaysSortedAndLimited() {
        val tasks = (1..7).map { task("t$it", dueAt = now.plus(Duration.ofDays(it.toLong()))) } +
            task("late", dueAt = now.minus(Duration.ofDays(1))) +
            task("tooFar", dueAt = now.plus(Duration.ofDays(8))) +
            task("done", TaskStatus.COMPLETED, dueAt = now.plus(Duration.ofDays(1)))
        val upcoming = upcomingTasks(tasks, now)
        assertEquals(listOf("t1", "t2", "t3", "t4", "t5"), upcoming.map { it.id })
    }

    @Test fun sevenDaySummaryCountsCompletedWindowAndActiveTasks() {
        val tasks = listOf(
            task("recent", TaskStatus.COMPLETED, completedAt = now.minus(Duration.ofDays(3))),
            task("old", TaskStatus.COMPLETED, completedAt = now.minus(Duration.ofDays(8))),
            task("pending", TaskStatus.IN_PROGRESS, dueAt = now.plus(Duration.ofDays(1))),
            task("late", dueAt = now.minus(Duration.ofHours(1))),
        )
        val summary = sevenDaySummary(tasks, now)
        assertEquals(1, summary.completed)
        assertEquals(2, summary.pending)
        assertEquals(1, summary.overdue)
    }
}

package com.aevon.vflow.domain

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class PriorityTest {
    private val now = Instant.parse("2027-01-01T00:00:00Z")

    private fun inDays(days: Long) = now.plus(Duration.ofDays(days))

    @Test fun academicDueInTwoDaysIsUrgent() =
        assertEquals(Priority.URGENT, autoPriority(inDays(2), 20, now))

    @Test fun exactly24HoursIsUrgent() =
        assertEquals(Priority.URGENT, autoPriority(inDays(1), 0, now))

    @Test fun exactly3DaysIsHigh() =
        assertEquals(Priority.HIGH, autoPriority(inDays(3), 0, now))

    @Test fun exactly7DaysIsMedium() =
        assertEquals(Priority.MEDIUM, autoPriority(inDays(7), 0, now))

    @Test fun academicDueIn8DaysIsMedium() =
        assertEquals(Priority.MEDIUM, autoPriority(inDays(8), 20, now))

    @Test fun overdueIsUrgent() =
        assertEquals(Priority.URGENT, autoPriority(inDays(-1), 0, now))

    @Test fun noDeadlineIsLow() =
        assertEquals(Priority.LOW, autoPriority(null, 20, now))
}
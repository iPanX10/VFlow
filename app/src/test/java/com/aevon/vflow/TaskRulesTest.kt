package com.aevon.vflow.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskRulesTest {
    private fun draft(title: String, description: String = "") =
        TaskDraft(title, description, categoryId = "x")

    @Test fun blankTitleIsRejected() =
        assertTrue("title" in validate(draft("   ")))

    @Test fun titleOf101CharsIsRejected() =
        assertTrue("title" in validate(draft("a".repeat(101))))

    @Test fun descriptionOf2001CharsIsRejected() =
        assertTrue("description" in validate(draft("ok", "a".repeat(2001))))

    @Test fun dateWithoutTimeMeans2359Local() =
        assertEquals(
            Instant.parse("2027-01-10T16:59:00Z"),
            dueInstant(LocalDate.of(2027, 1, 10), null, ZoneId.of("Asia/Jakarta")),
        )

    @Test fun allowedStatusMoves() {
        assertTrue(canMove(TaskStatus.TODO, TaskStatus.IN_PROGRESS))
        assertTrue(canMove(TaskStatus.IN_PROGRESS, TaskStatus.TODO))
        assertTrue(canMove(TaskStatus.COMPLETED, TaskStatus.TODO))
        assertFalse(canMove(TaskStatus.COMPLETED, TaskStatus.IN_PROGRESS))
    }
}
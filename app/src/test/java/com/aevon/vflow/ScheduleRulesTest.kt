package com.aevon.vflow.domain

import com.aevon.vflow.data.ScheduleEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleRulesTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private val date = LocalDate.of(2027, 1, 4)

    private fun draft(
        title: String = "Praktikum",
        start: LocalTime = LocalTime.of(8, 0),
        end: LocalTime = LocalTime.of(10, 0),
        rule: RecurrenceRule = RecurrenceRule.NONE,
        until: LocalDate? = null,
        location: String = "",
        description: String = "",
    ) = ScheduleDraft(
        title = title,
        categoryId = "academic",
        date = date,
        startTime = start,
        endTime = end,
        location = location,
        description = description,
        recurrenceRule = rule,
        recurrenceUntil = until,
    )

    @Test fun blankTitleIsRejected() = assertTrue("title" in validateSchedule(draft(title = "  ")))

    @Test fun titleOf101CharactersIsRejected() =
        assertTrue("title" in validateSchedule(draft(title = "a".repeat(101))))

    @Test fun endMustBeAfterStart() {
        assertTrue("time" in validateSchedule(draft(end = LocalTime.of(8, 0))))
        assertTrue("time" in validateSchedule(draft(end = LocalTime.of(7, 59))))
        assertTrue(validateSchedule(draft(end = LocalTime.of(8, 1))).isEmpty())
    }

    @Test fun locationAndDescriptionRespectLimits() {
        assertTrue("location" in validateSchedule(draft(location = "a".repeat(151))))
        assertTrue("description" in validateSchedule(draft(description = "a".repeat(1_001))))
        assertTrue(validateSchedule(draft(location = "a".repeat(150), description = "a".repeat(1_000))).isEmpty())
    }

    @Test fun recurringScheduleNeedsEndDateAndValidOrder() {
        assertTrue("recurrenceUntil" in validateSchedule(draft(rule = RecurrenceRule.WEEKLY)))
        assertTrue("recurrenceUntil" in validateSchedule(draft(rule = RecurrenceRule.WEEKLY, until = date.minusDays(1))))
        assertTrue(validateSchedule(draft(rule = RecurrenceRule.WEEKLY, until = date)).isEmpty())
    }

    @Test fun recurrenceLongerThanThousandOccurrencesIsRejected() =
        assertTrue(
            "recurrenceUntil" in validateSchedule(
                draft(rule = RecurrenceRule.DAILY, until = date.plusDays(1_001))
            )
        )

    @Test fun dailyRecurrenceIsInclusive() {
        val dates = plannedDates(draft(rule = RecurrenceRule.DAILY, until = date.plusDays(2)))
        assertEquals(listOf(date, date.plusDays(1), date.plusDays(2)), dates)
    }

    @Test fun weeklyRecurrenceKeepsWeekday() {
        val dates = plannedDates(draft(rule = RecurrenceRule.WEEKLY, until = date.plusWeeks(2)))
        assertEquals(listOf(date, date.plusWeeks(1), date.plusWeeks(2)), dates)
        assertEquals(1, dates[0].dayOfWeek.value) // Senin
    }

    @Test fun monthlyOn31stSkipsMonthsWithoutThatDay() {
        val start = LocalDate.of(2027, 1, 31)
        val dates = plannedDates(
            ScheduleDraft(
                "Bayar",
                "personal",
                start,
                LocalTime.of(9, 0),
                LocalTime.of(10, 0),
                recurrenceRule = RecurrenceRule.MONTHLY,
                recurrenceUntil = LocalDate.of(2027, 5, 31),
            )
        )
        assertEquals(
            listOf(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 3, 31), LocalDate.of(2027, 5, 31)),
            dates,
        )
    }

    @Test fun occurrencesUseLocalZoneAndConvertToUtc() {
        val list = occurrences(draft(), zone)
        assertEquals(Instant.parse("2027-01-04T01:00:00Z"), list.single().startAt)
        assertEquals(Instant.parse("2027-01-04T03:00:00Z"), list.single().endAt)
    }

    @Test fun overlapUsesStrictHalfOpenRule() {
        val a0 = Instant.parse("2027-01-04T01:00:00Z")
        val a1 = Instant.parse("2027-01-04T03:00:00Z")
        val b0 = Instant.parse("2027-01-04T02:00:00Z")
        val b1 = Instant.parse("2027-01-04T04:00:00Z")
        assertTrue(overlaps(a0, a1, b0, b1))
        assertTrue(overlaps(b0, b1, a0, a1))
        assertFalse(overlaps(a0, a1, a1, b1))
        assertFalse(overlaps(a1, b1, a0, a1))
        assertTrue(overlaps(a0, a1, a0, a1))
    }

    @Test fun backToBackScheduleHasNoConflict() {
        val existing = entity("existing", "2027-01-04T01:00:00Z", "2027-01-04T03:00:00Z")
        val proposed = listOf(
            Occurrence(
                date,
                Instant.parse("2027-01-04T03:00:00Z"),
                Instant.parse("2027-01-04T05:00:00Z"),
            )
        )
        assertTrue(findScheduleConflicts(proposed, listOf(existing)).isEmpty())
    }

    @Test fun overlappingScheduleIsReportedButCallerMayStillSave() {
        val existing = entity("existing", "2027-01-04T01:00:00Z", "2027-01-04T03:00:00Z")
        val proposed = occurrences(draft(start = LocalTime.of(9, 0), end = LocalTime.of(11, 0)), zone)
        val conflicts = findScheduleConflicts(proposed, listOf(existing))
        assertEquals(1, conflicts.size)
        assertEquals("existing", conflicts.single().existingTitle)
    }

    @Test fun editedRowItselfIsNotAConflict() {
        val existing = entity("same", "2027-01-04T01:00:00Z", "2027-01-04T03:00:00Z")
        val conflicts = findScheduleConflicts(
            occurrences(draft(), zone),
            listOf(existing),
            ignoreIds = setOf(existing.id),
        )
        assertTrue(conflicts.isEmpty())
    }

    @Test fun replacingWholeSeriesIgnoresOldSeriesRows() {
        val old = entity("old", "2027-01-04T01:00:00Z", "2027-01-04T03:00:00Z", seriesId = "series")
        val conflicts = findScheduleConflicts(
            occurrences(draft(rule = RecurrenceRule.WEEKLY, until = date), zone),
            listOf(old),
            ignoreSeriesId = "series",
        )
        assertTrue(conflicts.isEmpty())
    }

    @Test fun deletedScheduleDoesNotConflict() {
        val deleted = entity("deleted", "2027-01-04T01:00:00Z", "2027-01-04T03:00:00Z")
            .copy(deletedAt = Instant.parse("2027-01-01T00:00:00Z"))
        assertTrue(findScheduleConflicts(occurrences(draft(), zone), listOf(deleted)).isEmpty())
    }

    @Test fun weekStartsOnMonday() {
        assertEquals(LocalDate.of(2027, 1, 4), startOfWeek(LocalDate.of(2027, 1, 7)))
        assertEquals(LocalDate.of(2027, 1, 4), startOfWeek(LocalDate.of(2027, 1, 4)))
        assertEquals(LocalDate.of(2026, 12, 28), startOfWeek(LocalDate.of(2027, 1, 3)))
    }

    private fun entity(
        title: String,
        start: String,
        end: String,
        seriesId: String? = null,
    ) = ScheduleEntity(
        id = title,
        seriesId = seriesId,
        categoryId = "academic",
        title = title,
        startAt = Instant.parse(start),
        endAt = Instant.parse(end),
        recurrenceRule = if (seriesId == null) RecurrenceRule.NONE else RecurrenceRule.WEEKLY,
        recurrenceUntil = if (seriesId == null) null else date,
        createdAt = Instant.parse("2027-01-01T00:00:00Z"),
        updatedAt = Instant.parse("2027-01-01T00:00:00Z"),
    )
}

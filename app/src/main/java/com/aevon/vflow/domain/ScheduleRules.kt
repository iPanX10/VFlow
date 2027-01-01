package com.aevon.vflow.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

enum class RecurrenceRule { NONE, DAILY, WEEKLY, MONTHLY }

enum class RecurrenceScope { ONLY_THIS, THIS_AND_FOLLOWING, ALL }

/**
 * Input for creating or editing a schedule. The same-day end time is stored
 * separately so validation can enforce "end after start" before converting to
 * instants. Cross-midnight schedules are deliberately not supported in v1.
 */
data class ScheduleDraft(
    val title: String,
    val categoryId: String,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val location: String = "",
    val description: String = "",
    val color: Long? = null,
    val recurrenceRule: RecurrenceRule = RecurrenceRule.NONE,
    val recurrenceUntil: LocalDate? = null,
)

private const val MAX_OCCURRENCES = 1_000

fun validateSchedule(d: ScheduleDraft): Map<String, String> = buildMap {
    val title = d.title.trim()
    if (title.isEmpty()) put("title", "Judul wajib diisi")
    else if (title.length > 100) put("title", "Maksimal 100 karakter")
    if (!d.endTime.isAfter(d.startTime)) put("time", "Jam selesai harus setelah jam mulai")
    if (d.location.length > 150) put("location", "Maksimal 150 karakter")
    if (d.description.length > 1_000) put("description", "Maksimal 1.000 karakter")
    if (d.recurrenceRule != RecurrenceRule.NONE) {
        val until = d.recurrenceUntil
        when {
            until == null -> put("recurrenceUntil", "Tanggal akhir pengulangan wajib diisi")
            until.isBefore(d.date) -> put("recurrenceUntil", "Tanggal akhir tidak boleh sebelum tanggal jadwal")
            plannedDates(d).size > MAX_OCCURRENCES ->
                put("recurrenceUntil", "Pengulangan terlalu panjang (maksimal 1.000 kejadian)")
        }
    }
}

/** All dates in a (possibly recurring) draft, in chronological order. */
fun plannedDates(d: ScheduleDraft): List<LocalDate> {
    if (d.recurrenceRule == RecurrenceRule.NONE) return listOf(d.date)
    val until = d.recurrenceUntil ?: return emptyList()
    if (until.isBefore(d.date)) return emptyList()
    val dates = mutableListOf<LocalDate>()
    var index = 0L
    while (dates.size <= MAX_OCCURRENCES) {
        val candidate = when (d.recurrenceRule) {
            RecurrenceRule.NONE -> d.date
            RecurrenceRule.DAILY -> d.date.plusDays(index)
            RecurrenceRule.WEEKLY -> d.date.plusWeeks(index)
            RecurrenceRule.MONTHLY -> d.date.plusMonths(index)
        }
        if (candidate.isAfter(until)) break
        // For monthly recurrence the 31st simply skips months without that day.
        if (d.recurrenceRule != RecurrenceRule.MONTHLY || candidate.dayOfMonth == d.date.dayOfMonth) {
            dates += candidate
        }
        index++
    }
    return dates
}

data class Occurrence(
    val date: LocalDate,
    val startAt: Instant,
    val endAt: Instant,
)

/** Expands a validated draft into concrete UTC instants for the supplied zone. */
fun occurrences(d: ScheduleDraft, zone: ZoneId = ZoneId.systemDefault()): List<Occurrence> =
    plannedDates(d).map { date ->
        Occurrence(
            date = date,
            startAt = date.atTime(d.startTime).atZone(zone).toInstant(),
            endAt = date.atTime(d.endTime).atZone(zone).toInstant(),
        )
    }

/**
 * Strict overlap rule from PRD 3.3: A.start < B.end && B.start < A.end.
 * Back-to-back schedules (end == next start) therefore do not conflict.
 */
fun overlaps(startA: Instant, endA: Instant, startB: Instant, endB: Instant): Boolean =
    startA.isBefore(endB) && startB.isBefore(endA)

data class ScheduleConflict(
    val candidateStart: Instant,
    val existingTitle: String,
    val existingStart: Instant,
    val existingEnd: Instant,
)

/**
 * Returns one conflict record per overlapping pair. [ignoreIds] contains rows
 * that will be replaced by the edit; [ignoreSeriesId] excludes the whole old
 * series when editing all/following occurrences.
 */
fun findScheduleConflicts(
    proposed: List<Occurrence>,
    existing: List<com.aevon.vflow.data.ScheduleEntity>,
    ignoreIds: Set<String> = emptySet(),
    ignoreSeriesId: String? = null,
): List<ScheduleConflict> {
    val blockers = existing.filter {
        it.deletedAt == null && it.id !in ignoreIds &&
            (ignoreSeriesId == null || it.seriesId != ignoreSeriesId)
    }
    return buildList {
        proposed.forEach { candidate ->
            blockers.forEach { other ->
                if (overlaps(candidate.startAt, candidate.endAt, other.startAt, other.endAt)) {
                    add(
                        ScheduleConflict(
                            candidateStart = candidate.startAt,
                            existingTitle = other.title,
                            existingStart = other.startAt,
                            existingEnd = other.endAt,
                        )
                    )
                }
            }
        }
    }
}

/** Inclusive start (Monday) of the week containing [date]. */
fun startOfWeek(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

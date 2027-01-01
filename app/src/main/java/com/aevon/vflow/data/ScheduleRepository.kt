package com.aevon.vflow.data

import com.aevon.vflow.domain.RecurrenceRule
import com.aevon.vflow.domain.RecurrenceScope
import com.aevon.vflow.domain.ScheduleConflict
import com.aevon.vflow.domain.ScheduleDraft
import com.aevon.vflow.domain.findScheduleConflicts
import com.aevon.vflow.domain.occurrences
import com.aevon.vflow.domain.validateSchedule
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.flow.first

class ScheduleRepository(private val dao: VFlowDao) {
    fun observe() = dao.observeSchedules()

    /**
     * Warn-only conflict check. The UI calls this before saving and may still
     * choose to persist, as required by PRD 3.3.
     */
    suspend fun findConflicts(
        id: String?,
        draft: ScheduleDraft,
        scope: RecurrenceScope?,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<ScheduleConflict> {
        val old = id?.let { dao.findSchedule(it) }
        val series = old?.seriesId?.let { dao.findSeries(it) }.orEmpty()
        val ignores = ignoredForEdit(old, scope, series)
        val proposed = occurrences(draft, zone)
        val existing = dao.observeSchedules().first()
        return findScheduleConflicts(
            proposed = proposed,
            existing = existing,
            ignoreIds = ignores.first,
            ignoreSeriesId = ignores.second,
        )
    }

    private fun ignoredForEdit(
        old: ScheduleEntity?,
        scope: RecurrenceScope?,
        series: List<ScheduleEntity>,
    ): Pair<Set<String>, String?> {
        if (old == null) return emptySet<String>() to null
        if (old.seriesId == null) return setOf(old.id) to null
        return when (scope ?: RecurrenceScope.ALL) {
            RecurrenceScope.ONLY_THIS -> setOf(old.id) to null
            RecurrenceScope.THIS_AND_FOLLOWING ->
                series.filter { !it.startAt.isBefore(old.startAt) }.map { it.id }.toSet() to null
            RecurrenceScope.ALL -> emptySet<String>() to old.seriesId
        }
    }

    /**
     * Persists a schedule, materialising recurring occurrences. Edits to a
     * series use [scope] to decide whether one, following, or all occurrences
     * change. Replaced rows are soft-deleted so sync can propagate them later.
     */
    suspend fun save(
        id: String?,
        draft: ScheduleDraft,
        scope: RecurrenceScope? = null,
        zone: ZoneId = ZoneId.systemDefault(),
    ) {
        require(validateSchedule(draft).isEmpty()) { "Schedule draft is invalid" }
        val now = Instant.now()
        val old = id?.let { dao.findSchedule(it) }

        when {
            old == null -> {
                val rows = buildRows(
                    draft = draft,
                    anchorDate = draft.date,
                    userId = LOCAL_USER,
                    now = now,
                    zone = zone,
                    seriesId = if (draft.recurrenceRule == RecurrenceRule.NONE) null else UUID.randomUUID().toString(),
                )
                dao.upsertSchedules(rows)
            }

            old.seriesId == null -> {
                // A single occurrence can be turned into a recurring series.
                val rows = buildRows(
                    draft = draft,
                    anchorDate = draft.date,
                    userId = old.userId,
                    now = now,
                    zone = zone,
                    seriesId = if (draft.recurrenceRule == RecurrenceRule.NONE) null else UUID.randomUUID().toString(),
                    keepIdForFirst = old.id,
                    createdAt = old.createdAt,
                )
                dao.upsertSchedules(rows)
            }

            else -> {
                val series = dao.findSeries(old.seriesId)
                when (scope ?: RecurrenceScope.ALL) {
                    RecurrenceScope.ONLY_THIS -> {
                        val detached = singleRow(
                            draft = draft,
                            old = old,
                            seriesId = null,
                            rule = RecurrenceRule.NONE,
                            until = null,
                            now = now,
                            zone = zone,
                        )
                        dao.upsertSchedule(detached)
                    }

                    RecurrenceScope.THIS_AND_FOLLOWING -> {
                        val remaining = series.filter { it.startAt.isBefore(old.startAt) }
                        val replaced = series.filter { !it.startAt.isBefore(old.startAt) }
                        if (remaining.isNotEmpty()) {
                            // After a split the earlier occurrences are fixed, standalone history.
                            dao.upsertSchedules(
                                remaining.map {
                                    it.copy(
                                        seriesId = null,
                                        recurrenceRule = RecurrenceRule.NONE,
                                        recurrenceUntil = null,
                                        updatedAt = now,
                                    )
                                }
                            )
                        }
                        softDelete(replaced, now)
                        val rows = buildRows(
                            draft = draft,
                            anchorDate = draft.date,
                            userId = old.userId,
                            now = now,
                            zone = zone,
                            seriesId = if (draft.recurrenceRule == RecurrenceRule.NONE) null else UUID.randomUUID().toString(),
                        )
                        dao.upsertSchedules(rows)
                    }

                    RecurrenceScope.ALL -> {
                        val earliest = series.minOf { it.startAt.atZone(zone).toLocalDate() }
                        val selectedDate = old.startAt.atZone(zone).toLocalDate()
                        val deltaDays = ChronoUnit.DAYS.between(selectedDate, draft.date)
                        val anchor = earliest.plusDays(deltaDays)
                        val until = if (draft.recurrenceRule == RecurrenceRule.NONE) {
                            null
                        } else {
                            draft.recurrenceUntil?.let {
                                if (it == old.recurrenceUntil) it.plusDays(deltaDays) else it
                            }
                        }
                        val shifted = draft.copy(date = anchor, recurrenceUntil = until)
                        softDelete(series, now)
                        val rows = buildRows(
                            draft = shifted,
                            anchorDate = anchor,
                            userId = old.userId,
                            now = now,
                            zone = zone,
                            seriesId = if (draft.recurrenceRule == RecurrenceRule.NONE) null else UUID.randomUUID().toString(),
                        )
                        dao.upsertSchedules(rows)
                    }
                }
            }
        }
    }

    suspend fun delete(id: String, scope: RecurrenceScope? = null) {
        val old = dao.findSchedule(id) ?: return
        val now = Instant.now()
        val ids = if (old.seriesId == null) {
            setOf(old.id)
        } else {
            val series = dao.findSeries(old.seriesId)
            when (scope ?: RecurrenceScope.ALL) {
                RecurrenceScope.ONLY_THIS -> setOf(old.id)
                RecurrenceScope.THIS_AND_FOLLOWING ->
                    series.filter { !it.startAt.isBefore(old.startAt) }.map { it.id }.toSet()
                RecurrenceScope.ALL -> series.map { it.id }.toSet()
            }
        }
        dao.upsertSchedules(
            ids.mapNotNull { idToDelete ->
                val row = if (idToDelete == old.id) old else dao.findSchedule(idToDelete)
                row?.copy(deletedAt = now, updatedAt = now)
            }
        )
    }

    private fun buildRows(
        draft: ScheduleDraft,
        anchorDate: LocalDate,
        userId: String,
        now: Instant,
        zone: ZoneId,
        seriesId: String?,
        keepIdForFirst: String? = null,
        createdAt: Instant = now,
    ): List<ScheduleEntity> {
        val anchored = draft.copy(date = anchorDate)
        return occurrences(anchored, zone).mapIndexed { index, occurrence ->
            ScheduleEntity(
                id = if (index == 0 && keepIdForFirst != null) keepIdForFirst else UUID.randomUUID().toString(),
                userId = userId,
                seriesId = seriesId,
                categoryId = anchored.categoryId,
                title = anchored.title.trim(),
                description = anchored.description.trim(),
                location = anchored.location.trim(),
                startAt = occurrence.startAt,
                endAt = occurrence.endAt,
                color = anchored.color,
                recurrenceRule = if (seriesId == null) RecurrenceRule.NONE else anchored.recurrenceRule,
                recurrenceUntil = if (seriesId == null) null else anchored.recurrenceUntil,
                createdAt = if (index == 0) createdAt else now,
                updatedAt = now,
                version = 0,
            )
        }
    }

    private fun singleRow(
        draft: ScheduleDraft,
        old: ScheduleEntity,
        seriesId: String?,
        rule: RecurrenceRule,
        until: LocalDate?,
        now: Instant,
        zone: ZoneId,
    ): ScheduleEntity = old.copy(
        seriesId = seriesId,
        categoryId = draft.categoryId,
        title = draft.title.trim(),
        description = draft.description.trim(),
        location = draft.location.trim(),
        startAt = draft.date.atTime(draft.startTime).atZone(zone).toInstant(),
        endAt = draft.date.atTime(draft.endTime).atZone(zone).toInstant(),
        color = draft.color,
        recurrenceRule = rule,
        recurrenceUntil = until,
        updatedAt = now,
    )

    private suspend fun softDelete(rows: List<ScheduleEntity>, now: Instant) {
        if (rows.isEmpty()) return
        dao.upsertSchedules(rows.map { it.copy(deletedAt = now, updatedAt = now) })
    }
}

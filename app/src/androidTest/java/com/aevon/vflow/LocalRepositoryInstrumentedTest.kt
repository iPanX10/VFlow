package com.aevon.vflow

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aevon.vflow.data.AppDatabase
import com.aevon.vflow.data.CategoryRepository
import com.aevon.vflow.data.NoteRepository
import com.aevon.vflow.data.ScheduleRepository
import com.aevon.vflow.data.TaskRepository
import com.aevon.vflow.domain.NoteDraft
import com.aevon.vflow.domain.Priority
import com.aevon.vflow.domain.RecurrenceRule
import com.aevon.vflow.domain.RecurrenceScope
import com.aevon.vflow.domain.ScheduleDraft
import com.aevon.vflow.domain.TaskDraft
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalRepositoryInstrumentedTest {
    private lateinit var db: AppDatabase
    private lateinit var schedules: ScheduleRepository
    private lateinit var notes: NoteRepository
    private lateinit var categories: CategoryRepository
    private lateinit var tasks: TaskRepository

    private val zone = ZoneId.of("Asia/Jakarta")
    private val monday = LocalDate.of(2027, 1, 4)

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        schedules = ScheduleRepository(db.dao())
        notes = NoteRepository(db.dao())
        categories = CategoryRepository(db.dao())
        tasks = TaskRepository(db.dao())
        categories.ensureDefaults()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun personalId(): String =
        categories.observe().first().first { it.name == "Personal" }.id

    private suspend fun academicId(): String =
        categories.observe().first().first { it.name == "Academic" }.id

    private fun draft(
        date: LocalDate = monday,
        title: String = "Praktikum",
        start: LocalTime = LocalTime.of(8, 0),
        end: LocalTime = LocalTime.of(10, 0),
        categoryId: String,
        rule: RecurrenceRule = RecurrenceRule.NONE,
        until: LocalDate? = null,
    ) = ScheduleDraft(
        title = title,
        categoryId = categoryId,
        date = date,
        startTime = start,
        endTime = end,
        recurrenceRule = rule,
        recurrenceUntil = until,
    )

    @Test
    fun weeklyScheduleMaterialisesAndSharesSeriesId() = runBlocking {
        schedules.save(
            null,
            draft(categoryId = personalId(), rule = RecurrenceRule.WEEKLY, until = monday.plusWeeks(2)),
            zone = zone,
        )
        val rows = schedules.observe().first()
        assertEquals(3, rows.size)
        assertEquals(1, rows.mapNotNull { it.seriesId }.distinct().size)
        assertEquals(listOf(monday, monday.plusWeeks(1), monday.plusWeeks(2)), rows.map { it.startAt.atZone(zone).toLocalDate() })
        assertTrue(rows.all { it.recurrenceRule == RecurrenceRule.WEEKLY })
    }

    @Test
    fun conflictWarnsButStillAllowsSaveAndBackToBackDoesNotConflict() = runBlocking {
        val personal = personalId()
        schedules.save(null, draft(categoryId = personal), zone = zone)
        val second = draft(start = LocalTime.of(9, 0), end = LocalTime.of(11, 0), categoryId = personal)
        assertTrue(schedules.findConflicts(null, second, null, zone).isNotEmpty())
        schedules.save(null, second, zone = zone)
        assertEquals(2, schedules.observe().first().size)

        val backToBack = draft(start = LocalTime.of(10, 0), end = LocalTime.of(12, 0), categoryId = personal)
        assertTrue(schedules.findConflicts(null, backToBack, null, zone).isEmpty())
        schedules.save(null, backToBack, zone = zone)
        assertEquals(3, schedules.observe().first().size)
    }

    @Test
    fun editOnlyThisDetachesThatOccurrence() = runBlocking {
        val personal = personalId()
        val until = monday.plusWeeks(2)
        schedules.save(null, draft(categoryId = personal, rule = RecurrenceRule.WEEKLY, until = until), zone = zone)
        val original = schedules.observe().first()
        val second = original[1]
        schedules.save(
            second.id,
            draft(date = monday.plusWeeks(1), title = "Hanya ini", categoryId = personal, rule = RecurrenceRule.WEEKLY, until = until),
            scope = RecurrenceScope.ONLY_THIS,
            zone = zone,
        )
        val rows = schedules.observe().first()
        assertEquals(3, rows.size)
        val changed = rows.first { it.id == second.id }
        assertEquals("Hanya ini", changed.title)
        assertNull(changed.seriesId)
        assertEquals(RecurrenceRule.NONE, changed.recurrenceRule)
        assertEquals(2, rows.count { it.seriesId != null })
    }

    @Test
    fun editAllShiftsEveryOccurrenceAndUntil() = runBlocking {
        val personal = personalId()
        val until = monday.plusWeeks(2)
        schedules.save(null, draft(categoryId = personal, rule = RecurrenceRule.WEEKLY, until = until), zone = zone)
        val second = schedules.observe().first()[1]
        schedules.save(
            second.id,
            draft(
                date = monday.plusWeeks(1).plusDays(1),
                title = "Semua bergeser",
                categoryId = personal,
                rule = RecurrenceRule.WEEKLY,
                until = until,
            ),
            scope = RecurrenceScope.ALL,
            zone = zone,
        )
        val rows = schedules.observe().first()
        assertEquals(3, rows.size)
        assertTrue(rows.all { it.title == "Semua bergeser" })
        assertEquals(
            listOf(monday.plusDays(1), monday.plusDays(8), monday.plusDays(15)),
            rows.map { it.startAt.atZone(zone).toLocalDate() },
        )
    }

    @Test
    fun deleteFollowingKeepsEarlierOccurrences() = runBlocking {
        val personal = personalId()
        schedules.save(
            null,
            draft(categoryId = personal, rule = RecurrenceRule.WEEKLY, until = monday.plusWeeks(2)),
            zone = zone,
        )
        val second = schedules.observe().first()[1]
        schedules.delete(second.id, RecurrenceScope.THIS_AND_FOLLOWING)
        val rows = schedules.observe().first()
        assertEquals(listOf(monday), rows.map { it.startAt.atZone(zone).toLocalDate() })
    }

    @Test
    fun blankNoteIsNotSavedAndClearingExistingNoteRemovesIt() = runBlocking {
        val personal = personalId()
        notes.save("note-1", NoteDraft("   ", "\n", personal))
        assertTrue(notes.observe().first().isEmpty())

        notes.save("note-1", NoteDraft("Ide", "Isi catatan", personal))
        val saved = notes.observe().first().single()
        assertEquals("Ide", saved.title)
        assertEquals("Isi catatan", saved.content)
        assertFalse(saved.isPinned)

        notes.togglePinned("note-1")
        assertTrue(notes.observe().first().single().isPinned)

        notes.save("note-1", NoteDraft("", "", personal))
        assertTrue(notes.observe().first().isEmpty())
    }

    @Test
    fun changingCategoryWeightRecalculatesOnlyAutomaticTasks() = runBlocking {
        val academic = academicId()
        val now = Instant.now()
        val dueDate = now.atZone(zone).toLocalDate().plusDays(2)
        tasks.save(
            null,
            TaskDraft(
                title = "Laporan",
                categoryId = academic,
                dueDate = dueDate,
                dueTime = LocalTime.of(23, 59),
            ),
        )
        assertEquals(Priority.URGENT, tasks.observe().first().single().priority)

        assertNull(categories.save(academic, "Academic", 0xFF7775F5, 0))
        tasks.refreshPriorities()
        assertEquals(Priority.HIGH, tasks.observe().first().single().priority)
    }

    @Test
    fun customCategoryValidationAndInUseProtection() = runBlocking {
        assertEquals("Nama kategori wajib diisi", categories.save(null, "  ", 0xFF5CD6E8, 10))
        assertNull(categories.save(null, "Kesehatan", 0xFF55C99A, 12))
        val custom = categories.observe().first().single { it.name == "Kesehatan" }
        assertEquals("Nama kategori sudah dipakai", categories.save(null, "kesehatan", 0xFF5CD6E8, 10))

        notes.save("note-cat", NoteDraft("Catatan", "Isi", custom.id))
        assertNotNull(categories.delete(custom.id))
        assertEquals("Kategori bawaan tidak dapat dihapus", categories.delete(academicId()))

        notes.delete("note-cat")
        assertNull(categories.delete(custom.id))
        assertTrue(categories.observe().first().none { it.id == custom.id })
    }
}

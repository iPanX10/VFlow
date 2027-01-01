package com.aevon.vflow.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aevon.vflow.VFlowApplication
import com.aevon.vflow.data.CategoryRepository
import com.aevon.vflow.data.NoteRepository
import com.aevon.vflow.data.ScheduleRepository
import com.aevon.vflow.data.TaskRepository
import com.aevon.vflow.domain.NoteDraft
import com.aevon.vflow.domain.RecurrenceScope
import com.aevon.vflow.domain.ScheduleConflict
import com.aevon.vflow.domain.ScheduleDraft
import com.aevon.vflow.domain.TaskDraft
import com.aevon.vflow.domain.TaskStatus
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * One activity-scoped ViewModel feeds the five tabs and their editors. All
 * reads are backed by Room/Flow so every screen reacts to the same local data,
 * including when offline.
 */
class VFlowViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = (app as VFlowApplication).database.dao()
    private val taskRepo = TaskRepository(dao)
    private val scheduleRepo = ScheduleRepository(dao)
    private val noteRepo = NoteRepository(dao)
    private val categoryRepo = CategoryRepository(dao)

    val tasks = taskRepo.observe()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categories = taskRepo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val schedules = scheduleRepo.observe()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val notes = noteRepo.observe()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            categoryRepo.ensureDefaults()
            taskRepo.refreshPriorities()
        }
        // Deadlines roll over while the app stays open. WorkManager will take
        // over this periodic refresh once background sync is introduced.
        viewModelScope.launch {
            while (isActive) {
                delay(60_000)
                taskRepo.refreshPriorities()
            }
        }
    }

    fun refreshPriorities() {
        viewModelScope.launch { taskRepo.refreshPriorities() }
    }

    fun saveTask(id: String?, draft: TaskDraft, status: TaskStatus) {
        viewModelScope.launch {
            taskRepo.save(id, draft)
            if (id != null) taskRepo.setStatus(id, status)
        }
    }

    fun setTaskStatus(id: String, status: TaskStatus) {
        viewModelScope.launch { taskRepo.setStatus(id, status) }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch { taskRepo.delete(id) }
    }

    fun restoreTask(id: String) {
        viewModelScope.launch { taskRepo.restore(id) }
    }

    suspend fun scheduleConflicts(
        id: String?,
        draft: ScheduleDraft,
        scope: RecurrenceScope?,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<ScheduleConflict> = scheduleRepo.findConflicts(id, draft, scope, zone)

    suspend fun saveSchedule(
        id: String?,
        draft: ScheduleDraft,
        scope: RecurrenceScope?,
        zone: ZoneId = ZoneId.systemDefault(),
    ) = scheduleRepo.save(id, draft, scope, zone)

    suspend fun deleteSchedule(
        id: String,
        scope: RecurrenceScope? = null,
    ) = scheduleRepo.delete(id, scope)

    fun saveNote(id: String, draft: NoteDraft) {
        viewModelScope.launch { noteRepo.save(id, draft) }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch { noteRepo.delete(id) }
    }

    fun toggleNotePinned(id: String) {
        viewModelScope.launch { noteRepo.togglePinned(id) }
    }

    suspend fun saveCategory(
        id: String?,
        name: String,
        color: Long,
        weight: Int,
    ): String? {
        val error = categoryRepo.save(id, name, color, weight)
        if (error == null) taskRepo.refreshPriorities()
        return error
    }

    suspend fun deleteCategory(id: String): String? = categoryRepo.delete(id)
}

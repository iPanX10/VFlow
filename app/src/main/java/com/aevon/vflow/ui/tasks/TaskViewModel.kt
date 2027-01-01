package com.aevon.vflow.ui.tasks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aevon.vflow.data.AppDatabase
import com.aevon.vflow.data.TaskEntity
import com.aevon.vflow.data.TaskRepository
import com.aevon.vflow.domain.TaskDraft
import com.aevon.vflow.domain.TaskStatus
import java.time.Instant
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = TaskRepository(AppDatabase.create(app).taskDao())

    private val order = compareBy<TaskEntity> { it.status >= TaskStatus.COMPLETED }
        .thenByDescending { it.priority }
        .thenBy(nullsLast<Instant>()) { it.dueAt }

    val tasks = repo.observe()
        .map { it.sortedWith(order) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categories = repo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            repo.ensureDefaultCategories()
            repo.refreshPriorities()
        }
    }

    fun save(id: String?, draft: TaskDraft, status: TaskStatus) {
        viewModelScope.launch {
            repo.save(id, draft)
            if (id != null) repo.setStatus(id, status)
        }
    }

    fun setStatus(id: String, status: TaskStatus) {
        viewModelScope.launch { repo.setStatus(id, status) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repo.delete(id) }
    }

    fun restore(id: String) {
        viewModelScope.launch { repo.restore(id) }
    }
}
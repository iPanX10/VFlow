package com.aevon.vflow.data

import com.aevon.vflow.domain.TaskDraft
import com.aevon.vflow.domain.TaskStatus
import com.aevon.vflow.domain.autoPriority
import com.aevon.vflow.domain.canMove
import com.aevon.vflow.domain.dueInstant
import com.aevon.vflow.domain.validate
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.first

class TaskRepository(private val dao: VFlowDao) {
    fun observe() = dao.observe()

    fun observeCategories() = dao.observeCategories()

    suspend fun ensureDefaultCategories() =
        dao.insertCategories(defaultCategories(Instant.now()))

    suspend fun save(id: String?, draft: TaskDraft) {
        require(validate(draft).isEmpty())
        val now = Instant.now()
        val old = id?.let { dao.findTask(it) }
        val dueAt = dueInstant(draft.dueDate, draft.dueTime, ZoneId.systemDefault())
        val closed = old?.status == TaskStatus.COMPLETED || old?.status == TaskStatus.CANCELLED
        val priority = draft.manualPriority
            ?: if (closed) old!!.priority
            else autoPriority(dueAt, weightOf(draft.categoryId), now)
        val mode = if (draft.manualPriority == null) PriorityMode.AUTO else PriorityMode.MANUAL

        val task = old?.copy(
            categoryId = draft.categoryId,
            title = draft.title.trim(),
            description = draft.description,
            priority = priority,
            priorityMode = mode,
            dueAt = dueAt,
            updatedAt = now,
        ) ?: TaskEntity(
            categoryId = draft.categoryId,
            title = draft.title.trim(),
            description = draft.description,
            priority = priority,
            priorityMode = mode,
            dueAt = dueAt,
            createdAt = now,
            updatedAt = now,
        )
        dao.upsertTask(task)
    }

    suspend fun setStatus(id: String, status: TaskStatus) {
        val old = dao.findTask(id) ?: return
        if (!canMove(old.status, status)) return
        val now = Instant.now()
        val recalculate = status == TaskStatus.TODO && old.priorityMode == PriorityMode.AUTO
        dao.upsertTask(
            old.copy(
                status = status,
                priority = if (recalculate) {
                    autoPriority(old.dueAt, weightOf(old.categoryId), now)
                } else {
                    old.priority
                },
                completedAt = if (status == TaskStatus.COMPLETED) now else null,
                updatedAt = now,
            )
        )
    }

    suspend fun refreshPriorities() {
        val now = Instant.now()
        dao.observe().first()
            .filter { it.priorityMode == PriorityMode.AUTO }
            .filter { it.status == TaskStatus.TODO || it.status == TaskStatus.IN_PROGRESS }
            .forEach { task ->
                val priority = autoPriority(task.dueAt, weightOf(task.categoryId), now)
                if (priority != task.priority) {
                    dao.upsertTask(task.copy(priority = priority, updatedAt = now))
                }
            }
    }

    suspend fun delete(id: String) = setDeleted(id, Instant.now())

    suspend fun restore(id: String) = setDeleted(id, null)

    private suspend fun setDeleted(id: String, deletedAt: Instant?) {
        val old = dao.findTask(id) ?: return
        dao.upsertTask(old.copy(deletedAt = deletedAt, updatedAt = Instant.now()))
    }

    private suspend fun weightOf(categoryId: String) =
        dao.findCategory(categoryId)?.priorityWeight ?: 10
}

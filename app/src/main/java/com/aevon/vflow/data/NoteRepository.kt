package com.aevon.vflow.data

import com.aevon.vflow.domain.NoteDraft
import com.aevon.vflow.domain.isBlankNote
import com.aevon.vflow.domain.validateNote
import java.time.Instant
import kotlinx.coroutines.flow.map

class NoteRepository(private val dao: VFlowDao) {
    fun observe() = dao.observeNotes()

    /**
     * Notes are autosaved by the editor. A note with no title and no content is
     * never persisted; clearing an existing note soft-deletes it instead.
     */
    suspend fun save(id: String, draft: NoteDraft) {
        require(validateNote(draft).isEmpty()) { "Note draft is invalid" }
        val now = Instant.now()
        val old = dao.findNote(id)
        if (isBlankNote(draft)) {
            if (old != null && old.deletedAt == null) {
                dao.upsertNote(old.copy(deletedAt = now, updatedAt = now))
            }
            return
        }
        val saved = old?.copy(
            categoryId = draft.categoryId,
            title = draft.title.trim(),
            content = draft.content,
            isPinned = draft.isPinned,
            updatedAt = now,
            deletedAt = null,
        ) ?: NoteEntity(
            id = id,
            categoryId = draft.categoryId,
            title = draft.title.trim(),
            content = draft.content,
            isPinned = draft.isPinned,
            createdAt = now,
            updatedAt = now,
        )
        dao.upsertNote(saved)
    }

    suspend fun delete(id: String) {
        val old = dao.findNote(id) ?: return
        val now = Instant.now()
        dao.upsertNote(old.copy(deletedAt = now, updatedAt = now))
    }

    suspend fun togglePinned(id: String) {
        val old = dao.findNote(id) ?: return
        if (old.deletedAt != null) return
        dao.upsertNote(old.copy(isPinned = !old.isPinned, updatedAt = Instant.now()))
    }
}

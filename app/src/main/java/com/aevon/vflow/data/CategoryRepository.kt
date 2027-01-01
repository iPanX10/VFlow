package com.aevon.vflow.data

import java.time.Instant
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.first

class CategoryRepository(private val dao: VFlowDao) {
    fun observe() = dao.observeCategories()

    suspend fun ensureDefaults() {
        dao.insertCategories(defaultCategories(Instant.now()))
    }

    /**
     * Returns null on success or a user-facing validation message. Default
     * categories keep their identity and colour; only their weight is editable.
     */
    suspend fun save(
        id: String?,
        name: String,
        color: Long,
        weight: Int,
    ): String? {
        if (weight !in 0..30) return "Bobot harus berada di antara 0 dan 30"
        val old = id?.let { dao.findCategory(it) }
        if (old != null && old.deletedAt == null && old.isDefault) {
            dao.upsertCategory(old.copy(priorityWeight = weight, updatedAt = Instant.now()))
            return null
        }
        val clean = name.trim()
        if (clean.isEmpty()) return "Nama kategori wajib diisi"
        if (clean.length > 40) return "Nama kategori maksimal 40 karakter"
        val existing = dao.observeCategories().first()
        if (existing.any { it.id != id && it.name.lowercase(Locale.ROOT) == clean.lowercase(Locale.ROOT) }) {
            return "Nama kategori sudah dipakai"
        }
        val now = Instant.now()
        val saved = old?.copy(
            name = clean,
            color = color,
            priorityWeight = weight,
            updatedAt = now,
            deletedAt = null,
        ) ?: CategoryEntity(
            id = UUID.randomUUID().toString(),
            name = clean,
            color = color,
            isDefault = false,
            priorityWeight = weight,
            createdAt = now,
            updatedAt = now,
        )
        dao.upsertCategory(saved)
        return null
    }

    /** Returns null on success, or an explanation when deletion is not allowed. */
    suspend fun delete(id: String): String? {
        val old = dao.findCategory(id) ?: return "Kategori tidak ditemukan"
        if (old.isDefault) return "Kategori bawaan tidak dapat dihapus"
        val used = dao.countTasksInCategory(id) + dao.countSchedulesInCategory(id) +
            dao.countNotesInCategory(id)
        if (used > 0) return "Kategori masih dipakai oleh $used data"
        val now = Instant.now()
        dao.upsertCategory(old.copy(deletedAt = now, updatedAt = now))
        return null
    }
}

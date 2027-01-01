package com.aevon.vflow.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aevon.vflow.domain.Priority
import com.aevon.vflow.domain.RecurrenceRule
import com.aevon.vflow.domain.TaskStatus
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

const val LOCAL_USER = "local"

enum class PriorityMode { AUTO, MANUAL }

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = LOCAL_USER,
    val name: String,
    val color: Long,
    val isDefault: Boolean,
    val priorityWeight: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
)

@Entity(
    tableName = "tasks",
    indices = [Index("userId", "dueAt", "status"), Index("userId", "updatedAt")],
)
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = LOCAL_USER,
    val categoryId: String,
    val title: String,
    val description: String,
    val priority: Priority,
    val priorityMode: PriorityMode,
    val status: TaskStatus = TaskStatus.TODO,
    val dueAt: Instant?,
    val completedAt: Instant? = null,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
)

/**
 * A schedule occurrence. Recurring schedules are materialised into one row per
 * occurrence (bounded by [recurrenceRule] and [recurrenceUntil]) and grouped by
 * [seriesId]. Keeping occurrences as rows makes calendar queries and conflict
 * checks straightforward while staying offline.
 */
@Entity(
    tableName = "schedules",
    indices = [
        Index("userId", "startAt"),
        Index("userId", "updatedAt"),
        Index("seriesId"),
    ],
)
data class ScheduleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = LOCAL_USER,
    val seriesId: String? = null,
    val categoryId: String,
    val title: String,
    val description: String = "",
    val location: String = "",
    val startAt: Instant,
    val endAt: Instant,
    val color: Long? = null,
    val recurrenceRule: RecurrenceRule = RecurrenceRule.NONE,
    val recurrenceUntil: LocalDate? = null,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
)

@Entity(
    tableName = "notes",
    indices = [
        Index("userId", "updatedAt"),
        Index("userId", "categoryId"),
    ],
)
data class NoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = LOCAL_USER,
    val categoryId: String,
    val title: String,
    val content: String,
    val isPinned: Boolean = false,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
)

fun defaultCategories(now: Instant): List<CategoryEntity> = listOf(
    Triple("Academic", 0xFF7775F5, 20),
    Triple("Professional", 0xFF55C99A, 20),
    Triple("Organization", 0xFFF2B866, 10),
    Triple("Personal", 0xFFA49AFF, 0),
).mapIndexed { index, (name, color, weight) ->
    CategoryEntity(
        id = "00000000-0000-0000-0000-00000000000${index + 1}",
        name = name,
        color = color,
        isDefault = true,
        priorityWeight = weight,
        createdAt = now,
        updatedAt = now,
    )
}

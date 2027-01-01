package com.aevon.vflow.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class TaskStatus { TODO, IN_PROGRESS, COMPLETED, CANCELLED }

data class TaskDraft(
    val title: String,
    val description: String = "",
    val categoryId: String,
    val manualPriority: Priority? = null,
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
)

fun validate(d: TaskDraft): Map<String, String> = buildMap {
    val title = d.title.trim()
    if (title.isEmpty()) put("title", "Judul wajib diisi")
    else if (title.length > 100) put("title", "Maksimal 100 karakter")
    if (d.description.length > 2000) put("description", "Maksimal 2000 karakter")
}

fun dueInstant(date: LocalDate?, time: LocalTime?, zone: ZoneId): Instant? =
    date?.atTime(time ?: LocalTime.of(23, 59))?.atZone(zone)?.toInstant()

fun canMove(from: TaskStatus, to: TaskStatus): Boolean = when (from) {
    TaskStatus.TODO, TaskStatus.IN_PROGRESS -> to != from
    TaskStatus.COMPLETED, TaskStatus.CANCELLED -> to == TaskStatus.TODO
}
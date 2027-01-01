package com.aevon.vflow.domain

import java.time.Duration
import java.time.Instant

enum class Priority { LOW, MEDIUM, HIGH, URGENT }

private const val CATEGORY_IMPORTANCE_MULTIPLIER = 6

fun autoPriority(dueAt: Instant?, categoryImportance: Int, now: Instant): Priority {
    val score = deadlinePoints(dueAt, now) + categoryImportance * CATEGORY_IMPORTANCE_MULTIPLIER
    return when {
        score >= 70 -> Priority.URGENT
        score >= 50 -> Priority.HIGH
        score >= 30 -> Priority.MEDIUM
        else -> Priority.LOW
    }
}

private fun deadlinePoints(dueAt: Instant?, now: Instant): Int {
    if (dueAt == null) return 0
    val left = Duration.between(now, dueAt)
    return when {
        left <= Duration.ofHours(24) -> 70
        left <= Duration.ofDays(3) -> 50
        left <= Duration.ofDays(7) -> 30
        else -> 10
    }
}
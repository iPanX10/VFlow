package com.aevon.vflow.ui.tasks

import androidx.compose.ui.graphics.Color
import com.aevon.vflow.domain.Priority
import com.aevon.vflow.domain.TaskStatus
import com.aevon.vflow.ui.theme.ErrorRed
import com.aevon.vflow.ui.theme.Indigo
import com.aevon.vflow.ui.theme.Success
import com.aevon.vflow.ui.theme.TextSecondary
import com.aevon.vflow.ui.theme.Warning

fun Priority.label(): String = when (this) {
    Priority.LOW -> "Rendah"
    Priority.MEDIUM -> "Sedang"
    Priority.HIGH -> "Tinggi"
    Priority.URGENT -> "Mendesak"
}

fun Priority.tint(): Color = when (this) {
    Priority.LOW -> TextSecondary
    Priority.MEDIUM -> Indigo
    Priority.HIGH -> Warning
    Priority.URGENT -> ErrorRed
}

fun TaskStatus.label(): String = when (this) {
    TaskStatus.TODO -> "Belum mulai"
    TaskStatus.IN_PROGRESS -> "Dikerjakan"
    TaskStatus.COMPLETED -> "Selesai"
    TaskStatus.CANCELLED -> "Dibatalkan"
}

fun TaskStatus.tint(): Color = when (this) {
    TaskStatus.TODO -> TextSecondary
    TaskStatus.IN_PROGRESS -> Indigo
    TaskStatus.COMPLETED -> Success
    TaskStatus.CANCELLED -> ErrorRed
}

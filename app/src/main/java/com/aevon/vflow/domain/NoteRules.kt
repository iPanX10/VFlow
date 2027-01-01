package com.aevon.vflow.domain

data class NoteDraft(
    val title: String,
    val content: String,
    val categoryId: String,
    val isPinned: Boolean = false,
)

fun validateNote(d: NoteDraft): Map<String, String> = buildMap {
    if (d.title.length > 100) put("title", "Maksimal 100 karakter")
    if (d.content.length > 10_000) put("content", "Maksimal 10.000 karakter")
}

fun isBlankNote(d: NoteDraft): Boolean = d.title.isBlank() && d.content.isBlank()

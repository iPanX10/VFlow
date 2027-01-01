package com.aevon.vflow.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aevon.vflow.data.CategoryEntity
import com.aevon.vflow.data.NoteEntity
import com.aevon.vflow.domain.NoteDraft
import com.aevon.vflow.ui.theme.ErrorRed
import java.util.UUID
import kotlinx.coroutines.delay

private const val PERSONAL_CATEGORY_ID = "00000000-0000-0000-0000-000000000004"

@Composable
fun NoteEditor(
    note: NoteEntity?,
    categories: List<CategoryEntity>,
    onSave: (String, NoteDraft) -> Unit,
    onDelete: (String) -> Unit,
    onDone: () -> Unit,
) {
    val noteId = rememberSaveable(note?.id) { note?.id ?: UUID.randomUUID().toString() }
    var title by rememberSaveable(noteId) { mutableStateOf(note?.title ?: "") }
    var content by rememberSaveable(noteId) { mutableStateOf(note?.content ?: "") }
    var categoryId by rememberSaveable(noteId) {
        mutableStateOf(
            note?.categoryId ?: categories.firstOrNull { it.id == PERSONAL_CATEGORY_ID }?.id
                ?: categories.firstOrNull()?.id ?: PERSONAL_CATEGORY_ID
        )
    }
    var pinned by rememberSaveable(noteId) { mutableStateOf(note?.isPinned ?: false) }
    var hydrated by remember(noteId) { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    val latestSave by rememberUpdatedState(onSave)
    val draft = NoteDraft(title, content, categoryId, pinned)
    val latestDraft by rememberUpdatedState(draft)

    fun flush() {
        val current = latestDraft
        if (current.title.isNotBlank() || current.content.isNotBlank() || note != null) {
            latestSave(noteId, current)
        }
    }

    // Autosave after typing pauses. The first effect run only hydrates the form.
    LaunchedEffect(title, content, categoryId, pinned) {
        if (!hydrated) {
            hydrated = true
            return@LaunchedEffect
        }
        delay(600)
        latestSave(noteId, NoteDraft(title, content, categoryId, pinned))
    }

    BackHandler {
        flush()
        onDone()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (note == null) "Catatan baru" else "Ubah catatan",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Tersimpan otomatis di perangkat",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = {
                flush()
                onDone()
            }) { Text("Selesai") }
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(100) },
            label = { Text("Judul") },
            supportingText = { Text("${title.length}/100") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = content,
            onValueChange = { content = it.take(10_000) },
            label = { Text("Isi catatan") },
            placeholder = { Text("Tulis apa pun yang ingin kamu ingat…") },
            supportingText = { Text("${content.length}/10.000") },
            minLines = 12,
            maxLines = 28,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        FilterChip(
            selected = pinned,
            onClick = { pinned = !pinned },
            label = { Text(if (pinned) "◆ Disematkan" else "◇ Sematkan catatan") },
        )
        Text("Kategori", style = MaterialTheme.typography.titleSmall)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            categories.forEach { category ->
                FilterChip(
                    selected = category.id == categoryId,
                    onClick = { categoryId = category.id },
                    label = { Text(category.name) },
                )
            }
        }
        Text(
            "Catatan kosong tidak disimpan. Catatan berisi hanya akan muncul di daftar setelah autosave.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (title.isNotBlank() || content.isNotBlank() || note != null) {
            OutlinedButton(
                onClick = { showDelete = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Hapus catatan") }
        }
        TextButton(
            onClick = {
                flush()
                onDone()
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Kembali ke daftar") }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Hapus catatan?") },
            text = { Text("Catatan “${title.ifBlank { "Tanpa judul" }}” akan dihapus dari perangkat.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDelete = false
                        onDelete(noteId)
                        onDone()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed),
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Batal") } },
        )
    }
}

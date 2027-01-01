package com.aevon.vflow.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aevon.vflow.data.CategoryEntity
import com.aevon.vflow.data.NoteEntity
import com.aevon.vflow.ui.components.ColorDot
import com.aevon.vflow.ui.components.EmptyState
import com.aevon.vflow.ui.components.StatusBadge
import com.aevon.vflow.ui.components.VFlowCard
import com.aevon.vflow.ui.components.formatDateShort
import com.aevon.vflow.ui.components.formatTime
import com.aevon.vflow.ui.components.rememberNow
import com.aevon.vflow.ui.theme.TextSecondary
import com.aevon.vflow.ui.theme.Violet
import com.aevon.vflow.ui.theme.Cyan
import com.aevon.vflow.ui.theme.Amber
import java.time.Instant
import java.time.ZoneId

@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    categories: List<CategoryEntity>,
    onOpenNote: (NoteEntity) -> Unit,
    onAddNote: () -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var categoryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val now = rememberNow(60_000)
    val categoriesById = remember(categories) { categories.associateBy { it.id } }
    val visible = notes.filter { note ->
        (categoryFilter == null || note.categoryId == categoryFilter) &&
            (query.isBlank() || note.title.contains(query.trim(), ignoreCase = true) ||
                note.content.contains(query.trim(), ignoreCase = true))
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "notes-controls") {
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Catatan", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${visible.size} ditampilkan dari ${notes.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari judul atau isi catatan…") },
                    leadingIcon = { Text("⌕", style = MaterialTheme.typography.titleLarge, color = Cyan) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            TextButton(onClick = { query = "" }) { Text("Hapus") }
                        }
                    },
                    singleLine = true,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = categoryFilter == null,
                        onClick = { categoryFilter = null },
                        label = { Text("Semua kategori") },
                    )
                    categories.forEach { category ->
                        FilterChip(
                            selected = categoryFilter == category.id,
                            onClick = { categoryFilter = category.id },
                            label = { Text(category.name) },
                            leadingIcon = { ColorDot(category.color, size = 8.dp) },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        if (visible.isEmpty()) {
            item(key = "notes-empty") {
                VFlowCard {
                    if (notes.isEmpty()) {
                        EmptyState(
                            symbol = "✎",
                            title = "Belum ada catatan",
                            body = "Simpan ide, rangkuman, atau pengingat kecil. Catatan tersimpan otomatis di perangkat.",
                            actionLabel = "Tulis catatan",
                            onAction = onAddNote,
                        )
                    } else {
                        EmptyState(
                            symbol = "⌕",
                            title = "Catatan tidak ditemukan",
                            body = "Tidak ada judul atau isi yang cocok dengan pencarian dan filter ini.",
                            actionLabel = "Reset pencarian",
                            onAction = {
                                query = ""
                                categoryFilter = null
                            },
                        )
                    }
                }
            }
        } else {
            items(visible, key = { it.id }) { note ->
                NoteCard(
                    note = note,
                    category = categoriesById[note.categoryId],
                    now = now,
                    onClick = { onOpenNote(note) },
                    onTogglePin = { onTogglePin(note) },
                )
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: NoteEntity,
    category: CategoryEntity?,
    now: Instant,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
) {
    val accent = Color(category?.color ?: 0xFFA49AFF)
    VFlowCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(accent.copy(alpha = 0.06f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDot(category?.color ?: 0xFF7775F5, size = 8.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    category?.name ?: "Tanpa kategori",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.weight(1f),
                )
                if (note.isPinned) StatusBadge("Disematkan", Amber, symbol = "◆")
            }
            Text(
                note.title.ifBlank { "Tanpa judul" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (note.content.isNotBlank()) {
                Text(
                    note.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    noteTimestamp(note.updatedAt, now),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onTogglePin) {
                    Text(if (note.isPinned) "Lepas pin" else "Pin")
                }
            }
        }
    }
}

private fun noteTimestamp(updatedAt: Instant, now: Instant): String {
    val zone = ZoneId.systemDefault()
    val date = updatedAt.atZone(zone).toLocalDate()
    val today = now.atZone(zone).toLocalDate()
    return if (date == today) "Diubah hari ini, ${formatTime(updatedAt)}"
    else "Diubah ${formatDateShort(date)}, ${formatTime(updatedAt)}"
}

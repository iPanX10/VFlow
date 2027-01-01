package com.aevon.vflow.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aevon.vflow.data.CategoryEntity
import com.aevon.vflow.reminder.ReminderSettings
import com.aevon.vflow.data.NoteEntity
import com.aevon.vflow.data.ScheduleEntity
import com.aevon.vflow.data.TaskEntity
import com.aevon.vflow.ui.components.ColorDot
import com.aevon.vflow.ui.components.SectionTitle
import com.aevon.vflow.ui.components.SelectableColor
import com.aevon.vflow.ui.components.StatusBadge
import com.aevon.vflow.ui.components.VFlowCard
import com.aevon.vflow.ui.theme.AccentPalette
import com.aevon.vflow.ui.theme.ButtonFill
import com.aevon.vflow.ui.theme.ErrorRed
import com.aevon.vflow.ui.theme.Indigo
import com.aevon.vflow.ui.theme.Success
import com.aevon.vflow.ui.theme.TextSecondary
import com.aevon.vflow.ui.theme.Violet
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    tasks: List<TaskEntity>,
    schedules: List<ScheduleEntity>,
    notes: List<NoteEntity>,
    categories: List<CategoryEntity>,
    onSaveCategory: suspend (String?, String, Long, Int) -> String?,
    onDeleteCategory: suspend (String) -> String?,
) {
    var editorOpen by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "profile-title") {
            Text(
                "Profil",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        item(key = "profile-identity") {
            VFlowCard {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier.size(58.dp).clip(CircleShape).background(ButtonFill.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("V", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Violet)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Pengguna VFlow", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Mode lokal · data tersimpan di perangkat ini",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        StatusBadge("Offline-first", Success, symbol = "●")
                    }
                }
            }
        }
        item(key = "profile-stats") {
            VFlowCard {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ProfileMetric(tasks.size.toString(), "Task")
                    ProfileMetric(schedules.size.toString(), "Jadwal")
                    ProfileMetric(notes.size.toString(), "Catatan")
                }
            }
        }
        item(key = "profile-categories") {
            Column {
                SectionTitle(
                    "Kategori & bobot prioritas",
                    actionLabel = "＋ Tambah",
                    onAction = {
                        editingCategory = null
                        editorOpen = true
                    },
                )
                VFlowCard {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        categories.forEachIndexed { index, category ->
                            Surface(
                                onClick = {
                                    editingCategory = category
                                    editorOpen = true
                                },
                                color = Color.Transparent,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    ColorDot(category.color, size = 12.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text(category.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Text(
                                            "Bobot ${category.priorityWeight} · ${if (category.isDefault) "Bawaan" else "Kustom"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                    Text("Ubah ›", style = MaterialTheme.typography.labelLarge, color = Indigo)
                                }
                            }
                            if (index != categories.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                        }
                    }
                }
                Text(
                    "Bobot kategori 0–30 dipakai untuk menghitung ulang prioritas task mode Otomatis. Task dengan prioritas manual tidak ditimpa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        }
        item(key = "profile-reminders") { ReminderSettings() }
        item(key = "profile-data") {
            Column {
                SectionTitle("Data & sinkronisasi")
                VFlowCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        InfoRow("Penyimpanan", "Room · lokal")
                        InfoRow("Sinkronisasi akun", "Belum aktif pada milestone lokal ini")
                        InfoRow("Isolasi data", "Data tersimpan untuk pengguna lokal perangkat")
                    }
                }
            }
        }
        item(key = "profile-preferences") {
            Column {
                SectionTitle("Tampilan & bahasa")
                VFlowCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        InfoRow("Tema", "Dark (default)")
                        InfoRow("Bahasa", "Indonesia")
                        Text(
                            "Pilihan Light/System dan English ditandai untuk tahap berikutnya pada PRD.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }
        item(key = "profile-about") {
            Column {
                SectionTitle("Tentang")
                VFlowCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("VFlow", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Organize Your Life, One Flow at a Time.", style = MaterialTheme.typography.bodySmall, color = Violet)
                        Text(
                            "Versi aplikasi 1.0 · acuan Product Requirements Document v1.2",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Text(
                            "Backend, autentikasi, biometrik, dan sinkronisasi belum termasuk milestone lokal ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }
    }

    if (editorOpen) {
        CategoryDialog(
            category = editingCategory,
            onDismiss = { editorOpen = false },
            onSave = onSaveCategory,
            onDelete = onDeleteCategory,
        )
    }
    message?.let {
        AlertDialog(
            onDismissRequest = { message = null },
            title = { Text("Kategori") },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { message = null }) { Text("Mengerti") } },
        )
    }
}

@Composable
private fun ProfileMetric(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Violet)
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.width(128.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun CategoryDialog(
    category: CategoryEntity?,
    onDismiss: () -> Unit,
    onSave: suspend (String?, String, Long, Int) -> String?,
    onDelete: suspend (String) -> String?,
) {
    val isNew = category == null
    val editableName = isNew || !category.isDefault
    var name by remember(category?.id) { mutableStateOf(category?.name ?: "") }
    var color by remember(category?.id) {
        mutableStateOf(category?.color ?: AccentPalette.getOrElse(2) { 0xFF5CD6E8 })
    }
    var weight by remember(category?.id) { mutableStateOf(category?.priorityWeight ?: 10) }
    var error by remember(category?.id) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (isNew) "Kategori baru" else if (editableName) "Ubah kategori" else "Bobot ${category!!.name}") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(end = 2.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    label = { Text(if (editableName) "Nama kategori" else "Nama kategori bawaan") },
                    enabled = editableName,
                    singleLine = true,
                    supportingText = { Text(if (editableName) "${name.length}/40" else "Tidak dapat diganti") },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (editableName) {
                    Text("Warna", style = MaterialTheme.typography.labelLarge)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        AccentPalette.forEachIndexed { index, value ->
                            SelectableColor(
                                color = value,
                                selected = color == value,
                                description = "Warna kategori ${index + 1}",
                                onClick = { color = value },
                            )
                        }
                    }
                }
                Text("Bobot prioritas: $weight / 30", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = weight.toFloat(),
                    onValueChange = { weight = it.roundToInt() },
                    valueRange = 0f..30f,
                    steps = 29,
                )
                Text(
                    "0 = netral, 30 = paling berpengaruh pada prioritas otomatis. Bawaan: Academic 20, Professional 20, Organization 10, Personal 0.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                error?.let { Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall) }
                if (!isNew && editableName) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed),
                    ) { Text("Hapus kategori") }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        val result = onSave(category?.id, name, color, weight)
                        busy = false
                        if (result == null) onDismiss() else error = result
                    }
                },
                enabled = !busy,
            ) { Text(if (busy) "Menyimpan…" else "Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Batal") }
        },
    )

    if (confirmDelete && category != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus kategori?") },
            text = { Text("“${category.name}” hanya dapat dihapus jika belum dipakai oleh task, jadwal, atau catatan.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        busy = true
                        error = null
                        scope.launch {
                            val result = onDelete(category.id)
                            busy = false
                            if (result == null) onDismiss() else error = result
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed),
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } },
        )
    }
}

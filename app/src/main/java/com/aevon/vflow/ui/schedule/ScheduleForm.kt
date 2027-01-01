package com.aevon.vflow.ui.schedule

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aevon.vflow.data.CategoryEntity
import com.aevon.vflow.data.ScheduleEntity
import com.aevon.vflow.domain.RecurrenceRule
import com.aevon.vflow.domain.RecurrenceScope
import com.aevon.vflow.domain.ScheduleConflict
import com.aevon.vflow.domain.ScheduleDraft
import com.aevon.vflow.domain.validateSchedule
import com.aevon.vflow.ui.components.SelectableColor
import com.aevon.vflow.ui.components.formatDateLong
import com.aevon.vflow.ui.components.formatDateShort
import com.aevon.vflow.ui.components.formatTime
import com.aevon.vflow.ui.components.showDatePicker
import com.aevon.vflow.ui.components.showTimePicker
import com.aevon.vflow.ui.theme.AccentPalette
import com.aevon.vflow.ui.theme.ErrorRed
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.launch

private const val PERSONAL_CATEGORY_ID = "00000000-0000-0000-0000-000000000004"

private val colorNames = listOf(
    "Indigo", "Violet", "Cyan", "Hijau", "Amber", "Koral", "Pink", "Biru langit", "Oranye",
)

@Composable
fun ScheduleForm(
    schedule: ScheduleEntity?,
    categories: List<CategoryEntity>,
    initialDate: LocalDate = LocalDate.now(),
    initialStart: LocalTime? = null,
    initialEnd: LocalTime? = null,
    onCheckConflicts: suspend (ScheduleDraft, RecurrenceScope?) -> List<ScheduleConflict>,
    onSave: suspend (ScheduleDraft, RecurrenceScope?) -> Unit,
    onDelete: suspend (RecurrenceScope?) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val startDefault = initialStart ?: LocalTime.of(8, 0)
    val initial = remember(schedule?.id, initialDate, startDefault) {
        if (schedule != null) {
            val start = schedule.startAt.atZone(zone)
            val end = schedule.endAt.atZone(zone)
            arrayOf(
                start.toLocalDate().toString(),
                start.toLocalTime().toString(),
                end.toLocalTime().toString(),
            )
        } else {
            val end = initialEnd ?: if (startDefault.hour >= 23) LocalTime.of(23, 59) else startDefault.plusHours(1)
            arrayOf(initialDate.toString(), startDefault.toString(), end.toString())
        }
    }
    var title by remember(schedule?.id, initialDate) { mutableStateOf(schedule?.title ?: "") }
    var description by remember(schedule?.id, initialDate) { mutableStateOf(schedule?.description ?: "") }
    var location by remember(schedule?.id, initialDate) { mutableStateOf(schedule?.location ?: "") }
    var categoryId by remember(schedule?.id, initialDate) {
        mutableStateOf(schedule?.categoryId ?: categories.firstOrNull { it.id == PERSONAL_CATEGORY_ID }?.id ?: categories.firstOrNull()?.id ?: PERSONAL_CATEGORY_ID)
    }
    var date by remember(schedule?.id, initialDate) { mutableStateOf(LocalDate.parse(initial[0])) }
    var startTime by remember(schedule?.id, initialDate) { mutableStateOf(LocalTime.parse(initial[1])) }
    var endTime by remember(schedule?.id, initialDate) { mutableStateOf(LocalTime.parse(initial[2])) }
    var recurrence by remember(schedule?.id, initialDate) { mutableStateOf(schedule?.recurrenceRule ?: RecurrenceRule.NONE) }
    var until by remember(schedule?.id, initialDate) { mutableStateOf(schedule?.recurrenceUntil) }
    var color by remember(schedule?.id, initialDate) { mutableStateOf(schedule?.color) }
    var errors by remember { mutableStateOf(emptyMap<String, String>()) }
    var saving by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }

    var pendingDraft by remember { mutableStateOf<ScheduleDraft?>(null) }
    var pendingScope by remember { mutableStateOf<RecurrenceScope?>(null) }
    var showSaveScope by remember { mutableStateOf(false) }
    var conflicts by remember { mutableStateOf<List<ScheduleConflict>?>(null) }
    var showDeleteChoice by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleteScope by remember { mutableStateOf<RecurrenceScope?>(null) }
    val uiScope = rememberCoroutineScope()

    fun buildDraft(): ScheduleDraft = ScheduleDraft(
        title = title,
        categoryId = categoryId,
        date = date,
        startTime = startTime,
        endTime = endTime,
        location = location,
        description = description,
        color = color,
        recurrenceRule = recurrence,
        recurrenceUntil = if (recurrence == RecurrenceRule.NONE) null else until,
    )

    fun persist(draft: ScheduleDraft, scope: RecurrenceScope?) {
        saving = true
        failure = null
        uiScope.launch {
            try {
                onSave(draft, scope)
                onCancel()
            } catch (e: Exception) {
                failure = "Jadwal gagal disimpan. Coba lagi."
                saving = false
            }
        }
    }

    fun checkAndSave(draft: ScheduleDraft, scope: RecurrenceScope?) {
        saving = true
        failure = null
        uiScope.launch {
            try {
                val found = onCheckConflicts(draft, scope)
                if (found.isEmpty()) {
                    onSave(draft, scope)
                    onCancel()
                } else {
                    pendingDraft = draft
                    pendingScope = scope
                    conflicts = found
                    saving = false
                }
            } catch (e: Exception) {
                failure = "Pemeriksaan konflik gagal. Coba lagi."
                saving = false
            }
        }
    }

    BackHandler(enabled = !saving, onBack = onCancel)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (schedule == null) "Jadwal baru" else "Ubah jadwal",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        if (schedule?.seriesId != null) {
            Text(
                "Jadwal berulang · pilih cakupan perubahan saat menyimpan atau menghapus.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 100) title = it },
            label = { Text("Judul") },
            isError = "title" in errors,
            supportingText = { errors["title"]?.let { Text(it) } ?: Text("${title.length}/100") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Kategori", style = MaterialTheme.typography.titleSmall)
        ChipRow {
            categories.forEach { category ->
                FilterChip(
                    selected = category.id == categoryId,
                    onClick = { categoryId = category.id },
                    label = { Text(category.name) },
                )
            }
        }

        Text("Tanggal", style = MaterialTheme.typography.titleSmall)
        OutlinedButton(
            onClick = { showDatePicker(context, date) { date = it } },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(formatDateLong(date)) }

        Text("Waktu", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { showTimePicker(context, startTime) { startTime = it } },
                modifier = Modifier.weight(1f),
            ) { Text("Mulai ${formatTime(startTime)}") }
            OutlinedButton(
                onClick = { showTimePicker(context, endTime) { endTime = it } },
                modifier = Modifier.weight(1f),
            ) { Text("Selesai ${formatTime(endTime)}") }
        }
        errors["time"]?.let {
            Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
        }
        Text(
            "Jadwal lintas tengah malam belum didukung. Buat sebagai dua jadwal terpisah.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("Pengulangan", style = MaterialTheme.typography.titleSmall)
        ChipRow {
            RecurrenceRule.entries.forEach { option ->
                val label = when (option) {
                    RecurrenceRule.NONE -> "Tidak"
                    RecurrenceRule.DAILY -> "Harian"
                    RecurrenceRule.WEEKLY -> "Mingguan"
                    RecurrenceRule.MONTHLY -> "Bulanan"
                }
                FilterChip(
                    selected = recurrence == option,
                    onClick = {
                        recurrence = option
                        if (option != RecurrenceRule.NONE && until == null) until = date.plusMonths(1)
                        if (option == RecurrenceRule.NONE) until = null
                    },
                    label = { Text(label) },
                )
            }
        }
        if (recurrence != RecurrenceRule.NONE) {
            OutlinedButton(
                onClick = { showDatePicker(context, until ?: date.plusMonths(1)) { until = it } },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Berulang sampai ${until?.let(::formatDateShort) ?: "pilih tanggal"}") }
            errors["recurrenceUntil"]?.let {
                Text(it, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(
            "Semua kejadian dibuat lokal sampai tanggal akhir, maksimal 1.000 kejadian.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("Warna", style = MaterialTheme.typography.titleSmall)
        ChipRow {
            FilterChip(
                selected = color == null,
                onClick = { color = null },
                label = { Text("Ikuti kategori") },
            )
            AccentPalette.forEachIndexed { index, value ->
                SelectableColor(
                    color = value,
                    selected = color == value,
                    description = "Warna ${colorNames.getOrElse(index) { "$index" }}",
                    onClick = { color = if (color == value) null else value },
                )
            }
        }

        OutlinedTextField(
            value = location,
            onValueChange = { if (it.length <= 150) location = it },
            label = { Text("Lokasi (opsional)") },
            isError = "location" in errors,
            supportingText = { errors["location"]?.let { Text(it) } ?: Text("${location.length}/150") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = description,
            onValueChange = { if (it.length <= 1_000) description = it },
            label = { Text("Deskripsi (opsional)") },
            isError = "description" in errors,
            supportingText = { errors["description"]?.let { Text(it) } ?: Text("${description.length}/1.000") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        failure?.let { Text(it, color = ErrorRed, style = MaterialTheme.typography.bodyMedium) }
        Button(
            onClick = {
                val draft = buildDraft()
                errors = validateSchedule(draft)
                if (errors.isEmpty()) {
                    if (schedule?.seriesId != null) {
                        pendingDraft = draft
                        showSaveScope = true
                    } else {
                        checkAndSave(draft, null)
                    }
                }
            },
            enabled = !saving,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (saving) "Menyimpan…" else "Simpan") }
        TextButton(onClick = onCancel, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text("Batal") }
        if (schedule != null) {
            OutlinedButton(
                onClick = {
                    if (schedule.seriesId != null) showDeleteChoice = true
                    else {
                        deleteScope = null
                        showDeleteConfirm = true
                    }
                },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
            ) { Text("Hapus jadwal") }
        }
        Text(
            "Tersimpan di perangkat · tetap tersedia tanpa internet.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showSaveScope && pendingDraft != null) {
        ScopeDialog(
            title = "Terapkan perubahan ke…",
            confirmTitle = null,
            onDismiss = { showSaveScope = false },
            onChoose = { chosen ->
                showSaveScope = false
                val draft = pendingDraft
                if (draft != null) checkAndSave(draft, chosen)
            },
        )
    }
    conflicts?.let { found ->
        AlertDialog(
            onDismissRequest = { conflicts = null },
            title = { Text("Jadwal bentrok") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ditemukan ${found.size} benturan waktu dengan jadwal lain:")
                    val zone = ZoneId.systemDefault()
                    found.take(5).forEach { conflict ->
                        val local = conflict.existingStart.atZone(zone)
                        Text(
                            "• ${conflict.existingTitle} — ${formatDateShort(local.toLocalDate())}, " +
                                "${formatTime(conflict.existingStart)}–${formatTime(conflict.existingEnd)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (found.size > 5) Text("…dan ${found.size - 5} benturan lain.", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Kamu tetap boleh menyimpan jadwal ini.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    conflicts = null
                    val draft = pendingDraft
                    if (draft != null) persist(draft, pendingScope)
                }) { Text("Tetap simpan") }
            },
            dismissButton = { TextButton(onClick = { conflicts = null }) { Text("Kembali") } },
        )
    }
    if (showDeleteChoice && schedule != null) {
        ScopeDialog(
            title = "Hapus jadwal berulang",
            confirmTitle = null,
            onDismiss = { showDeleteChoice = false },
            onChoose = { chosen ->
                showDeleteChoice = false
                deleteScope = chosen
                showDeleteConfirm = true
            },
        )
    }
    if (showDeleteConfirm && schedule != null) {
        val label = when (deleteScope) {
            RecurrenceScope.ONLY_THIS -> "kejadian ini saja"
            RecurrenceScope.THIS_AND_FOLLOWING -> "kejadian ini dan berikutnya"
            RecurrenceScope.ALL, null -> if (schedule.seriesId == null) "jadwal ini" else "semua kejadian dalam seri"
        }
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus jadwal?") },
            text = { Text("“${schedule.title}” akan dihapus untuk $label.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    saving = true
                    uiScope.launch {
                        try {
                            onDelete(deleteScope)
                            onCancel()
                        } catch (e: Exception) {
                            failure = "Jadwal gagal dihapus. Coba lagi."
                            saving = false
                        }
                    }
                }, colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed)) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") } },
        )
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun ScopeDialog(
    title: String,
    confirmTitle: String?,
    onDismiss: () -> Unit,
    onChoose: (RecurrenceScope) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ScopeOption("Hanya ini", "Hanya kejadian yang sedang dibuka.", onChoose, RecurrenceScope.ONLY_THIS)
                ScopeOption("Ini dan berikutnya", "Kejadian ini beserta seluruh kejadian sesudahnya.", onChoose, RecurrenceScope.THIS_AND_FOLLOWING)
                ScopeOption("Semua", "Seluruh kejadian dalam seri berulang.", onChoose, RecurrenceScope.ALL)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(confirmTitle ?: "Batal") } },
    )
}

@Composable
private fun ScopeOption(
    title: String,
    body: String,
    onChoose: (RecurrenceScope) -> Unit,
    scope: RecurrenceScope,
) {
    TextButton(
        onClick = { onChoose(scope) },
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

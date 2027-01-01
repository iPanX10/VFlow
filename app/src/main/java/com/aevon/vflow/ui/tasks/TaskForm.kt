package com.aevon.vflow.ui.tasks

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aevon.vflow.data.CategoryEntity
import com.aevon.vflow.data.PriorityMode
import com.aevon.vflow.data.TaskEntity
import com.aevon.vflow.domain.Priority
import com.aevon.vflow.domain.TaskDraft
import com.aevon.vflow.domain.TaskStatus
import com.aevon.vflow.domain.canMove
import com.aevon.vflow.domain.validate
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private const val PERSONAL = "00000000-0000-0000-0000-000000000004"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskForm(
    task: TaskEntity?,
    categories: List<CategoryEntity>,
    onSave: (TaskDraft, TaskStatus) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val due = task?.dueAt?.atZone(ZoneId.systemDefault())
    var title by remember { mutableStateOf(task?.title ?: "") }
    var description by remember { mutableStateOf(task?.description ?: "") }
    var categoryId by remember { mutableStateOf(task?.categoryId ?: PERSONAL) }
    var manual by remember {
        mutableStateOf(if (task?.priorityMode == PriorityMode.MANUAL) task.priority else null)
    }
    var status by remember { mutableStateOf(task?.status ?: TaskStatus.TODO) }
    var date by remember { mutableStateOf(due?.toLocalDate()) }
    var time by remember { mutableStateOf(due?.toLocalTime()) }
    var errors by remember { mutableStateOf(emptyMap<String, String>()) }

    BackHandler(onBack = onCancel)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (task == null) "Task baru" else "Ubah task",
            style = MaterialTheme.typography.headlineSmall,
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Judul") },
            isError = "title" in errors,
            supportingText = { errors["title"]?.let { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Deskripsi") },
            isError = "description" in errors,
            supportingText = { errors["description"]?.let { Text(it) } },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Kategori")
        ChipRow {
            categories.forEach { category ->
                FilterChip(
                    selected = category.id == categoryId,
                    onClick = { categoryId = category.id },
                    label = { Text(category.name) },
                )
            }
        }

        Text("Prioritas")
        ChipRow {
            FilterChip(
                selected = manual == null,
                onClick = { manual = null },
                label = { Text("Otomatis") },
            )
            Priority.entries.forEach { priority ->
                FilterChip(
                    selected = manual == priority,
                    onClick = { manual = priority },
                    label = { Text(priority.name) },
                )
            }
        }

        if (task != null) {
            Text("Status")
            ChipRow {
                TaskStatus.entries.forEach { option ->
                    FilterChip(
                        selected = status == option,
                        enabled = option == task.status || canMove(task.status, option),
                        onClick = { status = option },
                        label = { Text(option.name) },
                    )
                }
            }
        }

        Text("Deadline")
        ChipRow {
            OutlinedButton(onClick = {
                val start = date ?: LocalDate.now()
                DatePickerDialog(
                    context,
                    android.R.style.Theme_Material_Dialog,
                    { _, year, month, day -> date = LocalDate.of(year, month + 1, day) },
                    start.year,
                    start.monthValue - 1,
                    start.dayOfMonth,
                ).show()
            }) { Text(date?.toString() ?: "Pilih tanggal") }

            OutlinedButton(
                enabled = date != null,
                onClick = {
                    val start = time ?: LocalTime.of(23, 59)
                    TimePickerDialog(
                        context,
                        android.R.style.Theme_Material_Dialog,
                        { _, hour, minute -> time = LocalTime.of(hour, minute) },
                        start.hour,
                        start.minute,
                        true,
                    ).show()
                },
            ) { Text(time?.toString() ?: "23:59") }

            if (date != null) {
                TextButton(onClick = {
                    date = null
                    time = null
                }) { Text("Hapus") }
            }
        }

        Button(
            onClick = {
                val draft = TaskDraft(title, description, categoryId, manual, date, time)
                errors = validate(draft)
                if (errors.isEmpty()) onSave(draft, status)
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Simpan") }
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Batal") }
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}
package com.aevon.vflow.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.aevon.vflow.data.TaskEntity
import com.aevon.vflow.domain.TaskStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun TaskListScreen(viewModel: TaskViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    val categories by viewModel.categories.collectAsState()
    var formOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TaskEntity?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    if (formOpen) {
        TaskForm(
            task = editing,
            categories = categories,
            onSave = { draft, status ->
                viewModel.save(editing?.id, draft, status)
                formOpen = false
            },
            onCancel = { formOpen = false },
        )
        return
    }

    Box(Modifier.fillMaxSize()) {
        if (tasks.isEmpty()) {
            Text("Belum ada task", Modifier.align(Alignment.Center))
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(tasks, key = { it.id }) { task ->
                TaskRow(
                    task = task,
                    onClick = {
                        editing = task
                        formOpen = true
                    },
                    onStatus = { viewModel.setStatus(task.id, it) },
                    onDelete = {
                        viewModel.delete(task.id)
                        scope.launch {
                            val result = withTimeoutOrNull(5_000) {
                                snackbar.showSnackbar(
                                    message = "Task dihapus",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Indefinite,
                                )
                            }
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.restore(task.id)
                            }
                        }
                    },
                )
            }
        }
        FloatingActionButton(
            onClick = {
                editing = null
                formOpen = true
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) {
            Text("+", style = MaterialTheme.typography.headlineMedium)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
    }
}

private val dueFormat =
    DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("id-ID"))

@Composable
private fun TaskRow(
    task: TaskEntity,
    onClick: () -> Unit,
    onStatus: (TaskStatus) -> Unit,
    onDelete: () -> Unit,
) {
    val closed = task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED
    val overdue = !closed && task.dueAt?.isBefore(Instant.now()) == true
    val due = task.dueAt?.atZone(ZoneId.systemDefault())?.format(dueFormat) ?: "Tanpa deadline"
    val info = listOfNotNull(
        task.priority.name,
        due,
        if (overdue) "Terlambat" else null,
        if (task.status == TaskStatus.IN_PROGRESS) "Dikerjakan" else null,
        if (task.status == TaskStatus.CANCELLED) "Dibatalkan" else null,
    ).joinToString(" · ")

    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = task.status == TaskStatus.COMPLETED,
                onCheckedChange = {
                    onStatus(if (closed) TaskStatus.TODO else TaskStatus.COMPLETED)
                },
            )
            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (closed) TextDecoration.LineThrough else null,
                )
                Text(
                    info,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overdue) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            TextButton(onClick = onDelete) { Text("Hapus") }
        }
    }
}
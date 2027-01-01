package com.aevon.vflow.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aevon.vflow.data.CategoryEntity
import com.aevon.vflow.data.TaskEntity
import com.aevon.vflow.domain.TaskStatus
import com.aevon.vflow.domain.isActiveTask
import com.aevon.vflow.domain.isOverdue
import com.aevon.vflow.ui.VFlowViewModel
import com.aevon.vflow.ui.components.ColorDot
import com.aevon.vflow.ui.components.EmptyState
import com.aevon.vflow.ui.components.StatusBadge
import com.aevon.vflow.ui.components.VFlowCard
import com.aevon.vflow.ui.components.dayLabel
import com.aevon.vflow.ui.components.formatTime
import com.aevon.vflow.ui.components.rememberNow
import com.aevon.vflow.ui.theme.ErrorRed
import com.aevon.vflow.ui.theme.Indigo
import com.aevon.vflow.ui.theme.TextSecondary
import com.aevon.vflow.ui.theme.Warning
import com.aevon.vflow.ui.theme.Amber
import com.aevon.vflow.ui.theme.Cyan
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private enum class TaskFilter(val label: String) {
    ALL("Semua"),
    ACTIVE("Aktif"),
    TODO("Belum mulai"),
    IN_PROGRESS("Dikerjakan"),
    COMPLETED("Selesai"),
    CANCELLED("Dibatalkan"),
}

private enum class TaskSort(val label: String) {
    PRIORITY("Prioritas"),
    DEADLINE("Tenggat"),
}

@Composable
fun TaskListScreen(
    viewModel: VFlowViewModel,
    onOpenTask: (TaskEntity) -> Unit,
    onAddTask: () -> Unit,
) {
    val tasks by viewModel.tasks.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val now = rememberNow()
    var categoryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var filterName by rememberSaveable { mutableStateOf(TaskFilter.ALL.name) }
    var sortName by rememberSaveable { mutableStateOf(TaskSort.PRIORITY.name) }
    val filter = TaskFilter.valueOf(filterName)
    val sort = TaskSort.valueOf(sortName)
    val categoriesById = remember(categories) { categories.associateBy { it.id } }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val visible = tasks
        .filter { categoryFilter == null || it.categoryId == categoryFilter }
        .filter {
            when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.ACTIVE -> isActiveTask(it)
                TaskFilter.TODO -> it.status == TaskStatus.TODO
                TaskFilter.IN_PROGRESS -> it.status == TaskStatus.IN_PROGRESS
                TaskFilter.COMPLETED -> it.status == TaskStatus.COMPLETED
                TaskFilter.CANCELLED -> it.status == TaskStatus.CANCELLED
            }
        }
        .sortedWith(taskComparator(sort))

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "task-controls") {
                TaskHeader(
                    allTasks = tasks,
                    visibleCount = visible.size,
                    categories = categories,
                    categoryFilter = categoryFilter,
                    onCategoryFilter = { categoryFilter = it },
                    filter = filter,
                    onFilter = { filterName = it.name },
                    sort = sort,
                    onSort = { sortName = it.name },
                )
            }
            if (visible.isEmpty()) {
                item(key = "empty") {
                    VFlowCard {
                        if (tasks.isEmpty()) {
                            EmptyState(
                                symbol = "✓",
                                title = "Belum ada tugas",
                                body = "Catat pekerjaan pertamamu. Prioritas otomatis dihitung dari tenggat dan kategori.",
                                actionLabel = "Tambah tugas",
                                onAction = onAddTask,
                            )
                        } else {
                            EmptyState(
                                symbol = "⌕",
                                title = "Tidak ada tugas yang cocok",
                                body = "Coba ubah filter kategori atau status.",
                                actionLabel = "Reset filter",
                                onAction = {
                                    categoryFilter = null
                                    filterName = TaskFilter.ALL.name
                                },
                            )
                        }
                    }
                }
            } else {
                items(visible, key = { it.id }) { task ->
                    TaskRow(
                        task = task,
                        category = categoriesById[task.categoryId],
                        now = now,
                        onClick = { onOpenTask(task) },
                        onStatus = { viewModel.setTaskStatus(task.id, it) },
                        onDelete = {
                            viewModel.deleteTask(task.id)
                            scope.launch {
                                val result = withTimeoutOrNull(5_000) {
                                    snackbar.showSnackbar(
                                        message = "Tugas dihapus",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Indefinite,
                                    )
                                }
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.restoreTask(task.id)
                                }
                            }
                        },
                    )
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
    }
}

private fun taskComparator(sort: TaskSort): Comparator<TaskEntity> {
    fun closed(task: TaskEntity) =
        task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED
    val byClosed = compareBy<TaskEntity> { closed(it) }
    val byDue = compareBy<TaskEntity> { it.dueAt == null }
        .thenBy(nullsLast<Instant>()) { it.dueAt }
    return when (sort) {
        TaskSort.PRIORITY -> byClosed
            .thenByDescending { it.priority }
            .thenBy { it.dueAt == null }
            .thenBy(nullsLast<Instant>()) { it.dueAt }
            .thenBy { it.title.lowercase() }
        TaskSort.DEADLINE -> byClosed
            .then(byDue)
            .thenByDescending { it.priority }
            .thenBy { it.title.lowercase() }
    }
}

@Composable
private fun TaskHeader(
    allTasks: List<TaskEntity>,
    visibleCount: Int,
    categories: List<CategoryEntity>,
    categoryFilter: String?,
    onCategoryFilter: (String?) -> Unit,
    filter: TaskFilter,
    onFilter: (TaskFilter) -> Unit,
    sort: TaskSort,
    onSort: (TaskSort) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Tugas", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${allTasks.count { isActiveTask(it) }} aktif · ${allTasks.count { isOverdue(it, Instant.now()) }} terlambat",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Text(
                "$visibleCount / ${allTasks.size}",
                style = MaterialTheme.typography.labelLarge,
                color = Cyan,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text("Kategori", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = categoryFilter == null,
                onClick = { onCategoryFilter(null) },
                label = { Text("Semua") },
            )
            categories.forEach { category ->
                FilterChip(
                    selected = categoryFilter == category.id,
                    onClick = { onCategoryFilter(category.id) },
                    label = { Text(category.name) },
                    leadingIcon = { ColorDot(category.color, size = 8.dp) },
                )
            }
        }
        Text("Status", style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.padding(top = 6.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TaskFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { onFilter(option) },
                    label = { Text(option.label) },
                )
            }
        }
        Row(
            Modifier.padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Urutkan", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            TaskSort.entries.forEach { option ->
                FilterChip(
                    selected = sort == option,
                    onClick = { onSort(option) },
                    label = { Text(option.label) },
                    leadingIcon = {
                        Text(
                            if (option == TaskSort.PRIORITY) "↓" else "◷",
                            color = if (option == TaskSort.PRIORITY) Amber else Cyan,
                        )
                    },
                )
            }
        }
    }
}

private val dueFormat =
    DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm", java.util.Locale.forLanguageTag("id-ID"))

@Composable
private fun TaskRow(
    task: TaskEntity,
    category: CategoryEntity?,
    now: Instant,
    onClick: () -> Unit,
    onStatus: (TaskStatus) -> Unit,
    onDelete: () -> Unit,
) {
    val closed = task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED
    val overdue = isOverdue(task, now)
    val accent = category?.color ?: 0xFF7775F5
    val due = task.dueAt?.atZone(ZoneId.systemDefault())?.format(dueFormat) ?: "Tanpa tenggat"

    VFlowCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Color(accent).copy(alpha = 0.045f), RoundedCornerShape(14.dp))
                .padding(start = 4.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Checkbox(
                checked = task.status == TaskStatus.COMPLETED,
                onCheckedChange = {
                    onStatus(if (closed) TaskStatus.TODO else TaskStatus.COMPLETED)
                },
            )
            Column(
                Modifier.weight(1f).padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColorDot(accent, size = 7.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        category?.name ?: "Tanpa kategori",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (closed) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (task.description.isNotBlank()) {
                    Text(
                        task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    if (overdue) "Terlambat · $due" else due,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overdue) ErrorRed else TextSecondary,
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatusBadge(task.priority.label(), task.priority.tint())
                    if (task.status != TaskStatus.TODO) {
                        StatusBadge(task.status.label(), task.status.tint())
                    }
                    if (overdue) StatusBadge("Terlambat", ErrorRed, symbol = "!")
                }
            }
            TextButton(onClick = onDelete) { Text("Hapus", color = ErrorRed) }
        }
    }
}

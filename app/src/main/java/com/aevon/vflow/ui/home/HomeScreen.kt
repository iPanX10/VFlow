package com.aevon.vflow.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aevon.vflow.data.CategoryEntity
import com.aevon.vflow.data.ScheduleEntity
import com.aevon.vflow.data.TaskEntity
import com.aevon.vflow.domain.Priority
import com.aevon.vflow.domain.TaskStatus
import com.aevon.vflow.domain.dailyProgress
import com.aevon.vflow.domain.greetingFor
import com.aevon.vflow.domain.isOverdue
import com.aevon.vflow.domain.pendingDeadlines
import com.aevon.vflow.domain.sevenDaySummary
import com.aevon.vflow.domain.upcomingTasks
import com.aevon.vflow.ui.components.EmptyState
import com.aevon.vflow.ui.components.AccentGlyph
import com.aevon.vflow.ui.components.SectionTitle
import com.aevon.vflow.ui.components.StatusBadge
import com.aevon.vflow.ui.components.VFlowCard
import com.aevon.vflow.ui.components.dayLabel
import com.aevon.vflow.ui.components.formatDateCompact
import com.aevon.vflow.ui.components.formatDateLong
import com.aevon.vflow.ui.components.formatTime
import com.aevon.vflow.ui.components.rememberNow
import com.aevon.vflow.ui.tasks.label
import com.aevon.vflow.ui.tasks.tint
import com.aevon.vflow.ui.theme.ErrorRed
import com.aevon.vflow.ui.theme.Cyan
import com.aevon.vflow.ui.theme.BrandGradient
import com.aevon.vflow.ui.theme.Indigo
import com.aevon.vflow.ui.theme.Success
import com.aevon.vflow.ui.theme.TextPrimary
import com.aevon.vflow.ui.theme.TextSecondary
import com.aevon.vflow.ui.theme.Violet
import com.aevon.vflow.ui.theme.Warning
import com.aevon.vflow.ui.theme.Rose
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    tasks: List<TaskEntity>,
    schedules: List<ScheduleEntity>,
    categories: List<CategoryEntity>,
    onAddSchedule: () -> Unit,
    onAddTask: () -> Unit,
    onAddNote: () -> Unit,
    onOpenSchedule: (ScheduleEntity) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenTasks: () -> Unit,
) {
    val now = rememberNow()
    val zone = ZoneId.systemDefault()
    val today = now.atZone(zone).toLocalDate()
    val todaySchedules = remember(schedules, today, zone) {
        schedules.filter { it.startAt.atZone(zone).toLocalDate() == today }.sortedBy { it.startAt }
    }
    val upcoming = remember(tasks, now) { upcomingTasks(tasks, now) }
    val deadlines = remember(tasks, now) { pendingDeadlines(tasks, now) }
    val progress = remember(tasks, now, zone) { dailyProgress(tasks, now, zone) }
    val animatedFraction by animateFloatAsState(progress.fraction, tween(600), label = "progress")
    val summary = remember(tasks, now) { sevenDaySummary(tasks, now) }
    val categoriesById = remember(categories) { categories.associateBy { it.id } }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            VFlowCard {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(BrandGradient),
                            RoundedCornerShape(18.dp),
                        )
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        formatDateLong(today).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary.copy(alpha = 0.72f),
                    )
                    Text(
                        greetingFor(now.atZone(zone).hour),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        "${todaySchedules.size} jadwal hari ini · ${deadlines.size} tenggat perlu perhatian",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary.copy(alpha = 0.78f),
                    )
                }
            }
        }

        item(key = "quick-actions") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickAction("✓", "Tugas", Success, onAddTask, Modifier.weight(1f))
                QuickAction("◷", "Jadwal", Cyan, onAddSchedule, Modifier.weight(1f))
                QuickAction("✎", "Catatan", Rose, onAddNote, Modifier.weight(1f))
            }
        }

        item(key = "today-schedule") {
            Column {
                SectionTitle(
                    "Jadwal hari ini",
                    actionLabel = if (todaySchedules.isNotEmpty()) "Kalender" else null,
                    onAction = onOpenCalendar,
                )
                VFlowCard {
                    if (todaySchedules.isEmpty()) {
                        EmptyState(
                            symbol = "◷",
                            title = "Hari ini masih lapang",
                            body = "Tambahkan jadwal agar waktumu tetap terlihat.",
                            actionLabel = "Tambah jadwal",
                            onAction = onAddSchedule,
                        )
                    } else {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            todaySchedules.forEach { schedule ->
                                TodayScheduleRow(
                                    schedule = schedule,
                                    category = categoriesById[schedule.categoryId],
                                    now = now,
                                    onClick = { onOpenSchedule(schedule) },
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "pending-deadlines") {
            Column {
                SectionTitle(
                    "Tenggat mendesak",
                    actionLabel = if (deadlines.isNotEmpty()) "Semua" else null,
                    onAction = onOpenTasks,
                )
                VFlowCard {
                    if (deadlines.isEmpty()) {
                        EmptyState(
                            symbol = "✓",
                            title = "Tidak ada tenggat mendesak",
                            body = "Tugas terlambat atau jatuh tempo dalam 24 jam akan muncul di sini.",
                            actionLabel = "Tambah tugas",
                            onAction = onAddTask,
                        )
                    } else {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            deadlines.forEachIndexed { index, task ->
                                DeadlineRow(
                                    task = task,
                                    now = now,
                                    onClick = { onOpenTask(task) },
                                    onToggle = { onToggleTask(task) },
                                )
                                if (index != deadlines.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "upcoming-tasks") {
            Column {
                SectionTitle(
                    "Tugas mendatang",
                    actionLabel = if (upcoming.isNotEmpty()) "Semua" else null,
                    onAction = onOpenTasks,
                )
                VFlowCard {
                    if (upcoming.isEmpty()) {
                        EmptyState(
                            symbol = "▤",
                            title = "Tujuh hari ke depan kosong",
                            body = "Belum ada tugas aktif dengan tenggat dalam 7 hari.",
                            actionLabel = "Tambah tugas",
                            onAction = onAddTask,
                        )
                    } else {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            upcoming.forEachIndexed { index, task ->
                                UpcomingTaskRow(
                                    task = task,
                                    onClick = { onOpenTask(task) },
                                    onToggle = { onToggleTask(task) },
                                )
                                if (index != upcoming.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "daily-progress") {
            Column {
                SectionTitle("Progres hari ini")
                VFlowCard {
                    if (progress.total == 0) {
                        EmptyState(
                            symbol = "◉",
                            title = "Belum ada progres hari ini",
                            body = "Selesaikan tugas yang jatuh tempo hari ini untuk mulai mengisi progres.",
                            actionLabel = "Tambah tugas",
                            onAction = onAddTask,
                        )
                    } else {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "${(progress.fraction * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (progress.fraction >= 0.5f) Success else Violet,
                                )
                                Spacer(Modifier.size(10.dp))
                                Text(
                                    "${progress.completedToday} selesai hari ini · ${progress.dueAndOpen} masih terbuka",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                            }
                            LinearProgressIndicator(
                                progress = { animatedFraction },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                color = if (progress.fraction >= 0.5f) Success else Indigo,
                                trackColor = Indigo.copy(alpha = 0.14f),
                            )
                        }
                    }
                }
            }
        }

        item(key = "productivity") {
            Column {
                SectionTitle("Ringkasan 7 hari")
                VFlowCard {
                    if (summary.completed == 0 && summary.pending == 0 && summary.overdue == 0) {
                        EmptyState(
                            symbol = "↗",
                            title = "Belum ada yang bisa diringkas",
                            body = "Ringkasan tujuh hari terakhir akan muncul setelah kamu mulai menambah tugas.",
                            actionLabel = "Tambah tugas",
                            onAction = onAddTask,
                        )
                    } else {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Metric(summary.completed.toString(), "Selesai", Success)
                            Metric(summary.pending.toString(), "Aktif", Indigo)
                            Metric(summary.overdue.toString(), "Terlambat", if (summary.overdue > 0) ErrorRed else TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAction(
    symbol: String,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VFlowCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AccentGlyph(symbol, accent, size = 36.dp)
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun TodayScheduleRow(
    schedule: ScheduleEntity,
    category: CategoryEntity?,
    now: Instant,
    onClick: () -> Unit,
) {
    val accent = Color(schedule.color ?: category?.color ?: 0xFF7775F5)
    val ongoing = !now.isBefore(schedule.startAt) && now.isBefore(schedule.endAt)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = if (ongoing) 0.18f else 0.08f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    formatTime(schedule.startAt),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
                Text("–${formatTime(schedule.endAt)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Box(Modifier.size(width = 3.dp, height = 38.dp).background(accent, RoundedCornerShape(4.dp)))
            Column(Modifier.weight(1f)) {
                Text(
                    schedule.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(category?.name, schedule.location.takeIf { it.isNotBlank() }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (ongoing) StatusBadge("Berlangsung", accent, symbol = "●")
        }
    }
}

@Composable
private fun DeadlineRow(
    task: TaskEntity,
    now: Instant,
    onClick: () -> Unit,
    onToggle: () -> Unit,
) {
    val overdue = isOverdue(task, now)
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = task.status == TaskStatus.COMPLETED, onCheckedChange = { onToggle() })
        Column(
            Modifier.weight(1f).padding(vertical = 6.dp),
        ) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val due = task.dueAt?.let { "${dayLabel(it.atZone(ZoneId.systemDefault()).toLocalDate())}, ${formatTime(it)}" } ?: ""
            Text(
                if (overdue) "Terlambat · $due" else "Jatuh tempo · $due",
                style = MaterialTheme.typography.bodySmall,
                color = if (overdue) ErrorRed else Warning,
            )
        }
        StatusBadge(task.priority.label(), task.priority.tint(), modifier = Modifier.padding(end = 12.dp))
    }
}

@Composable
private fun UpcomingTaskRow(
    task: TaskEntity,
    onClick: () -> Unit,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = false, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                task.dueAt?.let {
                    val local = it.atZone(ZoneId.systemDefault())
                    "${dayLabel(local.toLocalDate())}, ${formatDateCompact(local.toLocalDate())} · ${formatTime(it)}"
                }.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        StatusBadge(task.priority.label(), task.priority.tint(), modifier = Modifier.padding(end = 12.dp))
    }
}

@Composable
private fun Metric(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    }
}

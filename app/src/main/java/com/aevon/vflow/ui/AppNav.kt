package com.aevon.vflow.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Icon
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import com.aevon.vflow.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aevon.vflow.domain.TaskStatus
import com.aevon.vflow.ui.calendar.CalendarScreen
import com.aevon.vflow.ui.home.HomeScreen
import com.aevon.vflow.ui.notes.NoteEditor
import com.aevon.vflow.ui.notes.NotesScreen
import com.aevon.vflow.ui.profile.ProfileScreen
import com.aevon.vflow.ui.schedule.ScheduleForm
import com.aevon.vflow.ui.tasks.TaskForm
import com.aevon.vflow.ui.tasks.TaskListScreen
import com.aevon.vflow.ui.theme.Background
import com.aevon.vflow.ui.theme.BackgroundSecondary
import com.aevon.vflow.ui.theme.ButtonFill
import com.aevon.vflow.ui.theme.CardBackground
import com.aevon.vflow.ui.theme.Indigo
import com.aevon.vflow.ui.theme.TextPrimary
import com.aevon.vflow.ui.theme.TextSecondary
import com.aevon.vflow.ui.theme.Violet
import java.time.LocalDate
import java.time.LocalTime

private enum class Tab(val label: String, val icon: Int) {
    HOME("Home", R.drawable.ic_tab_home),
    CALENDAR("Calendar", R.drawable.ic_tab_calendar),
    TASKS("Tasks", R.drawable.ic_tab_tasks),
    NOTES("Notes", R.drawable.ic_tab_notes),
    PROFILE("Profile", R.drawable.ic_tab_profile),
}

private sealed interface AppOverlay {
    data class Task(val id: String? = null) : AppOverlay
    data class Schedule(
        val id: String? = null,
        val dateEpochDay: Long? = null,
        val startMinute: Int? = null,
        val endMinute: Int? = null,
    ) : AppOverlay
    data class Note(val id: String? = null) : AppOverlay
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNav(viewModel: VFlowViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val schedules by viewModel.schedules.collectAsState()
    val notes by viewModel.notes.collectAsState()
    var current by rememberSaveable { mutableStateOf(Tab.HOME) }
    var overlay by remember { mutableStateOf<AppOverlay?>(null) }
    var showQuickAdd by remember { mutableStateOf(false) }
    val tabStates = rememberSaveableStateHolder()
    val haptic = LocalHapticFeedback.current

    Scaffold(
        containerColor = Background,
        bottomBar = {
            if (overlay == null) {
                NavigationBar(containerColor = BackgroundSecondary, tonalElevation = 0.dp) {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == current,
                            onClick = { current = tab },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = { Text(tab.label, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Violet,
                                selectedTextColor = Violet,
                                indicatorColor = ButtonFill.copy(alpha = 0.30f),
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                            ),
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (overlay == null) {
                FloatingActionButton(
                    onClick = { showQuickAdd = true },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = ButtonFill,
                    contentColor = TextPrimary,
                    modifier = Modifier.semantics { contentDescription = "Quick Add" },
                ) {
                    Text("＋", fontSize = 30.sp, fontWeight = FontWeight.Medium)
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                targetState = overlay ?: current,
                transitionSpec = {
                    val from = initialState
                    val to = targetState
                    if (from is Tab && to is Tab) {
                        val direction = if (to.ordinal > from.ordinal) 1 else -1
                        (slideInHorizontally(tween(260)) { direction * it / 8 } + fadeIn(tween(220)))
                            .togetherWith(fadeOut(tween(90)))
                    } else {
                        (slideInVertically(tween(280)) { it / 10 } + fadeIn(tween(220)))
                            .togetherWith(fadeOut(tween(90)))
                    }
                },
                label = "screen",
            ) { screen ->
            if (screen is Tab) {
                tabStates.SaveableStateProvider(screen.name) {
                    when (screen) {
                        Tab.HOME -> HomeScreen(
                            tasks = tasks,
                            schedules = schedules,
                            categories = categories,
                            onAddSchedule = { overlay = AppOverlay.Schedule() },
                            onAddTask = { overlay = AppOverlay.Task() },
                            onAddNote = { overlay = AppOverlay.Note() },
                            onOpenSchedule = { overlay = AppOverlay.Schedule(id = it.id) },
                            onOpenTask = { overlay = AppOverlay.Task(id = it.id) },
                            onToggleTask = { task ->
                                val closed = task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.setTaskStatus(task.id, if (closed) TaskStatus.TODO else TaskStatus.COMPLETED)
                            },
                            onOpenCalendar = { current = Tab.CALENDAR },
                            onOpenTasks = { current = Tab.TASKS },
                        )

                        Tab.CALENDAR -> CalendarScreen(
                            schedules = schedules,
                            tasks = tasks,
                            categories = categories,
                            onOpenSchedule = { overlay = AppOverlay.Schedule(id = it.id) },
                            onOpenTask = { overlay = AppOverlay.Task(id = it.id) },
                            onAddSchedule = { date, start, end ->
                                overlay = AppOverlay.Schedule(
                                    dateEpochDay = date.toEpochDay(),
                                    startMinute = start?.let { it.hour * 60 + it.minute },
                                    endMinute = end?.let { it.hour * 60 + it.minute },
                                )
                            },
                            onAddTask = { overlay = AppOverlay.Task() },
                        )

                        Tab.TASKS -> TaskListScreen(
                            viewModel = viewModel,
                            onOpenTask = { overlay = AppOverlay.Task(id = it.id) },
                            onAddTask = { overlay = AppOverlay.Task() },
                        )

                        Tab.NOTES -> NotesScreen(
                            notes = notes,
                            categories = categories,
                            onOpenNote = { overlay = AppOverlay.Note(id = it.id) },
                            onAddNote = { overlay = AppOverlay.Note() },
                            onTogglePin = { viewModel.toggleNotePinned(it.id) },
                        )

                        Tab.PROFILE -> ProfileScreen(
                            tasks = tasks,
                            schedules = schedules,
                            notes = notes,
                            categories = categories,
                            onSaveCategory = { id, name, color, weight ->
                                viewModel.saveCategory(id, name, color, weight)
                            },
                            onDeleteCategory = { id -> viewModel.deleteCategory(id) },
                        )
                    }
                }
            } else {
                when (val active = screen as AppOverlay) {
                    is AppOverlay.Task -> {
                        val task = active.id?.let { id -> tasks.firstOrNull { it.id == id } }
                        TaskForm(
                            task = task,
                            categories = categories,
                            onSave = { draft, status ->
                                viewModel.saveTask(active.id, draft, status)
                                overlay = null
                            },
                            onCancel = { overlay = null },
                        )
                    }

                    is AppOverlay.Schedule -> {
                        val schedule = active.id?.let { id -> schedules.firstOrNull { it.id == id } }
                        val initialDate = active.dateEpochDay?.let(LocalDate::ofEpochDay) ?: LocalDate.now()
                        val initialStart = active.startMinute?.let { LocalTime.of(it / 60, it % 60) }
                        val initialEnd = active.endMinute?.let { LocalTime.of(it / 60, it % 60) }
                        ScheduleForm(
                            schedule = schedule,
                            categories = categories,
                            initialDate = initialDate,
                            initialStart = initialStart,
                            initialEnd = initialEnd,
                            onCheckConflicts = { draft, scope ->
                                viewModel.scheduleConflicts(active.id, draft, scope)
                            },
                            onSave = { draft, scope ->
                                viewModel.saveSchedule(active.id, draft, scope)
                            },
                            onDelete = { scope ->
                                active.id?.let { viewModel.deleteSchedule(it, scope) }
                            },
                            onCancel = { overlay = null },
                        )
                    }

                    is AppOverlay.Note -> {
                        val note = active.id?.let { id -> notes.firstOrNull { it.id == id } }
                        NoteEditor(
                            note = note,
                            categories = categories,
                            onSave = { id, draft -> viewModel.saveNote(id, draft) },
                            onDelete = { id -> viewModel.deleteNote(id) },
                            onDone = { overlay = null },
                        )
                    }
                }
            }
            }
        }
    }

    if (showQuickAdd) {
        ModalBottomSheet(
            onDismissRequest = { showQuickAdd = false },
            containerColor = BackgroundSecondary,
            contentColor = TextPrimary,
        ) {
            Column(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Tambah cepat", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Pilih yang ingin dibuat. Activity log belum tersedia pada milestone lokal ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                QuickAddOption(
                    symbol = "◷",
                    title = "Jadwal",
                    subtitle = "Kegiatan dengan waktu mulai dan selesai, termasuk jadwal berulang",
                    onClick = {
                        showQuickAdd = false
                        overlay = AppOverlay.Schedule()
                    },
                )
                QuickAddOption(
                    symbol = "✓",
                    title = "Task",
                    subtitle = "Pekerjaan dengan deadline dan prioritas otomatis",
                    onClick = {
                        showQuickAdd = false
                        overlay = AppOverlay.Task()
                    },
                )
                QuickAddOption(
                    symbol = "✎",
                    title = "Catatan",
                    subtitle = "Ide bebas yang tersimpan otomatis dan bisa dicari",
                    onClick = {
                        showQuickAdd = false
                        overlay = AppOverlay.Note()
                    },
                )
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun QuickAddOption(
    symbol: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = CardBackground,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .width(44.dp)
                    .height(44.dp)
                    .padding(0.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = Indigo.copy(alpha = 0.22f)) {
                    Box(Modifier.width(44.dp).height(44.dp), contentAlignment = Alignment.Center) {
                        Text(symbol, color = Violet, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Text("›", color = Violet, fontSize = 24.sp)
        }
    }
}

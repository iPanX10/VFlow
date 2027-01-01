package com.aevon.vflow.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Icon
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import com.aevon.vflow.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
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
import com.aevon.vflow.ui.components.AccentGlyph
import com.aevon.vflow.ui.components.AtomLoader
import com.aevon.vflow.ui.theme.Background
import com.aevon.vflow.ui.theme.BackgroundSecondary
import com.aevon.vflow.ui.theme.ButtonFill
import com.aevon.vflow.ui.theme.CardBackground
import com.aevon.vflow.ui.theme.Cyan
import com.aevon.vflow.ui.theme.Indigo
import com.aevon.vflow.ui.theme.Rose
import com.aevon.vflow.ui.theme.Success
import com.aevon.vflow.ui.theme.TextPrimary
import com.aevon.vflow.ui.theme.TextSecondary
import com.aevon.vflow.ui.theme.Violet
import java.time.LocalDate
import java.time.LocalTime

private enum class Tab(val label: String, val icon: Int, val accent: Color) {
    HOME("Beranda", R.drawable.ic_tab_home, Color(0xFFA99CFF)),
    CALENDAR("Kalender", R.drawable.ic_tab_calendar, Color(0xFF65D7E5)),
    TASKS("Tugas", R.drawable.ic_tab_tasks, Color(0xFF75D9AB)),
    NOTES("Catatan", R.drawable.ic_tab_notes, Color(0xFFFFC875)),
    PROFILE("Profil", R.drawable.ic_tab_profile, Color(0xFFF08FB8)),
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
                        ExpandableNavigationItem(
                            tab = tab,
                            isSelected = tab == current,
                            onClick = {
                                if (current != tab) {
                                    current = tab
                                }
                            },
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
                        fadeIn(tween(180, easing = FastOutSlowInEasing))
                            .togetherWith(ExitTransition.None)
                    } else {
                        (slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 14 } +
                            fadeIn(tween(180, easing = FastOutSlowInEasing)))
                            .togetherWith(fadeOut(tween(120, easing = FastOutSlowInEasing)))
                    }
                },
                label = "screen",
            ) { screen ->
            if (categories.isEmpty() && overlay == null) {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    AtomLoader(Modifier.width(72.dp).height(72.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("Menyiapkan ruang kerjamu…", color = TextSecondary)
                }
            } else if (screen is Tab) {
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
                    "Pilih apa yang ingin kamu tambahkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                QuickAddOption(
                    symbol = "◷",
                    accent = Cyan,
                    title = "Jadwal",
                    subtitle = "Kegiatan dengan waktu mulai dan selesai, termasuk jadwal berulang",
                    onClick = {
                        showQuickAdd = false
                        overlay = AppOverlay.Schedule()
                    },
                )
                QuickAddOption(
                    symbol = "✓",
                    accent = Success,
                    title = "Tugas",
                    subtitle = "Pekerjaan dengan tenggat dan prioritas otomatis",
                    onClick = {
                        showQuickAdd = false
                        overlay = AppOverlay.Task()
                    },
                )
                QuickAddOption(
                    symbol = "✎",
                    accent = Rose,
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
private fun RowScope.ExpandableNavigationItem(
    tab: Tab,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val itemWeight by animateFloatAsState(
        targetValue = if (isSelected) 1.75f else 1f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "nav-width-${tab.name}",
    )
    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = Modifier
            .weight(itemWeight)
            .padding(horizontal = 3.dp)
            .height(56.dp)
            .clip(shape)
            .background(
                color = if (isSelected) tab.accent.copy(alpha = 0.14f) else Color.Transparent,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = tab.label
                selected = isSelected
                role = Role.Tab
            }
            .padding(horizontal = if (isSelected) 12.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(tab.icon),
            contentDescription = null,
            tint = if (isSelected) tab.accent else tab.accent.copy(alpha = 0.72f),
        )
        AnimatedVisibility(
            visible = isSelected,
            enter = expandHorizontally(tween(180), expandFrom = Alignment.Start) + fadeIn(tween(140)),
            exit = shrinkHorizontally(tween(150), shrinkTowards = Alignment.Start) + fadeOut(tween(120)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(8.dp))
                Text(
                    tab.label,
                    color = tab.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun QuickAddOption(
    symbol: String,
    accent: Color,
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
            AccentGlyph(symbol, accent, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Text("›", color = Violet, fontSize = 24.sp)
        }
    }
}

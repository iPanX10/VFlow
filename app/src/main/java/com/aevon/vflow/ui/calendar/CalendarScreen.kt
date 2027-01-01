package com.aevon.vflow.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aevon.vflow.data.CategoryEntity
import com.aevon.vflow.data.ScheduleEntity
import com.aevon.vflow.data.TaskEntity
import com.aevon.vflow.domain.RecurrenceRule
import com.aevon.vflow.domain.TaskStatus
import com.aevon.vflow.domain.isActiveTask
import com.aevon.vflow.domain.startOfWeek
import com.aevon.vflow.ui.components.ColorDot
import com.aevon.vflow.ui.components.EmptyState
import com.aevon.vflow.ui.components.VFlowCard
import com.aevon.vflow.ui.components.dayLabel
import com.aevon.vflow.ui.components.formatDateCompact
import com.aevon.vflow.ui.components.formatDateLong
import com.aevon.vflow.ui.components.formatMonthYear
import com.aevon.vflow.ui.components.formatTime
import com.aevon.vflow.ui.components.rememberNow
import com.aevon.vflow.ui.tasks.label
import com.aevon.vflow.ui.tasks.tint
import com.aevon.vflow.ui.theme.ButtonFill
import com.aevon.vflow.ui.theme.CardBackground
import com.aevon.vflow.ui.theme.Indigo
import com.aevon.vflow.ui.theme.TextPrimary
import com.aevon.vflow.ui.theme.TextSecondary
import com.aevon.vflow.ui.theme.Violet
import com.aevon.vflow.ui.theme.Warning
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.ceil

private enum class CalendarMode { MONTH, WEEK, DAY }

private val fallbackAccent = 0xFF7775F5

@Composable
fun CalendarScreen(
    schedules: List<ScheduleEntity>,
    tasks: List<TaskEntity>,
    categories: List<CategoryEntity>,
    onOpenSchedule: (ScheduleEntity) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
    onAddSchedule: (LocalDate, LocalTime?, LocalTime?) -> Unit,
    onAddTask: (LocalDate) -> Unit,
) {
    val now = rememberNow(60_000)
    val zone = ZoneId.systemDefault()
    val today = now.atZone(zone).toLocalDate()
    var mode by rememberSaveable { mutableStateOf(CalendarMode.MONTH) }
    var selectedEpoch by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selectedDate = LocalDate.ofEpochDay(selectedEpoch)
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val schedulesByDate = remember(schedules, zone) {
        schedules.groupBy { it.startAt.atZone(zone).toLocalDate() }
            .mapValues { (_, value) -> value.sortedBy { it.startAt } }
    }
    val tasksByDate = remember(tasks, zone) {
        tasks.filter { isActiveTask(it) && it.dueAt != null }
            .groupBy { it.dueAt!!.atZone(zone).toLocalDate() }
            .mapValues { (_, value) -> value.sortedBy { it.dueAt } }
    }

    fun select(date: LocalDate) {
        selectedEpoch = date.toEpochDay()
    }

    fun shift(delta: Long) {
        val target = when (mode) {
            CalendarMode.MONTH -> {
                val nextMonth = YearMonth.from(selectedDate).plusMonths(delta)
                nextMonth.atDay(minOf(selectedDate.dayOfMonth, nextMonth.lengthOfMonth()))
            }
            CalendarMode.WEEK -> selectedDate.plusWeeks(delta)
            CalendarMode.DAY -> selectedDate.plusDays(delta)
        }
        select(target)
    }

    val periodText = when (mode) {
        CalendarMode.MONTH -> formatMonthYear(selectedDate)
        CalendarMode.WEEK -> {
            val from = startOfWeek(selectedDate)
            val to = from.plusDays(6)
            if (from.month == to.month) {
                "${from.dayOfMonth}–${to.dayOfMonth} ${formatMonthYear(from)}"
            } else {
                "${formatDateCompact(from)} – ${formatDateCompact(to)} ${to.year}"
            }
        }
        CalendarMode.DAY -> formatDateLong(selectedDate)
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Kalender",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = { select(today) }) { Text("Hari ini") }
            }
            Row(
                Modifier.padding(top = 6.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = mode == CalendarMode.MONTH,
                    onClick = { mode = CalendarMode.MONTH },
                    label = { Text("Bulan") },
                )
                FilterChip(
                    selected = mode == CalendarMode.WEEK,
                    onClick = { mode = CalendarMode.WEEK },
                    label = { Text("Minggu") },
                )
                FilterChip(
                    selected = mode == CalendarMode.DAY,
                    onClick = { mode = CalendarMode.DAY },
                    label = { Text("Hari") },
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { shift(-1) },
                    modifier = Modifier.semantics { contentDescription = "Periode sebelumnya" },
                ) { Text("‹", fontSize = 28.sp, fontWeight = FontWeight.Bold) }
                Text(
                    periodText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { shift(1) },
                    modifier = Modifier.semantics { contentDescription = "Periode berikutnya" },
                ) { Text("›", fontSize = 28.sp, fontWeight = FontWeight.Bold) }
            }
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(mode, selectedEpoch) {
                    var dragged = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragged = 0f },
                        onHorizontalDrag = { change, amount ->
                            dragged += amount
                            change.consume()
                        },
                        onDragEnd = {
                            if (abs(dragged) > 80f) shift(if (dragged > 0) -1 else 1)
                        },
                        onDragCancel = { dragged = 0f },
                    )
                },
        ) {
            when (mode) {
                CalendarMode.MONTH -> MonthView(
                    selectedDate = selectedDate,
                    today = today,
                    schedulesByDate = schedulesByDate,
                    tasksByDate = tasksByDate,
                    categories = categoryMap,
                    onSelectDate = ::select,
                    onOpenSchedule = onOpenSchedule,
                    onOpenTask = onOpenTask,
                    onAddSchedule = onAddSchedule,
                )
                CalendarMode.WEEK -> WeekView(
                    selectedDate = selectedDate,
                    today = today,
                    schedulesByDate = schedulesByDate,
                    tasksByDate = tasksByDate,
                    categories = categoryMap,
                    onSelectDate = ::select,
                    onOpenSchedule = onOpenSchedule,
                    onOpenTask = onOpenTask,
                    onAddSchedule = onAddSchedule,
                )
                CalendarMode.DAY -> DayTimeline(
                    date = selectedDate,
                    today = today,
                    now = now,
                    zone = zone,
                    schedules = schedulesByDate[selectedDate].orEmpty(),
                    tasks = tasksByDate[selectedDate].orEmpty(),
                    categories = categoryMap,
                    onOpenSchedule = onOpenSchedule,
                    onOpenTask = onOpenTask,
                    onAddSchedule = onAddSchedule,
                )
            }
        }
    }
}

@Composable
private fun MonthView(
    selectedDate: LocalDate,
    today: LocalDate,
    schedulesByDate: Map<LocalDate, List<ScheduleEntity>>,
    tasksByDate: Map<LocalDate, List<TaskEntity>>,
    categories: Map<String, CategoryEntity>,
    onSelectDate: (LocalDate) -> Unit,
    onOpenSchedule: (ScheduleEntity) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
    onAddSchedule: (LocalDate, LocalTime?, LocalTime?) -> Unit,
) {
    val monthStart = selectedDate.withDayOfMonth(1)
    val gridStart = startOfWeek(monthStart)
    val leading = Duration.between(gridStart.atStartOfDay(), monthStart.atStartOfDay()).toDays().toInt()
    val weeks = ceil((leading + monthStart.lengthOfMonth()) / 7.0).toInt()
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        WeekdayHeader(Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        Column(
            Modifier.padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            repeat(weeks) { week ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    repeat(7) { index ->
                        val date = gridStart.plusDays((week * 7 + index).toLong())
                        MonthCell(
                            date = date,
                            inMonth = date.month == selectedDate.month,
                            selected = date == selectedDate,
                            today = date == today,
                            dotColors = dotColors(
                                schedulesByDate[date].orEmpty(),
                                tasksByDate[date].orEmpty(),
                                categories,
                            ),
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectDate(date) },
                            onLongClick = { onAddSchedule(date, null, null) },
                        )
                    }
                }
            }
        }
        AgendaSection(
            date = selectedDate,
            today = today,
            schedules = schedulesByDate[selectedDate].orEmpty(),
            tasks = tasksByDate[selectedDate].orEmpty(),
            categories = categories,
            onOpenSchedule = onOpenSchedule,
            onOpenTask = onOpenTask,
            onAddSchedule = onAddSchedule,
        )
    }
}

@Composable
private fun WeekdayHeader(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth()) {
        listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MonthCell(
    date: LocalDate,
    inMonth: Boolean,
    selected: Boolean,
    today: Boolean,
    dotColors: List<Long>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val background = when {
        selected -> ButtonFill
        today -> Indigo.copy(alpha = 0.24f)
        else -> CardBackground.copy(alpha = if (inMonth) 0.82f else 0.28f)
    }
    Column(
        modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .then(
                if (today && !selected) Modifier.border(1.dp, Indigo, RoundedCornerShape(14.dp))
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics {
                contentDescription = formatDateLong(date) +
                    if (dotColors.isNotEmpty()) ", ${dotColors.size} agenda" else ", tidak ada agenda"
                this.selected = selected
            }
            .padding(top = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (today || selected) FontWeight.Bold else FontWeight.Normal,
            color = if (inMonth || selected) TextPrimary else TextSecondary.copy(alpha = 0.55f),
        )
        if (dotColors.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dotColors.take(3).forEach { ColorDot(it, size = 5.dp) }
                if (dotColors.size > 3) {
                    Text(
                        "+${dotColors.size - 3}",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.sp,
                        color = if (selected) TextPrimary else TextSecondary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeekView(
    selectedDate: LocalDate,
    today: LocalDate,
    schedulesByDate: Map<LocalDate, List<ScheduleEntity>>,
    tasksByDate: Map<LocalDate, List<TaskEntity>>,
    categories: Map<String, CategoryEntity>,
    onSelectDate: (LocalDate) -> Unit,
    onOpenSchedule: (ScheduleEntity) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
    onAddSchedule: (LocalDate, LocalTime?, LocalTime?) -> Unit,
) {
    val from = startOfWeek(selectedDate)
    val days = (0..6).map { from.plusDays(it.toLong()) }
    val hasAny = days.any { !schedulesByDate[it].isNullOrEmpty() || !tasksByDate[it].isNullOrEmpty() }
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            days.forEach { date ->
                val selected = date == selectedDate
                val isToday = date == today
                val colors = dotColors(
                    schedulesByDate[date].orEmpty(),
                    tasksByDate[date].orEmpty(),
                    categories,
                )
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                selected -> ButtonFill
                                isToday -> Indigo.copy(alpha = 0.22f)
                                else -> CardBackground.copy(alpha = 0.55f)
                            }
                        )
                        .combinedClickable(
                            onClick = { onSelectDate(date) },
                            onLongClick = { onAddSchedule(date, null, null) },
                        )
                        .semantics {
                            contentDescription = formatDateLong(date)
                            this.selected = selected
                        }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(dayLabel(date), style = MaterialTheme.typography.labelSmall, color = if (selected) TextPrimary else TextSecondary)
                    Text(
                        date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        colors.take(3).forEach { ColorDot(it, size = 4.dp) }
                    }
                    if (colors.isEmpty()) Spacer(Modifier.height(4.dp))
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (!hasAny) {
            VFlowCard(Modifier.padding(16.dp)) {
                EmptyState(
                    symbol = "＋",
                    title = "Minggu ini masih kosong",
                    body = "Tidak ada jadwal atau deadline aktif dalam tujuh hari ini.",
                    actionLabel = "Tambah jadwal",
                    onAction = { onAddSchedule(selectedDate, null, null) },
                )
            }
        } else {
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                days.forEach { date ->
                    val daySchedules = schedulesByDate[date].orEmpty()
                    val dayTasks = tasksByDate[date].orEmpty()
                    if (daySchedules.isNotEmpty() || dayTasks.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${dayLabel(date)}, ${formatDateCompact(date)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (date == selectedDate) Violet else TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            if (date == today) {
                                Text("Hari ini", style = MaterialTheme.typography.labelSmall, color = Indigo)
                            }
                        }
                        daySchedules.forEach { ScheduleAgenda(schedule = it, category = categories[it.categoryId], onClick = { onOpenSchedule(it) }) }
                        dayTasks.forEach { TaskDeadlineAgenda(task = it, category = categories[it.categoryId], onClick = { onOpenTask(it) }) }
                    }
                }
                Spacer(Modifier.height(96.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DayTimeline(
    date: LocalDate,
    today: LocalDate,
    now: Instant,
    zone: ZoneId,
    schedules: List<ScheduleEntity>,
    tasks: List<TaskEntity>,
    categories: Map<String, CategoryEntity>,
    onOpenSchedule: (ScheduleEntity) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
    onAddSchedule: (LocalDate, LocalTime?, LocalTime?) -> Unit,
) {
    val hourHeight = 72.dp
    val density = LocalDensity.current
    val startHour = if (date == today) (now.atZone(zone).hour - 1).coerceAtLeast(0) else 8
    val scroll = rememberScrollState(initial = with(density) { (hourHeight * startHour).roundToPx() })
    val positioned = remember(schedules) { assignLanes(schedules) }
    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        if (tasks.isNotEmpty()) {
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Penanda deadline", style = MaterialTheme.typography.labelLarge, color = Warning)
                tasks.forEach { task ->
                    TaskDeadlineAgenda(task = task, category = categories[task.categoryId], onClick = { onOpenTask(task) })
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(hourHeight * 24)) {
            Column(Modifier.fillMaxSize()) {
                repeat(24) { hour ->
                    val end = if (hour == 23) LocalTime.of(23, 59) else LocalTime.of(hour + 1, 0)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(hourHeight)
                            .combinedClickable(
                                onClick = {},
                                onLongClick = { onAddSchedule(date, LocalTime.of(hour, 0), end) },
                            )
                            .semantics {
                                contentDescription = "Slot kosong pukul ${"%02d".format(hour)}.00, tekan lama untuk menambah jadwal"
                            },
                    ) {
                        Text(
                            "%02d:00".format(hour),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(54.dp).padding(top = 4.dp, end = 8.dp),
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f).padding(top = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
            BoxWithConstraints(
                Modifier.fillMaxSize().padding(start = 60.dp, end = 8.dp),
            ) {
                val laneWidth = maxWidth
                positioned.forEach { block ->
                    val localStart = block.schedule.startAt.atZone(zone).toLocalTime()
                    val localEnd = block.schedule.endAt.atZone(zone).toLocalTime()
                    val startMinutes = localStart.hour * 60 + localStart.minute
                    val durationMinutes = Duration.between(localStart, localEnd).toMinutes().coerceAtLeast(1)
                    val y = hourHeight * (startMinutes / 60f)
                    val height = maxOf(hourHeight * (durationMinutes / 60f), 34.dp)
                    val width = if (block.lanes > 1) (laneWidth / block.lanes.toFloat()) - 3.dp else laneWidth
                    val accent = Color(block.schedule.color ?: categories[block.schedule.categoryId]?.color ?: fallbackAccent)
                    Surface(
                        onClick = { onOpenSchedule(block.schedule) },
                        modifier = Modifier
                            .offset(x = if (block.lanes > 1) width * block.lane.toFloat() else 0.dp, y = y)
                            .width(width)
                            .height(height),
                        shape = RoundedCornerShape(10.dp),
                        color = CardBackground,
                        border = BorderStroke(1.dp, accent),
                    ) {
                        Row(Modifier.fillMaxSize()) {
                            Box(Modifier.width(4.dp).fillMaxSize().background(accent))
                            Column(Modifier.padding(horizontal = 7.dp, vertical = 4.dp)) {
                                Text(
                                    "${formatTime(block.schedule.startAt)}–${formatTime(block.schedule.endAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    maxLines = 1,
                                )
                                Text(
                                    block.schedule.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = if (durationMinutes >= 60) 2 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (durationMinutes >= 90 && block.schedule.location.isNotBlank()) {
                                    Text(
                                        block.schedule.location,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
                if (date == today) {
                    val localNow = now.atZone(zone).toLocalTime()
                    val minutes = localNow.hour * 60 + localNow.minute
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .offset(y = hourHeight * (minutes / 60f))
                            .height(2.dp)
                            .background(Warning),
                    )
                }
            }
        }
        if (schedules.isEmpty()) {
            Text(
                "Tekan lama pada slot jam untuk membuat jadwal.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        Spacer(Modifier.height(96.dp))
    }
}

private data class PositionedBlock(
    val schedule: ScheduleEntity,
    val lane: Int,
    val lanes: Int,
)

/** Assigns side-by-side lanes to overlapping schedule blocks in a day. */
private fun assignLanes(items: List<ScheduleEntity>): List<PositionedBlock> {
    val sorted = items.sortedWith(compareBy<ScheduleEntity> { it.startAt }.thenBy { it.endAt })
    val result = mutableListOf<PositionedBlock>()
    val cluster = mutableListOf<Pair<ScheduleEntity, Int>>()
    val laneEnds = mutableListOf<Instant>()
    var clusterEnd: Instant? = null

    fun flush() {
        val lanes = laneEnds.size.coerceAtLeast(1)
        cluster.forEach { (schedule, lane) -> result += PositionedBlock(schedule, lane, lanes) }
        cluster.clear()
        laneEnds.clear()
        clusterEnd = null
    }

    sorted.forEach { schedule ->
        if (clusterEnd != null && !schedule.startAt.isBefore(clusterEnd!!)) flush()
        var lane = laneEnds.indexOfFirst { !it.isAfter(schedule.startAt) }
        if (lane == -1) {
            lane = laneEnds.size
            laneEnds += schedule.endAt
        } else {
            laneEnds[lane] = schedule.endAt
        }
        cluster += schedule to lane
        if (clusterEnd == null || schedule.endAt.isAfter(clusterEnd!!)) clusterEnd = schedule.endAt
    }
    if (cluster.isNotEmpty()) flush()
    return result
}

@Composable
private fun AgendaSection(
    date: LocalDate,
    today: LocalDate,
    schedules: List<ScheduleEntity>,
    tasks: List<TaskEntity>,
    categories: Map<String, CategoryEntity>,
    onOpenSchedule: (ScheduleEntity) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
    onAddSchedule: (LocalDate, LocalTime?, LocalTime?) -> Unit,
) {
    Column(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Agenda · ${formatDateLong(date)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (date == today) {
                Text("Hari ini", style = MaterialTheme.typography.labelSmall, color = Indigo)
            }
        }
        if (schedules.isEmpty() && tasks.isEmpty()) {
            VFlowCard {
                EmptyState(
                    symbol = "＋",
                    title = "Belum ada agenda",
                    body = "Ketuk untuk menambah jadwal, atau tekan lama tanggal dan slot jam.",
                    actionLabel = "Tambah jadwal",
                    onAction = { onAddSchedule(date, null, null) },
                )
            }
        } else {
            schedules.forEach { schedule ->
                ScheduleAgenda(schedule, categories[schedule.categoryId]) { onOpenSchedule(schedule) }
            }
            tasks.forEach { task ->
                TaskDeadlineAgenda(task, categories[task.categoryId]) { onOpenTask(task) }
            }
            TextButton(onClick = { onAddSchedule(date, null, null) }) { Text("＋ Tambah jadwal di tanggal ini") }
        }
    }
}

@Composable
private fun ScheduleAgenda(
    schedule: ScheduleEntity,
    category: CategoryEntity?,
    onClick: () -> Unit,
) {
    val accent = Color(schedule.color ?: category?.color ?: fallbackAccent)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier.width(4.dp).height(44.dp).clip(RoundedCornerShape(4.dp)).background(accent),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "${formatTime(schedule.startAt)}–${formatTime(schedule.endAt)}" +
                        if (schedule.seriesId != null) " · ↻ ${recurrenceLabel(schedule.recurrenceRule)}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    schedule.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = listOfNotNull(
                    category?.name,
                    schedule.location.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text("›", fontSize = 22.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun TaskDeadlineAgenda(
    task: TaskEntity,
    category: CategoryEntity?,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Warning.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, Warning.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("⚑", color = Warning, fontSize = 18.sp)
            Column(Modifier.weight(1f)) {
                Text(
                    "Deadline · ${task.dueAt?.let(::formatTime).orEmpty()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Warning,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(category?.name, "Prioritas ${task.priority.label()}").joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Text("›", fontSize = 22.sp, color = TextSecondary)
        }
    }
}

private fun dotColors(
    schedules: List<ScheduleEntity>,
    tasks: List<TaskEntity>,
    categories: Map<String, CategoryEntity>,
): List<Long> =
    schedules.map { it.color ?: categories[it.categoryId]?.color ?: fallbackAccent } +
        tasks.map { 0xFFF2B866L }

private fun recurrenceLabel(rule: RecurrenceRule): String = when (rule) {
    RecurrenceRule.NONE -> "Tidak berulang"
    RecurrenceRule.DAILY -> "Harian"
    RecurrenceRule.WEEKLY -> "Mingguan"
    RecurrenceRule.MONTHLY -> "Bulanan"
}

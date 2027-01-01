package com.aevon.vflow.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aevon.vflow.ui.theme.CardBackground
import com.aevon.vflow.ui.theme.Amber
import com.aevon.vflow.ui.theme.Cyan
import com.aevon.vflow.ui.theme.Rose
import com.aevon.vflow.ui.theme.Success
import com.aevon.vflow.ui.theme.TextPrimary
import com.aevon.vflow.ui.theme.Violet
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun VFlowCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val colors = CardDefaults.cardColors(containerColor = CardBackground.copy(alpha = 0.94f))
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f), shape),
            shape = shape,
            colors = colors,
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 4.dp),
        ) { content() }
    } else {
        Card(
            modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f), shape),
            shape = shape,
            colors = colors,
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) { content() }
    }
}

@Composable
fun AtomLoader(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val transition = rememberInfiniteTransition(label = "atom-loader")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "atom-rotation",
    )
    Canvas(
        modifier = modifier
            .semantics {
                contentDescription = "Memuat"
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
    ) {
        val orbitWidth = size.width * 0.82f
        val orbitHeight = size.height * 0.34f
        val topLeft = androidx.compose.ui.geometry.Offset(
            (size.width - orbitWidth) / 2f,
            (size.height - orbitHeight) / 2f,
        )
        val orbitSize = androidx.compose.ui.geometry.Size(orbitWidth, orbitHeight)
        repeat(3) { orbit ->
            rotate(rotation + orbit * 60f, pivot = center) {
                drawOval(
                    color = color.copy(alpha = 0.78f - orbit * 0.12f),
                    topLeft = topLeft,
                    size = orbitSize,
                    style = Stroke(width = size.minDimension * 0.035f),
                )
            }
        }
        drawCircle(color = color, radius = size.minDimension * 0.085f)
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun EmptyState(
    symbol: String,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AccentGlyph(symbol, emptyStateAccent(symbol))
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun AccentGlyph(
    symbol: String,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.16f),
        contentColor = accent,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun emptyStateAccent(symbol: String): Color = when (symbol) {
    "◷", "＋" -> Cyan
    "✓", "◉" -> Success
    "▤", "↗" -> Amber
    "✎", "⌕" -> Rose
    else -> Violet
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    symbol: String? = null,
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.16f),
        contentColor = color,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = if (symbol == null) text else "$symbol $text",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun ColorDot(
    color: Long,
    modifier: Modifier = Modifier,
    size: Dp = 10.dp,
    selected: Boolean = false,
) {
    val dot = modifier
        .size(size)
        .clip(CircleShape)
        .background(Color(color))
    Box(
        dot
            .then(
                if (selected) Modifier.border(2.dp, TextPrimary, CircleShape) else Modifier
            ),
    )
}

@Composable
fun SelectableColor(
    color: Long,
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = description + if (selected) ", dipilih" else ""
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(if (selected) 34.dp else 28.dp)
                .clip(CircleShape)
                .background(Color(color))
                .then(
                    if (selected) Modifier.border(2.dp, TextPrimary, CircleShape) else Modifier
                ),
        )
    }
}

@Composable
fun LabelValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun rememberNow(intervalMs: Long = 30_000): Instant {
    val now by produceState(Instant.now()) {
        while (true) {
            value = Instant.now()
            delay(intervalMs)
        }
    }
    return now
}

val IndonesianLocale: Locale = Locale.forLanguageTag("id-ID")
private val dateLongFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", IndonesianLocale)
private val dateShortFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", IndonesianLocale)
private val dateCompactFormatter = DateTimeFormatter.ofPattern("d MMM", IndonesianLocale)
private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", IndonesianLocale)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", IndonesianLocale)

fun formatDateLong(date: LocalDate): String = date.format(dateLongFormatter).replaceFirstChar { it.titlecase(IndonesianLocale) }
fun formatDateShort(date: LocalDate): String = date.format(dateShortFormatter)
fun formatDateCompact(date: LocalDate): String = date.format(dateCompactFormatter)
fun formatMonthYear(date: LocalDate): String = date.format(monthFormatter).replaceFirstChar { it.titlecase(IndonesianLocale) }
fun formatTime(time: LocalTime): String = time.format(timeFormatter)
fun formatTime(instant: Instant): String = instant.atZone(java.time.ZoneId.systemDefault()).format(timeFormatter)

fun dayLabel(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEE", IndonesianLocale)).replaceFirstChar { it.titlecase(IndonesianLocale) }

fun showDatePicker(context: Context, initial: LocalDate, onPicked: (LocalDate) -> Unit) {
    DatePickerDialog(
        context,
        android.R.style.Theme_Material_Dialog_Alert,
        { _, year, month, day -> onPicked(LocalDate.of(year, month + 1, day)) },
        initial.year,
        initial.monthValue - 1,
        initial.dayOfMonth,
    ).show()
}

fun showTimePicker(context: Context, initial: LocalTime, onPicked: (LocalTime) -> Unit) {
    TimePickerDialog(
        context,
        android.R.style.Theme_Material_Dialog_Alert,
        { _, hour, minute -> onPicked(LocalTime.of(hour, minute)) },
        initial.hour,
        initial.minute,
        true,
    ).show()
}

@Composable
fun ChevronButton(
    symbol: String,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = description },
    ) { Text(symbol, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
}

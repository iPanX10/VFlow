package com.aevon.vflow.reminder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aevon.vflow.ui.components.SectionTitle
import com.aevon.vflow.ui.components.VFlowCard
import kotlinx.coroutines.launch

@Composable
fun ReminderSettings() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var schedule by remember { mutableStateOf(scheduleLeadMinutes(context)) }
    var task by remember { mutableStateOf(taskLeadMinutes(context)) }

    fun save() {
        scope.launch { saveLeadMinutes(context, schedule, task) }
    }

    Column {
        SectionTitle("Pengingat")
        VFlowCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LeadChoice("Sebelum jadwal", listOf(5L, 15L, 30L), schedule) { schedule = it; save() }
                LeadChoice("Sebelum deadline task", listOf(60L, 180L, 1440L), task) { task = it; save() }
            }
        }
    }
}

@Composable
private fun LeadChoice(label: String, options: List<Long>, selected: Long, onSelect: (Long) -> Unit) {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach {
            FilterChip(selected = it == selected, onClick = { onSelect(it) }, label = { Text(leadLabel(it)) })
        }
    }
}

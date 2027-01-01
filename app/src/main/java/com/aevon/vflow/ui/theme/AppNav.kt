package com.aevon.vflow.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.aevon.vflow.ui.tasks.TaskListScreen
import com.aevon.vflow.ui.tasks.TaskViewModel

enum class Tab(val label: String, val icon: Int) {
    TASKS("Tasks", android.R.drawable.ic_menu_agenda),
    SCHEDULES("Jadwal", android.R.drawable.ic_menu_today),
    CALENDAR("Kalender", android.R.drawable.ic_menu_my_calendar),
}

@Composable
fun AppNav(taskViewModel: TaskViewModel) {
    var current by rememberSaveable { mutableStateOf(Tab.TASKS) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == current,
                        onClick = { current = tab },
                        icon = { Icon(painterResource(tab.icon), null, Modifier.size(24.dp)) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            if (current == Tab.TASKS) {
                TaskListScreen(taskViewModel)
            } else {
                Text(current.label, style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}
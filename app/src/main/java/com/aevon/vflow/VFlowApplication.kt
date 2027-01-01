package com.aevon.vflow

import android.app.Application
import com.aevon.vflow.data.AppDatabase
import com.aevon.vflow.reminder.syncReminders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class VFlowApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.create(this) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            val dao = database.dao()
            combine(dao.observeSchedules(), dao.observe()) { schedules, tasks -> schedules to tasks }
                .collect { (schedules, tasks) -> syncReminders(this@VFlowApplication, schedules, tasks) }
        }
    }
}

package com.aevon.vflow

import android.app.Application
import com.aevon.vflow.data.AppDatabase

class VFlowApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.create(this) }
}

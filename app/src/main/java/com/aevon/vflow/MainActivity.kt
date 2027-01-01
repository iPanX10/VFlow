package com.aevon.vflow

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aevon.vflow.ui.AppNav
import com.aevon.vflow.ui.theme.VFlowTheme
import androidx.lifecycle.ViewModelProvider
import com.aevon.vflow.ui.tasks.TaskViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val taskViewModel = ViewModelProvider(this)[TaskViewModel::class.java]
        setContent {
            VFlowTheme {
                AppNav(taskViewModel)
            }
        }
    }
}
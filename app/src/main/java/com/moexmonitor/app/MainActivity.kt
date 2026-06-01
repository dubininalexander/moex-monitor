package com.moexmonitor.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.moexmonitor.app.ui.MoexApp
import com.moexmonitor.app.ui.theme.MoexMonitorTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MoexMonitorTheme {
                MoexApp()
            }
        }
    }
}
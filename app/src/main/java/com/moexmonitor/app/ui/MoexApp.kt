package com.moexmonitor.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import com.moexmonitor.app.ui.navigation.AppNavHost

@Composable
fun MoexApp() {
    val navController = rememberNavController()
    AppNavHost(navController)
}
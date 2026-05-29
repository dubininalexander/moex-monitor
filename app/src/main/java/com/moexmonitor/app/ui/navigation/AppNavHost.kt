package com.moexmonitor.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.moexmonitor.app.ui.screen.add.AddSecurityScreen
import com.moexmonitor.app.ui.screen.watchlist.WatchlistScreen

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
){
    NavHost(
        navController = navController,
        startDestination = WatchlistDestination.route,
        modifier = modifier
    ){
        composable(route = WatchlistDestination.route) {
            WatchlistScreen(onClickAddIsin = {navController.navigate(AddSecurityDestination.route)},
                viewModel = hiltViewModel()
            )
        }

        composable(route = AddSecurityDestination.route) {
            AddSecurityScreen(onClickSaveIsin = {navController.popBackStack()})
        }
    }
}
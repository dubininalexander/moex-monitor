package com.moexmonitor.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import com.moexmonitor.app.ui.screen.add.AddSecurityScreen
import com.moexmonitor.app.ui.screen.details.SecurityDetailsScreen
import com.moexmonitor.app.ui.screen.watchlist.WatchlistScreen

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = WatchlistDestination.route,
        modifier = modifier
    ) {
        composable(route = WatchlistDestination.route) {
            WatchlistScreen(
                onClickAddIsin = { navController.navigate(AddSecurityDestination.route) },
                onOpenSecurityDetails = { isin ->
                    navController.navigate(SecurityDetails.createRoute(isin))
                }
            )
        }

        composable(route = AddSecurityDestination.route) {
            AddSecurityScreen(onClickSaveIsin = { navController.popBackStack() })
        }

        composable(
            route = SecurityDetails.route,
            arguments = listOf(
                navArgument(SecurityDetails.ARG_ISIN) {
                    type = NavType.StringType
                }
            )
        ) {
            SecurityDetailsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
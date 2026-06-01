package com.moexmonitor.app.ui.navigation

sealed interface Destination {
    val route: String
}

data object WatchlistDestination : Destination {
    override val route =  "watchlist"
}

data object AddSecurityDestination : Destination {
    override val route =  "add_security"
}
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

data object SecurityDetails : Destination {
    const val ARG_ISIN = "isin"

    override val route = "security_details/{$ARG_ISIN}"

    fun createRoute(isin: String): String = "security_details/$isin"
}
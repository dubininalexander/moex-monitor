package com.moexmonitor.app.ui.screen.watchlist

sealed interface WatchlistUiEffect {
    object NavigateToAddSecurity : WatchlistUiEffect
    data class NavigateToSecurityDetails(val isin: String) : WatchlistUiEffect
    data class ShowSnackbar(val message: String) : WatchlistUiEffect
}
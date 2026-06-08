package com.moexmonitor.app.ui.screen.watchlist

sealed interface WatchlistUiAction {
    object AddClicked : WatchlistUiAction

    object SmartRefreshClicked : WatchlistUiAction
    data class SecurityClicked(val isin: String) : WatchlistUiAction
    data class RemoveClicked(val isin: String) : WatchlistUiAction

    // Toolbar filter actions
    data class FilterSelected(val filter : WatchlistSelectFilter) : WatchlistUiAction
}

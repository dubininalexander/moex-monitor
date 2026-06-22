package com.moexmonitor.app.ui.screen.watchlist

sealed interface WatchlistUiAction {
    object AddClicked : WatchlistUiAction

    object SmartRefreshClicked : WatchlistUiAction
    data class SecurityClicked(val isin: String) : WatchlistUiAction
    data class RemoveClicked(val isin: String) : WatchlistUiAction

    // Toolbar filter actions
    data class FilterSelected(val filter : WatchlistSelectFilter) : WatchlistUiAction

    data class FilterRemoved(val filter : WatchlistSelectFilter) : WatchlistUiAction

    data class SearchChanged(val query : String) : WatchlistUiAction

    data class SortChanged(val sort : WatchlistSort) : WatchlistUiAction

    object SortRemoved : WatchlistUiAction

    data class ViewTypeChanged(val type : WatchlistViewType) : WatchlistUiAction

    object ViewTypeRemoved : WatchlistUiAction

    object GroupChanged : WatchlistUiAction
    object GroupRemoved : WatchlistUiAction
}

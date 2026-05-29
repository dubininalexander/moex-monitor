package com.moexmonitor.app.ui.screen.watchlist

import com.moexmonitor.app.domain.models.SavedSecurity

data class WatchlistUiState(
    val items: List<SavedSecurity> = emptyList(),
    val isInitialLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val lastRefreshAt: Long? = null
)
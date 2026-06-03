package com.moexmonitor.app.ui.screen.watchlist

import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.usecase.SmartRefreshSessionStatus

data class WatchlistUiState(
    val items: List<SavedSecurity> = emptyList(),
    val isInitialLoading: Boolean = false,
    val errorMessage: String? = null,
    val lastRefreshAt: Long? = null,
    val smartRefreshSessionStatus: SmartRefreshSessionStatus? = null,
    val smartRefreshStatusMessage: String? = null
)
package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.runtime.Stable
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.models.SavedSecurityType
import com.moexmonitor.app.domain.usecase.SmartRefreshSessionStatus

@Stable
data class WatchlistUiState(
    val items: List<SavedSecurity> = emptyList<SavedSecurity>(),
    val isInitialLoading: Boolean = false,
    val errorMessage: String? = null,
    val lastRefreshAt: Long? = null,
    val smartRefreshSessionState: SmartRefreshSessionState = SmartRefreshSessionState(),
    val toolbarUiState: WatchlistToolbarUiState = WatchlistToolbarUiState(WatchlistSelectFilter.ALL)
) {
    val filteredItems: List<SavedSecurity>
        get() {
            when (toolbarUiState.selectedFilter) {
                WatchlistSelectFilter.SHARES -> {
                    return items.filter { it.type == SavedSecurityType.Share }
                }

                WatchlistSelectFilter.BONDS -> {
                    return items.filter { it.type == SavedSecurityType.Bond }
                }

                else -> {
                    return items
                }
            }
        }
}

@Stable
data class SmartRefreshSessionState(
    val smartRefreshSessionStatus: SmartRefreshSessionStatus? = null,
    val smartRefreshStatusMessage: String? = null
)


enum class WatchlistSelectFilter {
    ALL,
    SHARES,
    BONDS
}


@Stable
data class WatchlistToolbarUiState(val selectedFilter: WatchlistSelectFilter)
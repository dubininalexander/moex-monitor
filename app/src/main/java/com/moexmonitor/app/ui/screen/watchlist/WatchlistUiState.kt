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
            val query = toolbarUiState.searchQuery
            val sort = toolbarUiState.sort
            when (toolbarUiState.selectedFilter) {
                WatchlistSelectFilter.SHARES -> {
                    val list =  items.filter { it.type == SavedSecurityType.Share && it.matchesSearch(query) }
                    return when(sort){
                        WatchlistSort.NAME -> list.sortedBy { it.fullName }
                        WatchlistSort.CHANGED -> list.sortedBy { it.lastResolvedAt }
                    }
                }

                WatchlistSelectFilter.BONDS -> {
                    val list =  items.filter { it.type == SavedSecurityType.Bond && it.matchesSearch(query) }
                    return when(sort){
                        WatchlistSort.NAME -> list.sortedBy { it.fullName }
                        WatchlistSort.CHANGED -> list.sortedBy { it.lastResolvedAt }
                    }
                }

                else -> {
                    val list =   items.filter { it.matchesSearch(query) }
                    return when(sort){
                        WatchlistSort.NAME -> list.sortedBy { it.fullName }
                        WatchlistSort.CHANGED -> list.sortedBy { it.lastResolvedAt }
                    }
                }
            }
        }

    private fun SavedSecurity.matchesSearch(query: String): Boolean {
        return fullName.contains(query, ignoreCase = true) || isin.contains(query, ignoreCase = true)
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

enum class WatchlistSort {
    NAME,
    CHANGED,
}

enum class WatchlistViewType {
    COMPACT,
    DETAILED
}

enum class WatchlistGroup {
    NONE,
    TYPE
}

@Stable
data class WatchlistToolbarUiState(
    val selectedFilter: WatchlistSelectFilter = WatchlistSelectFilter.ALL,
    val searchQuery : String = "",
    val sort: WatchlistSort = WatchlistSort.NAME,
    val viewType : WatchlistViewType = WatchlistViewType.COMPACT,
    val group: WatchlistGroup = WatchlistGroup.NONE
)
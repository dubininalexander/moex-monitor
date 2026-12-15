package com.moexmonitor.app.local

import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.models.SavedSecurityType
import com.moexmonitor.app.ui.screen.watchlist.WatchlistSelectFilter
import com.moexmonitor.app.ui.screen.watchlist.WatchlistToolbarUiState
import com.moexmonitor.app.ui.screen.watchlist.WatchlistUiState
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchlistUiStateTest {

    @Test
    fun filteredItems_returnsAllItemsSortedByName_whenSearchQueryIsEmpty() {
        val share = shareSecurity()
        val bond = bondSecurity()

        val state = WatchlistUiState(
            items = listOf(share, bond),
            toolbarUiState = WatchlistToolbarUiState(
                selectedFilter = WatchlistSelectFilter.ALL,
                searchQuery = ""
            )
        )

        assertEquals(listOf(bond, share), state.filteredItems)
    }

    @Test
    fun filteredItems_filtersByIsin_andRespectsSelectedTypeFilter() {
        val share = shareSecurity()
        val bond = bondSecurity()

        val state = WatchlistUiState(
            items = listOf(share, bond),
            toolbarUiState = WatchlistToolbarUiState(
                selectedFilter = WatchlistSelectFilter.BONDS,
                searchQuery = "A108EH4"
            )
        )

        assertEquals(listOf(bond), state.filteredItems)
    }

    @Test
    fun filteredItems_filtersByName_caseInsensitive() {
        val share = shareSecurity()
        val bond = bondSecurity()

        val state = WatchlistUiState(
            items = listOf(share, bond),
            toolbarUiState = WatchlistToolbarUiState(
                selectedFilter = WatchlistSelectFilter.ALL,
                searchQuery = "sber"
            )
        )

        assertEquals(listOf(share), state.filteredItems)
    }

    private fun shareSecurity(): SavedSecurity = security(
        isin = "RU0009029540",
        fullName = "Sberbank",
        type = SavedSecurityType.Share,
    )

    private fun bondSecurity(): SavedSecurity = security(
        isin = "RU000A108EH4",
        fullName = "OFZ 26238",
        type = SavedSecurityType.Bond,
    )

    private fun security(
        isin: String,
        fullName: String,
        type: SavedSecurityType,
    ): SavedSecurity {
        val now = System.currentTimeMillis()
        return SavedSecurity(
            isin = isin,
            secid = "SECI",
            shortName = "Short",
            fullName = fullName,
            type = type,
            group = "group",
            market = "market",
            primaryBoardId = "TQBR",
            marketPriceBoardId = "TQBR",
            effectiveBoardId = "TQBR",
            addedAt = now,
            lastResolvedAt = now,
            lastPrice = null,
            openPrice = null,
            lowPrice = null,
            highPrice = null,
            changePercent = null,
            volumeToday = null,
            yield = null,
            effectiveYield = null,
            couponValue = null,
            nextCouponDate = null,
            accruedInterest = null,
            maturityDate = null,
            lastPriceUpdatedAt = null,
        )
    }
}



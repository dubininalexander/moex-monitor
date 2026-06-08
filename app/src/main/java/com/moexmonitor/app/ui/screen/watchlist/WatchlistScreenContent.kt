package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.models.SavedSecurityType
import com.moexmonitor.app.domain.usecase.SmartRefreshSessionStatus
import com.moexmonitor.app.util.convertMillisToDateString
import java.util.Locale

@Composable
fun WatchlistScreenContent(
    innerPadding: PaddingValues,
    uiState: WatchlistUiState,
    onAddClick: () -> Unit,
    onSecurityClick: (String) -> Unit,
    onRemove: ((String) -> Unit)? = null,
    onSmartRefresh: (() -> Unit)? = null,
    onFilterSelected: ((WatchlistSelectFilter) -> Unit),
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Watchlist",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                SegmentButton(label = "Add new ISIN", selected = true, {onAddClick()})


                    when (uiState.smartRefreshSessionState.smartRefreshSessionStatus) {
                        is SmartRefreshSessionStatus.Started -> {

                            SegmentButton(label = "Cancel", selected = true, {onSmartRefresh?.invoke()})
                        }

                        is SmartRefreshSessionStatus.InProgress -> {
                            SegmentButton(label = "Cancel", selected = true, {onSmartRefresh?.invoke()})
                        }

                        is SmartRefreshSessionStatus.Finished -> {
                            SegmentButton(label = "Smart", selected = true, {onSmartRefresh?.invoke()})
                        }

                        is SmartRefreshSessionStatus.Failed -> {
                            SegmentButton(label = "Smart", selected = true, {onSmartRefresh?.invoke()})
                        }

                        else -> {
                            SegmentButton(label = "Smart", selected = true, {onSmartRefresh?.invoke()})
                        }
                    }

            }

            WatchlistStatusMessage(uiState.smartRefreshSessionState)

            val filteredList = uiState.filteredItems
            when {
                uiState.isInitialLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                uiState.errorMessage != null && uiState.items.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Error loading: ${uiState.errorMessage}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                uiState.items.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Your watchlist is empty",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                uiState.items.isNotEmpty() && filteredList.isEmpty() -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            WatchlistToolbar(
                                state = uiState.toolbarUiState,
                                onFilterSelected = onFilterSelected
                            )

                            Text(
                                text = "Filtered list is empty",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        item{
                            WatchlistToolbar(
                                state = uiState.toolbarUiState,
                            onFilterSelected = onFilterSelected)
                        }
                        items(
                            items = filteredList,
                            key = { it.isin }
                        ) { item ->
                            WatchlistItemCardWithSwipe(
                                fullName = item.fullName,
                                details = item.isin,
                                price = item.lastPrice?.let { price ->
                                    String.format(Locale.US, "%.2f", price)
                                },
                                updateTime = item.lastPriceUpdatedAt?.let { time ->
                                    convertMillisToDateString(time)
                                },
                                onClick = {
                                    onSecurityClick(item.isin)
                                },
                                onRemove = {
                                    if (onRemove != null) {
                                        onRemove(item.isin)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun PreviewInitialLoadingScreen() {
    WatchlistScreenContent(
        innerPadding = PaddingValues(0.dp),
        uiState = WatchlistUiState(
            isInitialLoading = true,
            items = emptyList(),
            errorMessage = null,
            smartRefreshSessionState = SmartRefreshSessionState()
        ),
        onAddClick = { },
        onSecurityClick = {},
        onFilterSelected = {}
    )
}

@Preview
@Composable
fun PreviewRefreshScreen() {
    WatchlistScreenContent(
        innerPadding = PaddingValues(0.dp),
        uiState = WatchlistUiState(
            isInitialLoading = false,
            smartRefreshSessionState = SmartRefreshSessionState(SmartRefreshSessionStatus.Started(totalCount = 2)),
            items = emptyList(),
            errorMessage = null,
        ),
        onAddClick = { },
        onSecurityClick = {},
        onFilterSelected = {}
    )
}

@Preview
@Composable
fun PreviewWithListScreen() {
    WatchlistScreenContent(
        innerPadding = PaddingValues(0.dp),
        uiState = WatchlistUiState(
            isInitialLoading = false,
            items = listOf(
                getTestSavedSecurityItem("RUblablaIsin", "Сбер бла бла"),
                getTestSavedSecurityItem("RU ofz isin", "ОФЗ бла бла"),
            ),
            smartRefreshSessionState = SmartRefreshSessionState(),
            errorMessage = null,
        ),
        onAddClick = { },
        onSecurityClick = {},
        onFilterSelected = {}
    )
}

@Preview
@Composable
fun PreviewWithListScreenWithStatus() {
    WatchlistScreenContent(
        innerPadding = PaddingValues(0.dp),
        uiState = WatchlistUiState(
            isInitialLoading = false,
            items = listOf(
                getTestSavedSecurityItem("RUblablaIsin", "Сбер бла бла"),
                getTestSavedSecurityItem("RU ofz isin", "ОФЗ бла бла"),
            ),
            smartRefreshSessionState = SmartRefreshSessionState(
                SmartRefreshSessionStatus.InProgress(10, 3, 0, 3),
                "In progress: 3 / 10",),
            errorMessage = null,
        ),
        onAddClick = { },
        onSecurityClick = {},
        onFilterSelected = {}
    )
}

private fun getTestSavedSecurityItem(isin: String, fullName: String): SavedSecurity {
    val lastUpdated = System.currentTimeMillis()

    return SavedSecurity(
        isin = isin,
        secid = "RUblablaIsin",
        shortName = "Full name 1",
        fullName = fullName,
        type = SavedSecurityType.Share,
        group = "stock_shares",
        market = "shares",
        primaryBoardId = "TQBR",
        marketPriceBoardId = "TQBR",
        effectiveBoardId = "TQBR",
        addedAt = lastUpdated,
        lastResolvedAt = lastUpdated,
        lastPrice = 100.23,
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
        lastPriceUpdatedAt = lastUpdated,
    )
}
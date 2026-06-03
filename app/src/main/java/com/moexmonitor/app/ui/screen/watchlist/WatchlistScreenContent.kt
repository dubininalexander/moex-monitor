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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.moexmonitor.app.domain.models.SavedSecurity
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
) {
    val isSmartRefreshing = when (uiState.smartRefreshSessionStatus) {
        is SmartRefreshSessionStatus.Started,
        is SmartRefreshSessionStatus.InProgress -> true
        else -> false
    }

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
                Button(
                    onClick = { onAddClick() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = "Add new ISIN")
                }

                Button(
                    onClick = { onSmartRefresh?.invoke() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                ) {
                    when (uiState.smartRefreshSessionStatus) {
                        is SmartRefreshSessionStatus.Started -> {
                            Text(text = "Cancel")
                        }

                        is SmartRefreshSessionStatus.InProgress -> {
                            Text(text = "Cancel")
                        }

                        is SmartRefreshSessionStatus.Finished -> {
                            Text(text = "Smart")
                        }

                        is SmartRefreshSessionStatus.Failed -> {
                            Text(text = "Smart")
                        }

                        else -> {
                            Text(text = "Smart")
                        }
                    }
                }
            }

            if (uiState.smartRefreshStatusMessage != null) {
                Text(text = uiState.smartRefreshStatusMessage)
            }

            if (isSmartRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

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

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(
                            items = uiState.items,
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
        ),
        onAddClick = { },
        onSecurityClick = {},
    )
}

@Preview
@Composable
fun PreviewRefreshScreen() {
    WatchlistScreenContent(
        innerPadding = PaddingValues(0.dp),
        uiState = WatchlistUiState(
            isInitialLoading = false,
            smartRefreshSessionStatus = SmartRefreshSessionStatus.Started(totalCount = 2),
            items = emptyList(),
            errorMessage = null,
        ),
        onAddClick = { },
        onSecurityClick = {},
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
            errorMessage = null,
        ),
        onAddClick = { },
        onSecurityClick = {},
    )
}

private fun getTestSavedSecurityItem(isin: String, fullName: String): SavedSecurity {
    val lastUpdated = System.currentTimeMillis()

    return SavedSecurity(
        isin = isin,
        secid = "RUblablaIsin",
        shortName = "Full name 1",
        fullName = fullName,
        type = "share",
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
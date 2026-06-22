package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.models.SavedSecurityType
import com.moexmonitor.app.domain.usecase.SmartRefreshSessionStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistScreenContent(
    modifier: Modifier = Modifier,
    innerPadding: PaddingValues,
    uiState: WatchlistUiState,
    onAddClick: () -> Unit,
    onSecurityClick: (String) -> Unit,
    onRemove: ((String) -> Unit)? = null,
    onSmartRefresh: (() -> Unit)? = null,
    onFilterSelected: ((WatchlistSelectFilter) -> Unit),
    onSearchChange: ((String) -> Unit)?= null,
    onSortSelected: ((WatchlistSort) -> Unit)?=null,
    onViewTypeSelected: ((WatchlistViewType) -> Unit)?=null,
    onGroupChange: (() -> Unit)?= null,
    onRemoveFilter: ((WatchlistSelectFilter) -> Unit),
    onRemoveSort: (() -> Unit),
    onRemoveGroup: (() -> Unit),
    onRemoveViewType: (() -> Unit),
) {
    var isFilterSheetOpen by rememberSaveable { mutableStateOf(false) }
    val filterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .padding(horizontal = 16.dp),
        ) {
            WatchlistTopBar(
                uiState.smartRefreshSessionState.smartRefreshSessionStatus,
                onFilterClick = { isFilterSheetOpen = true },
                onAddNewMenuClick = onAddClick,
                onRefreshMenuClick = onSmartRefresh
            )

            FiltersSelectedView(
                state = uiState.toolbarUiState,
                onRemoveFilter = onRemoveFilter,
                onRemoveSort = onRemoveSort,
                onRemoveGroup = onRemoveGroup,
                onRemoveViewType = onRemoveViewType,
            )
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
                            text = "Ошибка загрузки: ${uiState.errorMessage}",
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
                            text = "Список наблюдения пуст",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                filteredList.isEmpty() -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "По выбранным фильтрам ничего не найдено",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    WatchlistItemsList(
                        list = filteredList,
                        toolbarUiState = uiState.toolbarUiState,
                        onSecurityClick = onSecurityClick,
                        onRemove = onRemove,
                    )
                }
            }
        }
    }

    if (isFilterSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { isFilterSheetOpen = false },
            sheetState = filterSheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Фильтры и сортировка",
                    style = MaterialTheme.typography.titleMedium,
                )
                WatchlistToolbar(
                    state = uiState.toolbarUiState,
                    onFilterSelected = onFilterSelected,
                    onSearchChange = onSearchChange,
                    onSortSelected = onSortSelected,
                    onViewTypeSelected = onViewTypeSelected,
                    onGroupChange = onGroupChange
                )
                Button(onClick = { isFilterSheetOpen = false }) {
                    Text("Закрыть")
                }
            }
        }
    }
}

@Preview
@Composable
fun PreviewInitialLoadingScreen() {
    WatchlistScreenContent(
        modifier = Modifier,
        innerPadding = PaddingValues(),
        uiState = WatchlistUiState(
            isInitialLoading = true,
            items = emptyList(),
            errorMessage = null,
            smartRefreshSessionState = SmartRefreshSessionState()
        ),
        onAddClick = { },
        onSecurityClick = {},
        onFilterSelected = {},
        onRemoveFilter = {},
        onRemoveSort = {},
        onRemoveGroup = {},
        onRemoveViewType = {},
    )
}

@Preview
@Composable
fun PreviewRefreshScreen() {
    WatchlistScreenContent(
        modifier = Modifier,
        innerPadding = PaddingValues(),
        uiState = WatchlistUiState(
            isInitialLoading = false,
            smartRefreshSessionState = SmartRefreshSessionState(SmartRefreshSessionStatus.Started(totalCount = 2)),
            items = emptyList(),
            errorMessage = null,
        ),
        onAddClick = { },
        onSecurityClick = {},
        onFilterSelected = {},
        onRemoveFilter = {},
        onRemoveSort = {},
        onRemoveGroup = {},
        onRemoveViewType = {},
    )
}

@Preview
@Composable
fun PreviewWithListScreen() {
    WatchlistScreenContent(
        modifier = Modifier,
        innerPadding = PaddingValues(),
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
        onFilterSelected = {},
        onRemoveFilter = {},
        onRemoveSort = {},
        onRemoveGroup = {},
        onRemoveViewType = {},
    )
}

@Preview
@Composable
fun PreviewWithListScreenWithStatus() {
    WatchlistScreenContent(
        modifier = Modifier,
        innerPadding = PaddingValues(),
        uiState = WatchlistUiState(
            isInitialLoading = false,
            items = listOf(
                getTestSavedSecurityItem("RUblablaIsin", "Сбер бла бла"),
                getTestSavedSecurityItem("RU ofz isin", "ОФЗ бла бла"),
            ),
            smartRefreshSessionState = SmartRefreshSessionState(
                SmartRefreshSessionStatus.InProgress(10, 3, 0, 3),
                "В процессе: 3 / 10",),
            errorMessage = null,
        ),
        onAddClick = { },
        onSecurityClick = {},
        onFilterSelected = {},
        onRemoveFilter = {},
        onRemoveSort = {},
        onRemoveGroup = {},
        onRemoveViewType = {},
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
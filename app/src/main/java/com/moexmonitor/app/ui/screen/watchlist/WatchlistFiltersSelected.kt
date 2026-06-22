package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.Composable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun FiltersSelectedView(
    state: WatchlistToolbarUiState,
    onRemoveFilter: ((WatchlistSelectFilter) -> Unit),
    onRemoveSort: (() -> Unit),
    onRemoveGroup: (() -> Unit),
    onRemoveViewType: (() -> Unit),
) {
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (state.selectedFilter) {
            WatchlistSelectFilter.ALL -> {}
            WatchlistSelectFilter.BONDS -> {
                FilterChip(
                    label = "Облигации ×",
                    selected = false,
                    onClick = { onRemoveFilter(WatchlistSelectFilter.BONDS) },
                )
            }

            WatchlistSelectFilter.SHARES -> {
                FilterChip(
                    label = "Акции ×",
                    selected = false,
                    onClick = { onRemoveFilter(WatchlistSelectFilter.SHARES) },
                )
            }
        }

        when (state.sort) {
            WatchlistSort.NAME -> {}
            WatchlistSort.CHANGED -> {
                FilterChip(
                    label = "Сортировка: изменение ×",
                    selected = false,
                    onClick = onRemoveSort,
                )
            }
        }

        when (state.group) {
            WatchlistGroup.NONE -> {}
            WatchlistGroup.TYPE -> {
                FilterChip(
                    label = "Группировка: тип ×",
                    selected = false,
                    onClick = onRemoveGroup,
                )
            }
        }

        when (state.viewType) {
            WatchlistViewType.COMPACT -> {}
            WatchlistViewType.DETAILED -> {
                FilterChip(
                    label = "Вид: детальный ×",
                    selected = false,
                    onClick = onRemoveViewType,
                )
            }
        }
    }
}

@Preview
@Composable
fun TestFiltersSelectedView() {
    FiltersSelectedView(
        WatchlistToolbarUiState(selectedFilter = WatchlistSelectFilter.BONDS, sort = WatchlistSort.CHANGED),
        {},
        {},
        {},
        {},
    )
}

@Preview
@Composable
fun TestFiltersSelectedView2() {
    FiltersSelectedView(
        WatchlistToolbarUiState(selectedFilter = WatchlistSelectFilter.SHARES),
        {},
        {},
        {},
        {},
    )
}
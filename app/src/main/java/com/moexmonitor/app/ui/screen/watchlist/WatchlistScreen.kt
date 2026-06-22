package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moexmonitor.app.ui.screen.watchlist.WatchlistUiAction.SmartRefreshClicked
import kotlinx.coroutines.flow.collectLatest

@Composable
fun WatchlistScreen(
    onClickAddIsin: () -> Unit = {},
    onOpenSecurityDetails: (String) -> Unit = {},
    viewModel: WatchlistViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collectLatest { effect ->
            when (effect) {
                WatchlistUiEffect.NavigateToAddSecurity -> onClickAddIsin()
                is WatchlistUiEffect.NavigateToSecurityDetails -> {
                    onOpenSecurityDetails(effect.isin)
                }

                is WatchlistUiEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { contentPadding ->
        WatchlistScreenContent(
            modifier = Modifier.padding(contentPadding),
            innerPadding = PaddingValues(),
            uiState = uiState,
            onAddClick = { viewModel.onAction(WatchlistUiAction.AddClicked) },
            onSecurityClick = { isin ->
                viewModel.onAction(WatchlistUiAction.SecurityClicked(isin))
            },
            onRemove = { viewModel.onAction(WatchlistUiAction.RemoveClicked(it)) },
            onSmartRefresh = { viewModel.onAction(SmartRefreshClicked) },
            onFilterSelected = {viewModel.onAction(WatchlistUiAction.FilterSelected(it))},
            onSearchChange = {viewModel.onAction(WatchlistUiAction.SearchChanged(it))},
            onSortSelected = {viewModel.onAction(WatchlistUiAction.SortChanged(it))},
            onViewTypeSelected = {viewModel.onAction(WatchlistUiAction.ViewTypeChanged(it))},
            onGroupChange = {viewModel.onAction(WatchlistUiAction.GroupChanged)},
            onRemoveFilter = {viewModel.onAction(WatchlistUiAction.FilterRemoved(it))},
            onRemoveSort = {viewModel.onAction(WatchlistUiAction.SortRemoved)},
            onRemoveGroup = {viewModel.onAction(WatchlistUiAction.GroupRemoved)},
            onRemoveViewType = {viewModel.onAction(WatchlistUiAction.ViewTypeRemoved)}
        )
    }
}

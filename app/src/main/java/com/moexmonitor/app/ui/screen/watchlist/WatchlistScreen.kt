package com.moexmonitor.app.ui.screen.watchlist

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        WatchlistScreenContent(
            innerPadding = innerPadding,
            uiState = uiState,
            onAddClick = { viewModel.onAction(WatchlistUiAction.AddClicked) },
            onSecurityClick = { isin ->
                viewModel.onAction(WatchlistUiAction.SecurityClicked(isin))
            },
            onRemove = { viewModel.onAction(WatchlistUiAction.RemoveClicked(it)) },
            onSmartRefresh = { viewModel.onAction(SmartRefreshClicked) },
            onFilterSelected = {viewModel.onAction(WatchlistUiAction.FilterSelected(it))},
        )
    }
}

package com.moexmonitor.app.ui.screen.add

import androidx.compose.foundation.layout.imePadding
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


@Composable
fun AddSecurityScreen(
    onClickSaveIsin: () -> Unit = {},
    viewModel: AddScreenViewModel = hiltViewModel()
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collect { effect ->
            when (effect) {
                is AddScreenUiEffect.IsinSavedSucessefully -> {
                    snackbarHostState.showSnackbar(effect.text)
                    onClickSaveIsin()
                }

                is AddScreenUiEffect.IsinSavedError -> {
                    snackbarHostState.showSnackbar(effect.errorText)
                }
            }
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState, modifier = Modifier.imePadding()) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        AddSecurityScreenContent(
            innerPadding = innerPadding,
            uiState = uiState,
            onIsinChange = { viewModel.onAction(AddScreenUiAction.IsinChanged(it)) },
            onSaveClick = { viewModel.onAction(AddScreenUiAction.SaveClicked) }
        )
    }
}
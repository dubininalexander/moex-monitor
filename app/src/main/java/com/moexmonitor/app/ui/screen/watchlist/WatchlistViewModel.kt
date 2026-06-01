package com.moexmonitor.app.ui.screen.watchlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moexmonitor.app.domain.usecase.ObserveSavedSecuritiesUseCase
import com.moexmonitor.app.domain.usecase.RefreshAllSecuritiesUseCase
import com.moexmonitor.app.domain.usecase.RemoveSecurityUseCase
import com.moexmonitor.app.util.result.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val refreshAllSecuritiesUseCase: RefreshAllSecuritiesUseCase,
    private val removeSecurityUseCase: RemoveSecurityUseCase,
    private val observeSavedSecuritiesUseCase: ObserveSavedSecuritiesUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(WatchlistUiState())
    val uiState: StateFlow<WatchlistUiState> = _uiState.asStateFlow()

    private val _uiEffect = MutableSharedFlow<WatchlistUiEffect>()
    val uiEffect = _uiEffect.asSharedFlow()

    init {
        viewModelScope.launch {
            val secFlow = observeSavedSecuritiesUseCase()

            secFlow
                .onStart {
                    _uiState.update { current -> current.copy(isInitialLoading = true) }
                }
                .catch { error ->
                    _uiState.update { current ->
                        current.copy(
                            errorMessage = error.message,
                            isRefreshing = false,
                            isInitialLoading = false,
                        )
                    }
                }
                .collect {
                    _uiState.update { current ->
                        current.copy(
                            items = it,
                            isInitialLoading = false,
                            isRefreshing = false,
                            errorMessage = null,
                        )
                    }
                }
        }
    }

    fun onAction(action: WatchlistUiAction) {
        when (action) {
            WatchlistUiAction.AddClicked -> {
                viewModelScope.launch {
                    _uiEffect.emit(WatchlistUiEffect.NavigateToAddSecurity)
                }
            }

            WatchlistUiAction.RefreshClicked -> {
                _uiState.update { current -> current.copy(isRefreshing = true) }

                viewModelScope.launch {
                    when (val itemsResult = refreshAllSecuritiesUseCase()) {
                        is AppResult.Error -> {
                            _uiState.update { current ->
                                current.copy(
                                    errorMessage = itemsResult.message,
                                    isRefreshing = false
                                )
                            }
                        }

                        is AppResult.Success -> {

                        }
                    }
                }
            }
            is WatchlistUiAction.SecurityClicked -> {
                viewModelScope.launch {
                    _uiEffect.emit(WatchlistUiEffect.NavigateToSecurityDetails(action.isin))
                }
            }

            is WatchlistUiAction.RemoveClicked -> {
                viewModelScope.launch {
                    when(removeSecurityUseCase(action.isin)) {
                        is AppResult.Success -> {
                            _uiEffect.emit(WatchlistUiEffect.ShowSnackbar("Isin ${action.isin} removed"))
                        }

                        is AppResult.Error -> {
                            _uiEffect.emit(WatchlistUiEffect.ShowSnackbar("Error during deleting"))
                        }
                    }
                }
            }
        }
    }
}
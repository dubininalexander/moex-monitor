package com.moexmonitor.app.ui.screen.watchlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moexmonitor.app.domain.usecase.GetSavedSecuritiesUseCase
import com.moexmonitor.app.domain.usecase.RefreshAllSecuritiesUseCase
import com.moexmonitor.app.domain.usecase.RemoveSecurityUseCase
import com.moexmonitor.app.util.result.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val getSavedSecuritiesUseCase: GetSavedSecuritiesUseCase,
    private val refreshAllSecuritiesUseCase: RefreshAllSecuritiesUseCase,
    private val removeSecurityUseCase: RemoveSecurityUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(WatchlistUiState())
    val uiState: StateFlow<WatchlistUiState> = _uiState.asStateFlow()

    private val _uiEffect = MutableSharedFlow<WatchlistUiEffect>()
    val uiEffect = _uiEffect.asSharedFlow()

    init {
        _uiState.update { current -> current.copy(isInitialLoading = true) }

        viewModelScope.launch {
            when (val newList = getSavedSecuritiesUseCase()) {
                is AppResult.Success -> {
                    _uiState.update { current ->
                        current.copy(
                            items = newList.data,
                            isInitialLoading = false,
                            errorMessage = null
                        )
                    }
                }

                is AppResult.Error -> {
                    _uiState.update { current ->
                        current.copy(
                            errorMessage = newList.message,
                            isInitialLoading = false
                        )
                    }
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
                            when (val newList = getSavedSecuritiesUseCase()) {
                                is AppResult.Success -> {
                                    _uiState.update { current ->
                                        current.copy(
                                            items = newList.data,
                                            isRefreshing = false,
                                            errorMessage = null,
                                            lastRefreshAt = System.currentTimeMillis()
                                        )
                                    }
                                }

                                is AppResult.Error -> {
                                    _uiState.update { current ->
                                        current.copy(
                                            errorMessage = newList.message,
                                            isRefreshing = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            is WatchlistUiAction.SecurityClicked -> {
                viewModelScope.launch {
                    _uiEffect.emit(WatchlistUiEffect.NavigateToSecurityDetails(action.isin))
                }
            }
        }
    }
}
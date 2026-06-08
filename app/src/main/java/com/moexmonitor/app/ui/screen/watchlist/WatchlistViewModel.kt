package com.moexmonitor.app.ui.screen.watchlist

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moexmonitor.app.domain.usecase.ObserveSavedSecuritiesUseCase
import com.moexmonitor.app.domain.usecase.RemoveSecurityUseCase
import com.moexmonitor.app.domain.usecase.SmartRefreshSecuritiesUseCases
import com.moexmonitor.app.domain.usecase.SmartRefreshSessionStatus
import com.moexmonitor.app.util.result.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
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
    private val removeSecurityUseCase: RemoveSecurityUseCase,
    private val observeSavedSecuritiesUseCase: ObserveSavedSecuritiesUseCase,
    private val smartRefreshSecuritiesUseCases: SmartRefreshSecuritiesUseCases
) : ViewModel() {
    private companion object {
        const val SMART_REFRESH_STATUS_HIDE_DELAY_MS = 3_000L
    }

    private val _uiState = MutableStateFlow(WatchlistUiState())
    val uiState: StateFlow<WatchlistUiState> = _uiState.asStateFlow()

    private val _uiEffect = MutableSharedFlow<WatchlistUiEffect>()
    val uiEffect = _uiEffect.asSharedFlow()

    private var smartRefreshJob: Job? = null
    private var smartRefreshStatusHideJob: Job? = null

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
                            isInitialLoading = false,
                        )
                    }
                }
                .collect {
                    _uiState.update { current ->
                        current.copy(
                            items = it,
                            isInitialLoading = false,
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

            is WatchlistUiAction.SecurityClicked -> {
                viewModelScope.launch {
                    _uiEffect.emit(WatchlistUiEffect.NavigateToSecurityDetails(action.isin))
                }
            }

            is WatchlistUiAction.RemoveClicked -> {
                removeHandle(action)
            }

            is WatchlistUiAction.SmartRefreshClicked -> {
                smartRefreshHandle()
            }

            is WatchlistUiAction.FilterSelected -> {
                handleFilterAction(action.filter)
            }
        }
    }

    private fun handleFilterAction(selectFilter: WatchlistSelectFilter) {
        // if user click same filter just ignore
        if(_uiState.value.toolbarUiState.selectedFilter == selectFilter) return

        _uiState.update { current -> current.copy(
            toolbarUiState = WatchlistToolbarUiState(selectFilter)
        ) }
    }

    private fun smartRefreshHandle() {
        if (smartRefreshJob?.isActive == true) {
            smartRefreshJob?.cancel(CancellationException("Canceled by user"))
            updateSmartRefreshUiState(
                sessionStatus = null,
                text = "Canceled",
                autoHide = true
            )
            viewModelScope.launch {
                _uiEffect.emit(WatchlistUiEffect.ShowSnackbar("Smart refresh canceled"))
            }

            return
        }
        smartRefreshJob = viewModelScope.launch {
            try {
                val smartFlow = smartRefreshSecuritiesUseCases()
                smartFlow.collect { status ->
                    when (status) {
                        is SmartRefreshSessionStatus.Started -> {
                            updateSmartRefreshUiState(
                                sessionStatus = status,
                                text = "Started...",
                                errorMessage = null
                            )
                        }

                        is SmartRefreshSessionStatus.InProgress -> {
                            val statusText =
                                "In progress: ${status.completedCount}/${status.totalCount}"
                            updateSmartRefreshUiState(
                                sessionStatus = status,
                                text = statusText,
                                errorMessage = null
                            )
                        }

                        is SmartRefreshSessionStatus.Finished -> {
                            val statusText = if (status.failedCount == 0L) {
                                "Finished successfully"
                            } else {
                                "Finished with errors: ${status.failedCount}/${status.totalCount}"
                            }
                            updateSmartRefreshUiState(
                                sessionStatus = status,
                                text = statusText,
                                errorMessage = null,
                                autoHide = true
                            )
                        }

                        is SmartRefreshSessionStatus.Failed -> {
                            val statusText = "Failed: ${status.message}"
                            updateSmartRefreshUiState(
                                sessionStatus = status,
                                text = statusText,
                                errorMessage = status.message,
                                autoHide = true
                            )
                            _uiEffect.emit(WatchlistUiEffect.ShowSnackbar("Error during smart refresh"))
                        }
                    }
                }
            } catch (c: CancellationException) {
                Log.e("mmm", "VM: CancellationException during collect")
                throw c
            } catch (ex: Throwable) {
                Log.e("mmm", "VM: Throwable during collect")
                val statusText = ex.message ?: "Unexpected error during smart refresh"
                updateSmartRefreshUiState(
                    sessionStatus = null,
                    text = statusText,
                    errorMessage = ex.message,
                    autoHide = true
                )
                _uiEffect.emit(
                    WatchlistUiEffect.ShowSnackbar("Unexpected error during smart refresh")
                )
            } finally {
                smartRefreshJob = null
            }
        }
    }

    private fun updateSmartRefreshUiState(
        sessionStatus: SmartRefreshSessionStatus?,
        text: String?,
        errorMessage: String? = null,
        autoHide: Boolean = false
    ) {
        smartRefreshStatusHideJob?.cancel()
        smartRefreshStatusHideJob = null

        _uiState.update { current ->
            current.copy(
                errorMessage = errorMessage,
                smartRefreshSessionState = SmartRefreshSessionState(sessionStatus, text),
            )
        }

        if (autoHide) {
            scheduleSmartRefreshStatusHide()
        }
    }

    private fun scheduleSmartRefreshStatusHide() {
        smartRefreshStatusHideJob?.cancel()
        smartRefreshStatusHideJob = viewModelScope.launch {
            delay(SMART_REFRESH_STATUS_HIDE_DELAY_MS)
            _uiState.update { current ->
                if (
                    current.smartRefreshSessionState.smartRefreshSessionStatus is SmartRefreshSessionStatus.Started ||
                    current.smartRefreshSessionState.smartRefreshSessionStatus is SmartRefreshSessionStatus.InProgress
                ) {
                    current
                } else {
                    current.copy(
                        smartRefreshSessionState = SmartRefreshSessionState(null, null),
                    )
                }
            }
            smartRefreshStatusHideJob = null
        }
    }

    private fun removeHandle(action: WatchlistUiAction.RemoveClicked) {
        viewModelScope.launch {
            when (removeSecurityUseCase(action.isin)) {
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
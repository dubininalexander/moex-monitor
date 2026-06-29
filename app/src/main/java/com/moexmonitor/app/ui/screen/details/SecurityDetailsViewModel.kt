package com.moexmonitor.app.ui.screen.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.usecase.GetSavedSecurityByIsinUseCase
import com.moexmonitor.app.domain.usecase.RefreshSecurityUseCase
import com.moexmonitor.app.domain.usecase.RequestAiAnalysisUseCase
import com.moexmonitor.app.ui.navigation.SecurityDetails
import com.moexmonitor.app.util.result.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SecurityDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getSavedSecurityByIsinUseCase: GetSavedSecurityByIsinUseCase,
    private val refreshSecurityUseCase: RefreshSecurityUseCase,
    private val requestAiAnalysisUseCase: RequestAiAnalysisUseCase,
) : ViewModel() {

    private val isin: String = checkNotNull(savedStateHandle[SecurityDetails.ARG_ISIN])

    private val _uiState = MutableStateFlow(SecurityDetailsUiState(isin = isin))
    val uiState: StateFlow<SecurityDetailsUiState> = _uiState.asStateFlow()

    private val _uiEffect = MutableSharedFlow<SecurityDetailsUiEffect>()
    val uiEffect = _uiEffect.asSharedFlow()

    init {
        loadSecurityDetails()
    }

    fun onAction(action: SecurityDetailsUiAction) {
        when (action) {
            SecurityDetailsUiAction.RetryClicked -> loadSecurityDetails(forceRefresh = false)
            SecurityDetailsUiAction.RefreshClicked -> loadSecurityDetails(forceRefresh = true)
            SecurityDetailsUiAction.AnalyzeWithAiClicked -> analyzeWithAi()
        }
    }

    private fun loadSecurityDetails(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    isLoading = current.security == null && !forceRefresh,
                    isRefreshing = forceRefresh,
                    contentErrorMessage = null,
                )
            }

            if (forceRefresh) {
                when (val refreshResult = refreshSecurityUseCase(isin)) {
                    is AppResult.Error -> {
                        _uiState.update { current ->
                            current.copy(
                                isLoading = false,
                                isRefreshing = false,
                                contentErrorMessage = refreshResult.message,
                            )
                        }
                        _uiEffect.emit(SecurityDetailsUiEffect.ShowSnackbar("Не удалось обновить данные по бумаге"))
                        return@launch
                    }
                    is AppResult.Success -> {
                        updateSecurity(refreshResult.data)
                    }
                }
            }

            when (val result = getSavedSecurityByIsinUseCase(isin)) {
                is AppResult.Error -> {
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            isRefreshing = false,
                            contentErrorMessage = result.message,
                        )
                    }
                }
                is AppResult.Success -> {
                    updateSecurity(result.data)
                }
            }
        }
    }

    private fun updateSecurity(security: SavedSecurity) {
        _uiState.update { current ->
            current.copy(
                security = security,
                isLoading = false,
                isRefreshing = false,
                contentErrorMessage = null,
            )
        }
    }

    private fun analyzeWithAi() {
        val security = _uiState.value.security ?: return

        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    isAiAnalyzing = true,
                    aiErrorMessage = null,
                )
            }

            try {
                when (val result = requestAiAnalysisUseCase(security)) {
                    is AppResult.Error -> {
                        _uiState.update { current ->
                            current.copy(
                                isAiAnalyzing = false,
                                aiErrorMessage = result.message,
                            )
                        }
                        _uiEffect.emit(SecurityDetailsUiEffect.ShowSnackbar("Ошибка AI-анализа"))
                    }

                    is AppResult.Success -> {
                        _uiState.update { current ->
                            current.copy(
                                isAiAnalyzing = false,
                                aiErrorMessage = null,
                                aiAnalysisResult = result.data,
                            )
                        }
                        _uiEffect.emit(SecurityDetailsUiEffect.ShowSnackbar("AI-анализ готов"))
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _uiState.update { current ->
                    current.copy(
                        isAiAnalyzing = false,
                        aiErrorMessage = error.message ?: "Не удалось выполнить AI-анализ",
                    )
                }
                _uiEffect.emit(SecurityDetailsUiEffect.ShowSnackbar("Ошибка AI-анализа"))
            }
        }
    }
}
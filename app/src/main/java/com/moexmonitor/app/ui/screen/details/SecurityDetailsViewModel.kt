package com.moexmonitor.app.ui.screen.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moexmonitor.app.domain.models.SavedSecurity
import com.moexmonitor.app.domain.usecase.GetSecurityPriceChartUseCase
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
    private val getSecurityPriceChartUseCase: GetSecurityPriceChartUseCase,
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
            is SecurityDetailsUiAction.ChartPeriodSelected -> selectChartPeriod(action.period)
            SecurityDetailsUiAction.ChartZoomInClicked -> changeChartZoom(delta = 1)
            SecurityDetailsUiAction.ChartZoomOutClicked -> changeChartZoom(delta = -1)
            SecurityDetailsUiAction.ChartZoomResetClicked -> resetChartViewport()
            SecurityDetailsUiAction.ChartPanLeftClicked -> panChart(delta = chartPanStep())
            SecurityDetailsUiAction.ChartPanRightClicked -> panChart(delta = -chartPanStep())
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
                    loadPriceChart(result.data)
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

    private suspend fun loadPriceChart(security: SavedSecurity) {
        val days = _uiState.value.selectedChartPeriod.days
        _uiState.update { current ->
            current.copy(
                isChartLoading = true,
                chartErrorMessage = null,
            )
        }

        when (val result = getSecurityPriceChartUseCase(security, days = days)) {
            is AppResult.Error -> {
                _uiState.update { current ->
                    current.copy(
                        isChartLoading = false,
                        chartErrorMessage = result.message,
                    )
                }
            }

            is AppResult.Success -> {
                _uiState.update { current ->
                    current.copy(
                        isChartLoading = false,
                        chartErrorMessage = null,
                        priceChart = result.data,
                        chartPanOffset = 0,
                    )
                }
            }
        }
    }

    private fun selectChartPeriod(period: SecurityChartPeriod) {
        val currentState = _uiState.value
        if (currentState.selectedChartPeriod == period && currentState.priceChart.isNotEmpty()) {
            return
        }

        _uiState.update { state ->
            state.copy(
                selectedChartPeriod = period,
                chartZoomLevel = 0,
                chartPanOffset = 0,
            )
        }

        currentState.security?.let { security ->
            viewModelScope.launch {
                loadPriceChart(security)
            }
        }
    }

    private fun changeChartZoom(delta: Int) {
        _uiState.update { state ->
            val nextZoom = (state.chartZoomLevel + delta).coerceIn(MIN_CHART_ZOOM_LEVEL, MAX_CHART_ZOOM_LEVEL)
            val maxPan = maxPanOffset(state.priceChart.size, nextZoom)
            state.copy(
                chartZoomLevel = nextZoom,
                chartPanOffset = state.chartPanOffset.coerceIn(0, maxPan),
            )
        }
    }

    private fun resetChartViewport() {
        _uiState.update { state ->
            state.copy(
                chartZoomLevel = 0,
                chartPanOffset = 0,
            )
        }
    }

    private fun panChart(delta: Int) {
        _uiState.update { state ->
            val maxPan = maxPanOffset(state.priceChart.size, state.chartZoomLevel)
            state.copy(
                chartPanOffset = (state.chartPanOffset + delta).coerceIn(0, maxPan),
            )
        }
    }

    private fun chartPanStep(): Int {
        val visible = visibleCandlesCount(_uiState.value.priceChart.size, _uiState.value.chartZoomLevel)
        return (visible / 3).coerceAtLeast(1)
    }

    private fun maxPanOffset(totalCandles: Int, zoomLevel: Int): Int {
        val visible = visibleCandlesCount(totalCandles, zoomLevel)
        return (totalCandles - visible).coerceAtLeast(0)
    }

    private fun visibleCandlesCount(totalCandles: Int, zoomLevel: Int): Int {
        if (totalCandles <= 0) return 0

        return when (zoomLevel) {
            0 -> totalCandles
            1 -> (totalCandles * 0.7f).toInt().coerceIn(MIN_VISIBLE_CANDLES, totalCandles)
            2 -> (totalCandles * 0.5f).toInt().coerceIn(MIN_VISIBLE_CANDLES, totalCandles)
            else -> (totalCandles * 0.35f).toInt().coerceIn(MIN_VISIBLE_CANDLES, totalCandles)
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

    private companion object {
        const val MIN_VISIBLE_CANDLES = 7
        const val MIN_CHART_ZOOM_LEVEL = 0
        const val MAX_CHART_ZOOM_LEVEL = 3
    }
}
package com.moexmonitor.app.ui.screen.details

import androidx.compose.runtime.Stable
import com.moexmonitor.app.domain.models.AiAnalysisResult
import com.moexmonitor.app.domain.models.PriceCandle
import com.moexmonitor.app.domain.models.SavedSecurity

enum class SecurityChartPeriod(val days: Int, val label: String) {
    DAYS_7(7, "7Д"),
    DAYS_30(30, "1М"),
    DAYS_90(90, "3М"),
    DAYS_365(365, "1Г"),
}

@Stable
data class SecurityDetailsUiState(
    val isin: String = "",
    val security: SavedSecurity? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isAiAnalyzing: Boolean = false,
    val isChartLoading: Boolean = false,
    val contentErrorMessage: String? = null,
    val aiErrorMessage: String? = null,
    val chartErrorMessage: String? = null,
    val priceChart: List<PriceCandle> = emptyList(),
    val selectedChartPeriod: SecurityChartPeriod = SecurityChartPeriod.DAYS_30,
    val chartZoomLevel: Int = 0,
    val chartPanOffset: Int = 0,
    val aiAnalysisResult: AiAnalysisResult? = null,
)


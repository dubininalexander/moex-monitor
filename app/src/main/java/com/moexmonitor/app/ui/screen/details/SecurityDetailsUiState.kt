package com.moexmonitor.app.ui.screen.details

import androidx.compose.runtime.Stable
import com.moexmonitor.app.domain.models.AiAnalysisResult
import com.moexmonitor.app.domain.models.SavedSecurity

@Stable
data class SecurityDetailsUiState(
    val isin: String = "",
    val security: SavedSecurity? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isAiAnalyzing: Boolean = false,
    val contentErrorMessage: String? = null,
    val aiErrorMessage: String? = null,
    val aiAnalysisResult: AiAnalysisResult? = null,
)


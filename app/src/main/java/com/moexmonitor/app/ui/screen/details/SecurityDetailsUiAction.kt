package com.moexmonitor.app.ui.screen.details

sealed interface SecurityDetailsUiAction {
    object RetryClicked : SecurityDetailsUiAction
    object RefreshClicked : SecurityDetailsUiAction
    object AnalyzeWithAiClicked : SecurityDetailsUiAction
    data class ChartPeriodSelected(val period: SecurityChartPeriod) : SecurityDetailsUiAction
    object ChartZoomInClicked : SecurityDetailsUiAction
    object ChartZoomOutClicked : SecurityDetailsUiAction
    object ChartZoomResetClicked : SecurityDetailsUiAction
    object ChartPanLeftClicked : SecurityDetailsUiAction
    object ChartPanRightClicked : SecurityDetailsUiAction
}


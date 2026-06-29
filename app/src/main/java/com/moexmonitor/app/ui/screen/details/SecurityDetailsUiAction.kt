package com.moexmonitor.app.ui.screen.details

sealed interface SecurityDetailsUiAction {
    object RetryClicked : SecurityDetailsUiAction
    object RefreshClicked : SecurityDetailsUiAction
    object AnalyzeWithAiClicked : SecurityDetailsUiAction
}


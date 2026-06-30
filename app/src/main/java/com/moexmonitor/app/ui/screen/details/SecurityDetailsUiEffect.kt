package com.moexmonitor.app.ui.screen.details

sealed interface SecurityDetailsUiEffect {
    data class ShowSnackbar(val message: String) : SecurityDetailsUiEffect
}


package com.moexmonitor.app.ui.screen.add

sealed interface AddScreenUiEffect {
    data class IsinSavedSucessefully(val text: String) : AddScreenUiEffect
    data class IsinSavedError(val errorText: String) : AddScreenUiEffect
}
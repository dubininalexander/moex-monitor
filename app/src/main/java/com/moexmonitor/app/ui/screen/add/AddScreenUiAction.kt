package com.moexmonitor.app.ui.screen.add

sealed interface AddScreenUiAction {
    data class SaveIsinButtonClicked(val isin: String) : AddScreenUiAction
}
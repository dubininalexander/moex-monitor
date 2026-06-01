package com.moexmonitor.app.ui.screen.add

sealed interface AddScreenUiAction {
    data class IsinChanged(val value: String) : AddScreenUiAction
    data object SaveClicked : AddScreenUiAction
}
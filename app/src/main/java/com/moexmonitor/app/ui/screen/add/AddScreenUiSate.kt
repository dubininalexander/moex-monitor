package com.moexmonitor.app.ui.screen.add

data class AddScreenUiSate(val enteredIsin: String ="",
    val errorMessage: String? = null,
    val isSaving : Boolean = false) {
}
package com.moexmonitor.app.ui.screen.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moexmonitor.app.domain.usecase.AddSecurityByIsinUseCase
import com.moexmonitor.app.util.result.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddScreenViewModel @Inject constructor(
    private val addSecurityByIsinUseCase: AddSecurityByIsinUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow<AddScreenUiSate>(AddScreenUiSate())
    val uiState : StateFlow<AddScreenUiSate> = _uiState.asStateFlow()

    private val _uiEffect = MutableSharedFlow<AddScreenUiEffect>()
    val uiEffect = _uiEffect.asSharedFlow()

    fun onAction(action: AddScreenUiAction) {
        when(action) {
            is AddScreenUiAction.SaveIsinButtonClicked -> {
                _uiState.update { current -> current.copy(isSaving = true, errorMessage = null) }
                viewModelScope.launch {
                    when(val result = addSecurityByIsinUseCase(action.isin)){
                        is AppResult.Error -> {
                            _uiState.update { current -> current.copy(isSaving = false, errorMessage = result.message) }
                            _uiEffect.emit(AddScreenUiEffect.IsinSavedError(result.message))
                        }
                        is AppResult.Success -> {
                            _uiState.update { current -> current.copy(isSaving = false, errorMessage = null) }
                            _uiEffect.emit(AddScreenUiEffect.IsinSavedSucessefully("Saved sucessfully"))
                        }
                    }

                }
            }
        }
    }
}
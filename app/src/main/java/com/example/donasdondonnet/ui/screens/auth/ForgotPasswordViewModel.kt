package com.example.donasdondonnet.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.domain.repository.AuthRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ForgotPasswordViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    private val _events = Channel<ForgotPasswordEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onEmailChanged(email: String) {
        _uiState.update {
            it.copy(
                email = email,
                emailError = null,
                errorMessage = null,
            )
        }
    }

    fun onSendResetClicked() {
        val email = _uiState.value.email.trim()

        if (email.isBlank()) {
            _uiState.update { it.copy(emailError = "error_empty_email") }
            return
        }

        if (!email.contains("@") || !email.contains(".")) {
            _uiState.update { it.copy(emailError = "error_invalid_email") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val result = authRepository.sendPasswordReset(email)

            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSuccessSent = true,
                    )
                }
                _events.send(ForgotPasswordEvent.InstructionsSent)
            }.onFailure { exception ->
                val errorMsg = exception.localizedMessage ?: "Error al enviar correo de recuperación"
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = errorMsg,
                    )
                }
                _events.send(ForgotPasswordEvent.ShowSnackbar(errorMsg))
            }
        }
    }
}

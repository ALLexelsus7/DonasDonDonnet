package com.example.donasdondonnet.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.domain.model.UserRole
import com.example.donasdondonnet.domain.repository.AuthRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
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

    fun onPasswordChanged(password: String) {
        _uiState.update {
            it.copy(
                password = password,
                passwordError = null,
                errorMessage = null,
            )
        }
    }

    fun onRoleSelected(role: UserRole) {
        _uiState.update {
            it.copy(
                selectedRole = role,
                errorMessage = null,
            )
        }
    }

    fun onLoginClicked() {
        val currentState = _uiState.value
        val email = currentState.email.trim()
        val password = currentState.password

        var hasError = false
        var emailErr: String? = null
        var passwordErr: String? = null

        if (email.isBlank()) {
            emailErr = "error_empty_email"
            hasError = true
        } else if (!email.contains("@") || !email.contains(".")) {
            emailErr = "error_invalid_email"
            hasError = true
        }

        if (password.isBlank()) {
            passwordErr = "error_empty_password"
            hasError = true
        } else if (password.length < 6) {
            passwordErr = "error_short_password"
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    emailError = emailErr,
                    passwordError = passwordErr,
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val result = authRepository.signIn(
                email = email,
                password = password,
                expectedRole = currentState.selectedRole,
            )

            result.onSuccess { user ->
                _uiState.update { it.copy(isLoading = false) }
                _events.send(LoginEvent.NavigateToHome(user.role))
            }.onFailure { exception ->
                val errorMsg = exception.localizedMessage ?: "Error al iniciar sesión"
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = errorMsg,
                    )
                }
                _events.send(LoginEvent.ShowSnackbar(errorMsg))
            }
        }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}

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

class RegisterViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _events = Channel<RegisterEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onNameChanged(name: String) {
        _uiState.update { it.copy(name = name, nameError = null, errorMessage = null) }
    }

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(email = email, emailError = null, errorMessage = null) }
    }

    fun onPhoneChanged(phone: String) {
        _uiState.update { it.copy(phone = phone, phoneError = null, errorMessage = null) }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update { it.copy(password = password, passwordError = null, errorMessage = null) }
    }

    fun onConfirmPasswordChanged(confirmPassword: String) {
        _uiState.update {
            it.copy(
                confirmPassword = confirmPassword,
                confirmPasswordError = null,
                errorMessage = null,
            )
        }
    }

    fun onRegisterClicked() {
        val state = _uiState.value
        val name = state.name.trim()
        val email = state.email.trim()
        val phone = state.phone.trim()
        val password = state.password
        val confirmPassword = state.confirmPassword

        var hasError = false
        var nameErr: String? = null
        var emailErr: String? = null
        var phoneErr: String? = null
        var passwordErr: String? = null
        var confirmPasswordErr: String? = null

        if (name.isBlank()) {
            nameErr = "error_empty_name"
            hasError = true
        }

        if (email.isBlank()) {
            emailErr = "error_empty_email"
            hasError = true
        } else if (!email.contains("@") || !email.contains(".")) {
            emailErr = "error_invalid_email"
            hasError = true
        }

        if (phone.isBlank()) {
            phoneErr = "error_empty_phone"
            hasError = true
        } else if (phone.length != 10 || !phone.all { it.isDigit() }) {
            phoneErr = "error_invalid_phone"
            hasError = true
        }

        if (password.isBlank()) {
            passwordErr = "error_empty_password"
            hasError = true
        } else if (password.length < 6) {
            passwordErr = "error_short_password"
            hasError = true
        }

        if (confirmPassword != password) {
            confirmPasswordErr = "error_passwords_mismatch"
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    emailError = emailErr,
                    phoneError = phoneErr,
                    passwordError = passwordErr,
                    confirmPasswordError = confirmPasswordErr,
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val result = authRepository.registerCustomer(
                name = name,
                email = email,
                password = password,
                phone = phone,
            )

            result.onSuccess {
                _uiState.update { it.copy(isLoading = false) }
                _events.send(RegisterEvent.Success)
            }.onFailure { exception ->
                val errorMsg = exception.localizedMessage ?: "Error al registrar cuenta"
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = errorMsg,
                    )
                }
                _events.send(RegisterEvent.ShowSnackbar(errorMsg))
            }
        }
    }
}

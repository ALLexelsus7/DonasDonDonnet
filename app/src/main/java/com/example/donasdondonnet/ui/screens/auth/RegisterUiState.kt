package com.example.donasdondonnet.ui.screens.auth

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val errorMessage: String? = null,
)

sealed interface RegisterEvent {
    data object Success : RegisterEvent
    data class ShowSnackbar(val message: String) : RegisterEvent
}

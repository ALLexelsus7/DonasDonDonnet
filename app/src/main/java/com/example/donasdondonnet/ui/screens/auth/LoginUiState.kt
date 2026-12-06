package com.example.donasdondonnet.ui.screens.auth

import com.example.donasdondonnet.domain.model.UserRole

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val selectedRole: UserRole = UserRole.CUSTOMER,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
)

sealed interface LoginEvent {
    data class NavigateToHome(val role: UserRole) : LoginEvent
    data class ShowSnackbar(val message: String) : LoginEvent
}

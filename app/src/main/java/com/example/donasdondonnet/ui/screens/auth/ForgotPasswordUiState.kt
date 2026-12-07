package com.example.donasdondonnet.ui.screens.auth

data class ForgotPasswordUiState(
    val email: String = "",
    val isLoading: Boolean = false,
    val isSuccessSent: Boolean = false,
    val emailError: String? = null,
    val errorMessage: String? = null,
)

sealed interface ForgotPasswordEvent {
    data object InstructionsSent : ForgotPasswordEvent
    data class ShowSnackbar(val message: String) : ForgotPasswordEvent
}

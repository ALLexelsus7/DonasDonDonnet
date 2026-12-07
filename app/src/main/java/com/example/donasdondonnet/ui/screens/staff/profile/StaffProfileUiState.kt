package com.example.donasdondonnet.ui.screens.staff.profile

import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.ThemeMode
import com.example.donasdondonnet.domain.model.UserRole
import com.example.donasdondonnet.ui.screens.staff.StaffMessage

data class StaffClaimUi(
    val id: String,
    val productTitle: String?,
    val productId: String,
    val claimedAt: Long,
)

data class StaffProfileUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val email: String = "",
    val role: UserRole = UserRole.STAFF,
    val employeeCode: String? = null,
    val hireDate: Long? = null,
    /** El usuario activo no tiene perfil de empleado (no puede reclamar). */
    val isProfileMissing: Boolean = false,
    val monthlyLimit: Int = 0,
    val claimsThisMonth: List<StaffClaimUi> = emptyList(),
    val hasClaimedToday: Boolean = false,
    /** Productos activos con existencias que se pueden reclamar. */
    val claimableProducts: List<Product> = emptyList(),
    val productPendingClaim: Product? = null,
    val isClaiming: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val isSigningOut: Boolean = false,
) {
    val usedThisMonth: Int get() = claimsThisMonth.size
    val remainingThisMonth: Int get() = (monthlyLimit - usedThisMonth).coerceAtLeast(0)
    val canClaim: Boolean
        get() = !isProfileMissing && !hasClaimedToday && remainingThisMonth > 0 && !isClaiming
}

sealed interface StaffProfileEvent {
    /** Reclamo exitoso: la pantalla reproduce el jingle y muestra el mensaje. */
    data class ClaimSucceeded(val message: StaffMessage) : StaffProfileEvent
    data class ShowMessage(val message: StaffMessage) : StaffProfileEvent
    data object SignedOut : StaffProfileEvent
}

package com.example.donasdondonnet.ui.screens.staff.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.EmployeeFreeClaim
import com.example.donasdondonnet.domain.model.EmployeeProfile
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.ThemeMode
import com.example.donasdondonnet.domain.model.User
import com.example.donasdondonnet.domain.model.UserRole
import com.example.donasdondonnet.domain.repository.AuthRepository
import com.example.donasdondonnet.domain.repository.CatalogRepository
import com.example.donasdondonnet.domain.repository.PreferencesRepository
import com.example.donasdondonnet.domain.repository.StaffRepository
import com.example.donasdondonnet.domain.usecase.ClaimEmployeeFreeProductUseCase
import com.example.donasdondonnet.domain.usecase.StaffRuleException
import com.example.donasdondonnet.ui.screens.staff.StaffMessage
import com.example.donasdondonnet.ui.screens.staff.toStaffMessage
import com.example.donasdondonnet.ui.screens.staff.todayIso
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StaffProfileViewModel(
    private val authRepository: AuthRepository,
    private val preferencesRepository: PreferencesRepository,
    private val staffRepository: StaffRepository,
    catalogRepository: CatalogRepository,
    private val claimFreeProduct: ClaimEmployeeFreeProductUseCase,
) : ViewModel() {

    private data class LocalState(
        val productPendingClaim: Product? = null,
        val isClaiming: Boolean = false,
        val isSigningOut: Boolean = false,
    )

    private data class EmployeeData(
        val user: User?,
        val profile: EmployeeProfile?,
        val claims: List<EmployeeFreeClaim>,
        val userId: String?,
    )

    private val localState = MutableStateFlow(LocalState())

    private val _events = Channel<StaffProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val employeeData: Flow<EmployeeData> = preferencesRepository.observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(EmployeeData(user = null, profile = null, claims = emptyList(), userId = null))
            } else {
                combine(
                    authRepository.observeCurrentUser().catch { emit(null) },
                    staffRepository.observeEmployeeProfile(userId),
                    staffRepository.observeMonthlyFreeClaims(userId, todayIso().take(7)),
                ) { user, profile, claims -> EmployeeData(user, profile, claims, userId) }
            }
        }

    val uiState: StateFlow<StaffProfileUiState> = combine(
        employeeData,
        catalogRepository.observeProducts(),
        preferencesRepository.observeThemeMode(),
        localState,
    ) { data, products, themeMode, local ->
        buildState(data, products, themeMode, local)
    }.catch { error ->
        _events.send(StaffProfileEvent.ShowMessage(error.toStaffMessage()))
        emit(StaffProfileUiState(isLoading = false, isProfileMissing = true))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StaffProfileUiState(),
    )

    fun onClaimClicked(product: Product) {
        if (!uiState.value.canClaim) return
        localState.update { it.copy(productPendingClaim = product) }
    }

    fun onDismissClaim() {
        localState.update { it.copy(productPendingClaim = null) }
    }

    fun onConfirmClaim() {
        val product = localState.value.productPendingClaim ?: return
        if (localState.value.isClaiming) return
        localState.update { it.copy(productPendingClaim = null, isClaiming = true) }
        viewModelScope.launch {
            val userId = preferencesRepository.observeActiveUserId().first()
            val result = if (userId == null) {
                Result.failure(StaffRuleException.EmployeeProfileMissing())
            } else {
                claimFreeProduct(employeeId = userId, productId = product.id, today = todayIso())
            }
            result
                .onSuccess {
                    _events.send(
                        StaffProfileEvent.ClaimSucceeded(
                            StaffMessage.Res(R.string.staff_claim_success, listOf(product.title)),
                        ),
                    )
                }
                .onFailure { _events.send(StaffProfileEvent.ShowMessage(it.toStaffMessage())) }
            localState.update { it.copy(isClaiming = false) }
        }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun onSignOut() {
        if (localState.value.isSigningOut) return
        localState.update { it.copy(isSigningOut = true) }
        viewModelScope.launch {
            authRepository.signOut()
                .onSuccess { _events.send(StaffProfileEvent.SignedOut) }
                .onFailure {
                    // Aunque falle Firebase, cerramos la sesión local para no dejar al usuario atorado.
                    try {
                        preferencesRepository.clearSession()
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                    }
                    _events.send(StaffProfileEvent.SignedOut)
                }
        }
    }

    private companion object {
        fun buildState(
            data: EmployeeData,
            products: List<Product>,
            themeMode: ThemeMode,
            local: LocalState,
        ): StaffProfileUiState {
            val today = todayIso()
            val titles = products.associate { it.id to it.title }
            val user = data.user
            return StaffProfileUiState(
                isLoading = false,
                name = user?.name.orEmpty(),
                email = user?.email.orEmpty(),
                role = user?.role ?: UserRole.STAFF,
                employeeCode = data.profile?.employeeCode,
                hireDate = data.profile?.hireDate,
                isProfileMissing = data.profile == null,
                monthlyLimit = data.profile?.monthlyFreeLimit ?: 0,
                claimsThisMonth = data.claims
                    .sortedByDescending { it.claimedAt }
                    .map { claim ->
                        StaffClaimUi(
                            id = claim.id,
                            productTitle = titles[claim.productId],
                            productId = claim.productId,
                            claimedAt = claim.claimedAt,
                        )
                    },
                hasClaimedToday = data.claims.any { it.claimDate == today },
                claimableProducts = products.filter { it.isActive && it.stock > 0 }.sortedBy { it.title },
                productPendingClaim = local.productPendingClaim,
                isClaiming = local.isClaiming,
                themeMode = themeMode,
                isSigningOut = local.isSigningOut,
            )
        }
    }
}

package com.example.donasdondonnet.ui.screens.customer.loyalty

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.core.sensors.ShakeDetector
import com.example.donasdondonnet.domain.model.Coupon
import com.example.donasdondonnet.domain.repository.CatalogRepository
import com.example.donasdondonnet.domain.repository.LoyaltyRepository
import com.example.donasdondonnet.domain.repository.PreferencesRepository
import com.example.donasdondonnet.domain.usecase.RedeemRewardUseCase
import com.example.donasdondonnet.domain.usecase.TriggerShakeSurpriseUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
class LoyaltyViewModel(
    private val loyaltyRepository: LoyaltyRepository,
    catalogRepository: CatalogRepository,
    preferencesRepository: PreferencesRepository,
    private val redeemRewardUseCase: RedeemRewardUseCase,
    private val triggerShakeSurpriseUseCase: TriggerShakeSurpriseUseCase,
    private val shakeDetector: ShakeDetector,
) : ViewModel() {

    private val recentShakeCoupon = MutableStateFlow<Coupon?>(null)
    private val isProcessing = MutableStateFlow(false)

    private val _events = MutableSharedFlow<LoyaltyEvent>()
    val events: SharedFlow<LoyaltyEvent> = _events.asSharedFlow()

    private val activeCustomerId: StateFlow<String> = preferencesRepository
        .observeActiveUserId()
        .combine(MutableStateFlow(DEFAULT_CUSTOMER_ID)) { active, fallback -> active ?: fallback }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DEFAULT_CUSTOMER_ID,
        )

    private val customerProfileFlow = activeCustomerId.flatMapLatest { customerId ->
        loyaltyRepository.observeCustomerProfile(customerId)
    }

    private val customerCouponsFlow = activeCustomerId.flatMapLatest { customerId ->
        loyaltyRepository.observeCustomerCoupons(customerId)
    }

    val uiState: StateFlow<LoyaltyUiState> = combine(
        customerProfileFlow,
        customerCouponsFlow,
        catalogRepository.observeProducts(),
        loyaltyRepository.observeLoyaltySettings(),
        combine(recentShakeCoupon, isProcessing) { coupon, loading -> coupon to loading },
    ) { profile, coupons, products, settings, (shakeCoupon, processing) ->
        val basePoints = settings?.pointsToRedeem ?: 1_500
        val rewardProducts = products
            .filter { it.isActive && it.isRewardEligible }
            .map { product ->
                // Scale points cost gently based on price around loyalty_settings.pointsToRedeem
                val scaledCost = ((product.price / 48.0) * basePoints)
                    .roundToInt()
                    .let { ((it + 50) / 100) * 100 }
                    .coerceAtLeast(basePoints)
                RewardProductUi(product = product, pointsCost = scaledCost)
            }

        LoyaltyUiState(
            points = profile?.loyaltyPoints ?: 0,
            activeCoupons = coupons.filterNot { it.isRedeemed },
            rewardProducts = rewardProducts,
            isAccelerometerAvailable = shakeDetector.isAvailable,
            recentShakeCoupon = shakeCoupon,
            isProcessing = processing,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LoyaltyUiState(isAccelerometerAvailable = shakeDetector.isAvailable),
    )

    init {
        observeDeviceShakes()
    }

    private fun observeDeviceShakes() {
        viewModelScope.launch {
            shakeDetector.observeShakes().collect {
                if (uiState.value.isShakeUnlocked && !isProcessing.value && recentShakeCoupon.value == null) {
                    triggerShakeSurprise()
                }
            }
        }
    }

    fun onSimulateShake() {
        triggerShakeSurprise()
    }

    fun onDismissShakeDialog() {
        recentShakeCoupon.value = null
    }

    fun onRedeemReward(reward: RewardProductUi) {
        if (isProcessing.value) return
        viewModelScope.launch {
            isProcessing.value = true
            val result = redeemRewardUseCase(
                customerId = activeCustomerId.value,
                product = reward.product,
                pointsCost = reward.pointsCost,
            )
            result.onSuccess {
                _events.emit(LoyaltyEvent.RewardRedeemed(reward.product.title))
            }.onFailure { error ->
                _events.emit(LoyaltyEvent.ErrorMessage(error.message ?: "No se pudo completar el canje."))
            }
            isProcessing.value = false
        }
    }

    private fun triggerShakeSurprise() {
        if (isProcessing.value) return
        viewModelScope.launch {
            isProcessing.value = true
            val result = triggerShakeSurpriseUseCase(activeCustomerId.value)
            result.onSuccess { coupon ->
                recentShakeCoupon.value = coupon
            }.onFailure { error ->
                _events.emit(
                    LoyaltyEvent.ErrorMessage(
                        error.message ?: "Aún no alcanzas los puntos para Shake to Surprise.",
                    ),
                )
            }
            isProcessing.value = false
        }
    }

    companion object {
        private const val DEFAULT_CUSTOMER_ID = "demo-customer-1"
    }
}

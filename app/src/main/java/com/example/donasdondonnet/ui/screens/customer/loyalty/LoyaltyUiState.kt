package com.example.donasdondonnet.ui.screens.customer.loyalty

import com.example.donasdondonnet.domain.model.Coupon
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.usecase.TriggerShakeSurpriseUseCase

data class RewardProductUi(
    val product: Product,
    val pointsCost: Int,
)

enum class LoyaltyTier {
    BRONZE,
    SILVER,
    GOLD,
}

data class LoyaltyUiState(
    val points: Int = 0,
    val shakeThreshold: Int = TriggerShakeSurpriseUseCase.SHAKE_SURPRISE_THRESHOLD_POINTS,
    val activeCoupons: List<Coupon> = emptyList(),
    val rewardProducts: List<RewardProductUi> = emptyList(),
    val isAccelerometerAvailable: Boolean = true,
    val recentShakeCoupon: Coupon? = null,
    val isProcessing: Boolean = false,
) {
    val isShakeUnlocked: Boolean
        get() = points >= shakeThreshold

    val pointsRemainingForShake: Int
        get() = (shakeThreshold - points).coerceAtLeast(0)

    val progressToShake: Float
        get() = (points.toFloat() / shakeThreshold.toFloat()).coerceIn(0f, 1f)

    val tier: LoyaltyTier
        get() = when {
            points >= 4_000 -> LoyaltyTier.GOLD
            points >= 2_000 -> LoyaltyTier.SILVER
            else -> LoyaltyTier.BRONZE
        }

    val multiplierLabel: String
        get() = when (tier) {
            LoyaltyTier.GOLD -> "2x"
            LoyaltyTier.SILVER -> "1.5x"
            LoyaltyTier.BRONZE -> "1x"
        }
}

sealed interface LoyaltyEvent {
    data class RewardRedeemed(val productTitle: String) : LoyaltyEvent
    data class ErrorMessage(val message: String) : LoyaltyEvent
}

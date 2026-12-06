package com.example.donasdondonnet.domain.usecase

import com.example.donasdondonnet.domain.model.Coupon
import com.example.donasdondonnet.domain.repository.LoyaltyRepository
import kotlinx.coroutines.flow.first

class TriggerShakeSurpriseUseCase(
    private val loyaltyRepository: LoyaltyRepository,
) {
    suspend operator fun invoke(customerId: String): Result<Coupon> {
        val profile = loyaltyRepository.observeCustomerProfile(customerId).first()
            ?: return Result.failure(IllegalStateException("Perfil de cliente no encontrado."))

        if (profile.loyaltyPoints < SHAKE_SURPRISE_THRESHOLD_POINTS) {
            return Result.failure(
                IllegalStateException(
                    "Necesitas al menos $SHAKE_SURPRISE_THRESHOLD_POINTS puntos para activar Shake to Surprise.",
                ),
            )
        }

        return loyaltyRepository.grantShakeSurpriseCoupon(customerId)
    }

    companion object {
        const val SHAKE_SURPRISE_THRESHOLD_POINTS = 5_000
    }
}

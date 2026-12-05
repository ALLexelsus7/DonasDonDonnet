package com.example.donasdondonnet.domain.usecase

import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.RewardRedemption
import com.example.donasdondonnet.domain.repository.LoyaltyRepository
import kotlinx.coroutines.flow.first

class RedeemRewardUseCase(
    private val loyaltyRepository: LoyaltyRepository,
) {
    suspend operator fun invoke(
        customerId: String,
        product: Product,
        pointsCost: Int,
    ): Result<RewardRedemption> {
        if (!product.isRewardEligible || !product.isActive) {
            return Result.failure(
                IllegalStateException("Este producto no está disponible para canje de recompensas."),
            )
        }

        if (pointsCost <= 0) {
            return Result.failure(IllegalArgumentException("El costo en puntos debe ser mayor a cero."))
        }

        val profile = loyaltyRepository.observeCustomerProfile(customerId).first()
            ?: return Result.failure(IllegalStateException("Perfil de cliente no encontrado."))

        if (profile.loyaltyPoints < pointsCost) {
            return Result.failure(
                IllegalStateException("No cuentas con suficientes puntos para este canje."),
            )
        }

        return loyaltyRepository.redeemReward(
            customerId = customerId,
            productId = product.id,
            pointsSpent = pointsCost,
        )
    }
}

package com.example.donasdondonnet.domain.usecase

import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.needsEvidenceToAdvance
import com.example.donasdondonnet.domain.model.nextStaffStatus
import com.example.donasdondonnet.domain.repository.OrderRepository

/**
 * Avanza un pedido al siguiente estado del flujo del personal:
 * Pendiente → Horneando → Listo (recoger) / En camino (domicilio) → Entregado.
 * Un pedido a domicilio no se marca como entregado sin foto de evidencia.
 */
class AdvanceOrderStatusUseCase(
    private val orderRepository: OrderRepository,
) {
    suspend operator fun invoke(
        order: Order,
        staffUserId: String,
        evidenceUri: String? = null,
    ): Result<OrderStatus> {
        val next = order.nextStaffStatus()
            ?: return Result.failure(StaffRuleException.OrderAlreadyFinished())

        if (order.needsEvidenceToAdvance()) {
            if (evidenceUri.isNullOrBlank() && order.deliveryEvidenceUri.isNullOrBlank()) {
                return Result.failure(StaffRuleException.DeliveryEvidenceRequired())
            }
            if (!evidenceUri.isNullOrBlank()) {
                orderRepository.attachDeliveryEvidence(order.id, evidenceUri)
                    .onFailure { return Result.failure(it) }
            }
        }

        return orderRepository.updateOrderStatus(
            orderId = order.id,
            newStatus = next,
            changedByUserId = staffUserId,
        ).map { next }
    }
}

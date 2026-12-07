package com.example.donasdondonnet.domain.usecase

import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.isFinal
import com.example.donasdondonnet.domain.repository.OrderRepository

/** Cancela un pedido que aún no termina. El repositorio regresa el stock al inventario. */
class CancelOrderUseCase(
    private val orderRepository: OrderRepository,
) {
    suspend operator fun invoke(order: Order, staffUserId: String): Result<Unit> {
        if (order.status.isFinal) {
            return Result.failure(StaffRuleException.OrderAlreadyFinished())
        }
        return orderRepository.updateOrderStatus(
            orderId = order.id,
            newStatus = OrderStatus.CANCELLED,
            changedByUserId = staffUserId,
        )
    }
}

package com.example.donasdondonnet.data.repository.fake

import com.example.donasdondonnet.core.location.RoutePolylineHelper
import com.example.donasdondonnet.domain.model.FulfillmentType
import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderItem
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.OrderStatusHistory
import com.example.donasdondonnet.domain.repository.OrderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * TODO(Bloque 1): Replace with Room + Firestore OrderRepositoryImpl in RepositoryModule.kt.
 */
class InMemoryOrderRepository : OrderRepository {

    private val now = System.currentTimeMillis()

    private val orders = MutableStateFlow(
        listOf(
            Order(
                id = "DD-284",
                userId = InMemoryLoyaltyRepository.DEFAULT_DEMO_CUSTOMER_ID,
                fulfillmentType = FulfillmentType.DELIVERY,
                businessDate = "2026-12-05",
                orderNumber = "#DD-284",
                createdAt = now - 22 * 60_000L,
                status = OrderStatus.ON_THE_WAY,
                estimatedReadyAt = now + 8 * 60_000L,
                preparedBy = "emp-01",
                subtotal = 100.0,
                discountAmount = 10.0,
                totalAmount = 90.0,
                deliveryAddress = "Av. Providencia 2450, Guadalajara, Jal.",
                deliveryLat = RoutePolylineHelper.DEFAULT_CUSTOMER_DESTINATION.latitude,
                deliveryLng = RoutePolylineHelper.DEFAULT_CUSTOMER_DESTINATION.longitude,
                items = listOf(
                    OrderItem(
                        id = "item-1",
                        orderId = "DD-284",
                        productId = "prod-caramelo",
                        productTitle = "Caramelo Don Don",
                        quantity = 1,
                        unitPrice = 52.0,
                    ),
                    OrderItem(
                        id = "item-2",
                        orderId = "DD-284",
                        productId = "prod-fresa",
                        productTitle = "Fresa Feliz",
                        quantity = 1,
                        unitPrice = 48.0,
                    ),
                ),
            ),
        ),
    )

    private val historyByOrder = MutableStateFlow(
        mapOf(
            "DD-284" to listOf(
                OrderStatusHistory(
                    id = "hist-1",
                    orderId = "DD-284",
                    status = OrderStatus.PENDING,
                    changedBy = InMemoryLoyaltyRepository.DEFAULT_DEMO_CUSTOMER_ID,
                    changedAt = now - 22 * 60_000L,
                ),
                OrderStatusHistory(
                    id = "hist-2",
                    orderId = "DD-284",
                    status = OrderStatus.BAKING,
                    changedBy = "emp-01",
                    changedAt = now - 16 * 60_000L,
                ),
                OrderStatusHistory(
                    id = "hist-3",
                    orderId = "DD-284",
                    status = OrderStatus.ON_THE_WAY,
                    changedBy = "emp-01",
                    changedAt = now - 6 * 60_000L,
                ),
            ),
        ),
    )

    override fun observeCustomerOrders(userId: String): Flow<List<Order>> =
        orders.map { list -> list.filter { it.userId == userId } }

    override fun observeAllActiveOrders(): Flow<List<Order>> =
        orders.map { list -> list.filterNot { it.status == OrderStatus.DELIVERED || it.status == OrderStatus.CANCELLED } }

    override fun observeOrdersByBusinessDate(businessDate: String): Flow<List<Order>> =
        orders.map { list -> list.filter { it.businessDate == businessDate }.sortedBy { it.createdAt } }

    override fun observeOrderById(orderId: String): Flow<Order?> =
        orders.map { list -> list.firstOrNull { it.id == orderId } ?: list.firstOrNull() }

    override fun observeOrderStatusHistory(orderId: String): Flow<List<OrderStatusHistory>> =
        historyByOrder.map { map -> map[orderId] ?: emptyList() }

    override suspend fun createOrder(order: Order): Result<Order> {
        orders.update { it + order }
        historyByOrder.update { map ->
            map + (
                order.id to listOf(
                    OrderStatusHistory(
                        id = "hist-${UUID.randomUUID().toString().take(6)}",
                        orderId = order.id,
                        status = order.status,
                        changedBy = order.userId,
                        changedAt = System.currentTimeMillis(),
                    ),
                )
                )
        }
        return Result.success(order)
    }

    override suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        changedByUserId: String,
    ): Result<Unit> {
        val timestamp = System.currentTimeMillis()
        orders.update { list ->
            list.map { order ->
                if (order.id == orderId) order.copy(status = newStatus) else order
            }
        }
        historyByOrder.update { map ->
            val current = map[orderId].orEmpty()
            val entry = OrderStatusHistory(
                id = "hist-${UUID.randomUUID().toString().take(6)}",
                orderId = orderId,
                status = newStatus,
                changedBy = changedByUserId,
                changedAt = timestamp,
            )
            map + (orderId to (current.filterNot { it.status == newStatus } + entry))
        }
        return Result.success(Unit)
    }

    override suspend fun attachDeliveryEvidence(orderId: String, localPhotoUri: String): Result<String> {
        orders.update { list ->
            list.map { order ->
                if (order.id == orderId) order.copy(deliveryEvidenceUri = localPhotoUri) else order
            }
        }
        return Result.success(localPhotoUri)
    }
}

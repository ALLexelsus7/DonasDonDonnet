package com.example.donasdondonnet.domain.repository

import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.OrderStatusHistory
import kotlinx.coroutines.flow.Flow

interface OrderRepository {
    fun observeCustomerOrders(userId: String): Flow<List<Order>>
    fun observeAllActiveOrders(): Flow<List<Order>>

    /** Bloque 4: todos los pedidos (cualquier estado) de un día de operación "yyyy-MM-dd". */
    fun observeOrdersByBusinessDate(businessDate: String): Flow<List<Order>>
    fun observeOrderById(orderId: String): Flow<Order?>
    fun observeOrderStatusHistory(orderId: String): Flow<List<OrderStatusHistory>>
    suspend fun createOrder(order: Order): Result<Order>
    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        changedByUserId: String,
    ): Result<Unit>
    suspend fun attachDeliveryEvidence(orderId: String, localPhotoUri: String): Result<String>
}

package com.example.donasdondonnet.domain.model

data class CartItem(
    val product: Product,
    val quantity: Int,
) {
    val lineTotal: Double
        get() = product.price * quantity
}

data class OrderItem(
    val id: String,
    val orderId: String,
    val productId: String,
    val productTitle: String = "",
    val quantity: Int,
    val unitPrice: Double,
)

data class OrderStatusHistory(
    val id: String,
    val orderId: String,
    val status: OrderStatus,
    val changedBy: String,
    val changedAt: Long,
)

data class Order(
    val id: String,
    val userId: String,
    val couponId: String? = null,
    val fulfillmentType: FulfillmentType,
    val businessDate: String,
    val orderNumber: String,
    val createdAt: Long,
    val status: OrderStatus,
    val estimatedReadyAt: Long? = null,
    val preparedBy: String? = null,
    val subtotal: Double,
    val discountAmount: Double = 0.0,
    val totalAmount: Double,
    val deliveryAddress: String? = null,
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val items: List<OrderItem> = emptyList(),
    /** Bloque 4: foto de evidencia de entrega (URI local content:// del FileProvider). */
    val deliveryEvidenceUri: String? = null,
)

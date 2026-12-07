package com.example.donasdondonnet.data.mapper

import com.example.donasdondonnet.data.local.dao.OrderWithDetails
import com.example.donasdondonnet.data.local.entity.OrderStatusHistoryEntity
import com.example.donasdondonnet.domain.model.FulfillmentType
import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderItem
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.OrderStatusHistory
import java.util.Locale

/** "#DD-284" (igual que el mock de UI) */
fun formatOrderNumber(n: Int): String = "#DD-" + String.format(Locale.US, "%03d", n)

fun parseOrderStatus(raw: String): OrderStatus = runCatching { OrderStatus.valueOf(raw) }.getOrDefault(OrderStatus.PENDING)
fun parseFulfillment(raw: String): FulfillmentType = runCatching { FulfillmentType.valueOf(raw) }.getOrDefault(FulfillmentType.PICKUP)

/**
 * Los ids de usuario/cupón y los títulos de producto requieren consultas, por eso llegan ya resueltos.
 * id de dominio del pedido = firebaseId (o "local-N" mientras no tenga).
 */
fun OrderWithDetails.toDomain(
  userDomainId: String,
  preparedByDomainId: String?,
  couponDomainId: String?,
  titles: Map<Int, String>
): Order {
  val orderDomainId = order.firebaseId ?: "$LOCAL_ID_PREFIX${order.id}"
  return Order(
    id = orderDomainId, userId = userDomainId, couponId = couponDomainId,
    fulfillmentType = order.fulfillmentType, businessDate = order.businessDate,
    orderNumber = formatOrderNumber(order.orderNumber), createdAt = order.createdAt,
    status = order.status, estimatedReadyAt = order.estimatedReadyAt, preparedBy = preparedByDomainId,
    subtotal = order.subtotal, discountAmount = order.discountAmount, totalAmount = order.totalAmount,
    deliveryAddress = order.deliveryAddress, deliveryLat = order.deliveryLat, deliveryLng = order.deliveryLng,
    items = items.map {
      OrderItem(
        id = it.id.toString(), orderId = orderDomainId, productId = it.productId.toString(),
        productTitle = titles[it.productId].orEmpty(), quantity = it.quantity, unitPrice = it.unitPrice
      )
    },
    deliveryEvidenceUri = order.deliveryEvidenceUri
  )
}

fun OrderStatusHistoryEntity.toDomain(orderDomainId: String, changedByDomainId: String?) =
  OrderStatusHistory(id.toString(), orderDomainId, status, changedByDomainId ?: "system", changedAt)

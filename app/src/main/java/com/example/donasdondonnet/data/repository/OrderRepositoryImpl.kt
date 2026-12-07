package com.example.donasdondonnet.data.repository

import androidx.room.withTransaction
import com.example.donasdondonnet.data.local.dao.*
import com.example.donasdondonnet.data.local.database.AppDatabase
import com.example.donasdondonnet.data.local.entity.OrderEntity
import com.example.donasdondonnet.data.local.entity.OrderItemEntity
import com.example.donasdondonnet.data.mapper.IsoDates
import com.example.donasdondonnet.data.mapper.toDomain
import com.example.donasdondonnet.data.remote.firebase.FirestoreDataSource
import com.example.donasdondonnet.data.remote.firebase.FirestorePaths
import com.example.donasdondonnet.data.repository.sync.SyncManager
import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.OrderStatusHistory
import com.example.donasdondonnet.domain.repository.OrderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.math.floor

class OrderRepositoryImpl(
  private val db: AppDatabase,
  private val orderDao: OrderDao,
  private val catalogDao: CatalogDao,
  private val couponDao: CouponDao,
  private val userDao: UserDao,
  private val loyaltyDao: LoyaltyDao,
  private val firestore: FirestoreDataSource,
  private val ids: IdResolver,
  private val sync: SyncManager
) : OrderRepository {

  private val activeStatuses = listOf(OrderStatus.PENDING, OrderStatus.BAKING, OrderStatus.READY, OrderStatus.ON_THE_WAY)

  private fun titlesFlow() = catalogDao.observeAllProducts().map { l -> l.associate { it.id to it.title } }

  private suspend fun OrderWithDetails.toDomainOrder(titles: Map<Int, String>): Order {
    val user = order.userId?.let { ids.userToDomain(it) }.orEmpty()
    val prepared = order.preparedBy?.let { ids.userToDomain(it) }
    val coupon = order.couponId?.let { ids.couponToDomain(it) }
    return toDomain(user, prepared, coupon, titles)
  }

  override fun observeCustomerOrders(userId: String): Flow<List<Order>> = flow {
    val local = ids.userToLocal(userId)
    if (local == null) { emit(emptyList()); return@flow }
    emitAll(combine(orderDao.observeByUser(local), titlesFlow()) { orders, titles -> orders.map { it.toDomainOrder(titles) } })
  }

  override fun observeAllActiveOrders(): Flow<List<Order>> =
    combine(orderDao.observeAllByStatus(activeStatuses), titlesFlow()) { orders, titles -> orders.map { it.toDomainOrder(titles) } }

  /** Bloque 4: panel de pedidos del personal (todos los estados del día). */
  override fun observeOrdersByBusinessDate(businessDate: String): Flow<List<Order>> =
    combine(orderDao.observeByBusinessDate(businessDate), titlesFlow()) { orders, titles -> orders.map { it.toDomainOrder(titles) } }

  override fun observeOrderById(orderId: String): Flow<Order?> = flow {
    val local = ids.orderToLocal(orderId)
    if (local == null) { emit(null); return@flow }
    emitAll(combine(orderDao.observeOrder(local), titlesFlow()) { d, titles -> d?.toDomainOrder(titles) })
  }

  override fun observeOrderStatusHistory(orderId: String): Flow<List<OrderStatusHistory>> = flow {
    val local = ids.orderToLocal(orderId)
    if (local == null) { emit(emptyList()); return@flow }
    emitAll(orderDao.observeOrder(local).map { d ->
      d?.history.orEmpty().sortedBy { it.changedAt }.map { h -> h.toDomain(orderId, h.changedBy?.let { ids.userToDomain(it) }) }
    })
  }

  /**
   * Offline-first: todo se guarda primero en Room (stock, cupón, pedido, líneas, estado inicial)
   * en una transacción, y la subida a Firestore ocurre en segundo plano.
   * Se ignoran id, orderNumber y status del Order recibido: los asigna esta capa.
   */
  override suspend fun createOrder(order: Order): Result<Order> = runCatching {
    require(order.items.isNotEmpty()) { "El pedido no tiene productos" }
    val userLocal = ids.userToLocal(order.userId) ?: error("Usuario no encontrado")
    val couponLocal = order.couponId?.let { ids.couponToLocal(it) ?: error("Cupón no encontrado") }
    val businessDate = order.businessDate.ifBlank { IsoDates.today() }

    val localId = db.withTransaction {
      if (couponLocal != null) {
        check(couponDao.getById(couponLocal)?.customerId == userLocal) { "El cupón no pertenece a este cliente" }
        check(couponDao.markRedeemed(couponLocal) > 0) { "El cupón ya fue utilizado" }
      }
      order.items.forEach { item ->
        val pid = item.productId.toIntOrNull() ?: error("Producto inválido")
        check(catalogDao.decrementStock(pid, item.quantity) > 0) {
          "Sin stock suficiente de ${item.productTitle.ifBlank { "un producto" }}"
        }
      }
      val entity = OrderEntity(
        userId = userLocal, couponId = couponLocal, fulfillmentType = order.fulfillmentType,
        businessDate = businessDate, orderNumber = orderDao.nextOrderNumber(businessDate),
        status = OrderStatus.PENDING, estimatedReadyAt = order.estimatedReadyAt,
        subtotal = order.subtotal, discountAmount = order.discountAmount, totalAmount = order.totalAmount,
        deliveryAddress = order.deliveryAddress, deliveryLat = order.deliveryLat, deliveryLng = order.deliveryLng,
        firebaseId = firestore.newId(FirestorePaths.ORDERS), isSynced = false
      )
      orderDao.createOrder(entity, order.items.map {
        OrderItemEntity(productId = it.productId.toInt(), quantity = it.quantity, unitPrice = it.unitPrice)
      })
    }
    sync.pushPendingAsync()
    val titles = catalogDao.getAllProducts().associate { it.id to it.title }
    orderDao.getOrder(localId)!!.toDomainOrder(titles)
  }

  override suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus, changedByUserId: String): Result<Unit> = runCatching {
    val localId = ids.orderToLocal(orderId) ?: error("Pedido no encontrado")
    // changedBy/preparedBy son FK a employee_profiles: si quien cambia es cliente (cancelar) va null
    val employeeLocal = ids.userToLocal(changedByUserId)?.takeIf { userDao.getEmployeeProfile(it) != null }

    db.withTransaction {
      val current = orderDao.getOrder(localId) ?: error("Pedido no encontrado")
      if (current.order.status == newStatus) return@withTransaction
      orderDao.changeStatus(localId, newStatus, employeeLocal)

      if (newStatus == OrderStatus.CANCELLED) {
        current.items.forEach { catalogDao.incrementStock(it.productId, it.quantity) }
      }
      if (newStatus == OrderStatus.DELIVERED) {
        val customer = current.order.userId
        if (customer != null && userDao.getCustomerProfile(customer) != null && loyaltyDao.countEarnForOrder(localId) == 0) {
          val rate = loyaltyDao.getSettings()?.pointsPerCurrencyUnit ?: 10.0
          val points = floor(current.order.totalAmount * rate).toInt()
          if (points > 0) loyaltyDao.earnPoints(customer, localId, points)
        }
      }
    }
    sync.pushPendingAsync()
  }

  /**
   * Bloque 4: guarda en Room la URI local (FileProvider) de la foto de evidencia.
   * No se sube a la nube (Firebase Storage requiere plan Blaze); la foto solo se ve en este dispositivo.
   */
  override suspend fun attachDeliveryEvidence(orderId: String, localPhotoUri: String): Result<String> = runCatching {
    require(localPhotoUri.isNotBlank()) { "La foto de evidencia no es válida" }
    val localId = ids.orderToLocal(orderId) ?: error("Pedido no encontrado")
    check(orderDao.setDeliveryEvidence(localId, localPhotoUri) > 0) { "Pedido no encontrado" }
    localPhotoUri
  }
}

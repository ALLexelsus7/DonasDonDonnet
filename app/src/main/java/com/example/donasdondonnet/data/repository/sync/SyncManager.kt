package com.example.donasdondonnet.data.repository.sync

import androidx.room.withTransaction
import com.example.donasdondonnet.data.local.dao.*
import com.example.donasdondonnet.data.local.database.AppDatabase
import com.example.donasdondonnet.data.local.entity.*
import com.example.donasdondonnet.data.mapper.*
import com.example.donasdondonnet.data.remote.dto.*
import com.example.donasdondonnet.data.remote.firebase.FirestoreDataSource
import com.example.donasdondonnet.data.remote.firebase.FirestorePaths
import com.example.donasdondonnet.data.repository.IdResolver
import com.example.donasdondonnet.data.repository.remoteOrNull
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Sube lo pendiente (isSynced = false) y aplica en Room lo que llega de Firestore.
 * Los ids remotos de movimientos/canjes/reclamos son deterministas, así reintentar nunca duplica.
 */
class SyncManager(
  private val db: AppDatabase,
  private val userDao: UserDao,
  private val catalogDao: CatalogDao,
  private val orderDao: OrderDao,
  private val couponDao: CouponDao,
  private val loyaltyDao: LoyaltyDao,
  private val claimDao: EmployeeClaimDao,
  private val firestore: FirestoreDataSource,
  private val ids: IdResolver
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val pushMutex = Mutex()

  // ======================= PUSH (Room -> Firestore) =======================

  /** Dispara una subida en segundo plano sin bloquear a quien llama. */
  fun pushPendingAsync() { scope.launch { pushPending() } }

  suspend fun pushPending() = pushMutex.withLock {
    couponDao.getUnsynced().forEach { safe { pushCoupon(it) } }
    orderDao.getUnsynced().forEach { safe { pushOrder(it.id) } }
    loyaltyDao.getUnsyncedRedemptions().forEach { safe { pushRedemption(it) } }
    loyaltyDao.getUnsyncedTransactions().forEach { safe { pushTransaction(it) } }
    claimDao.getUnsynced().forEach { safe { pushClaim(it) } }
  }

  private suspend fun safe(block: suspend () -> Unit) {
    try { block() } catch (e: CancellationException) { throw e } catch (_: Exception) { /* se reintenta en el siguiente ciclo */ }
  }

  private suspend fun pushCoupon(c: CouponEntity) {
    val uid = userDao.getById(c.customerId)?.firebaseUid ?: return
    val fid = c.firebaseId ?: firestore.newId(FirestorePaths.COUPONS).also { couponDao.setFirebaseId(c.id, it) }
    val ok = remoteOrNull { firestore.setDocument(FirestorePaths.COUPONS, fid, c.copy(firebaseId = fid).toDto(uid)) }
    if (ok != null) couponDao.markSynced(c.id, fid)
  }

  private suspend fun pushOrder(localId: Int) {
    val d = orderDao.getOrder(localId) ?: return
    val o = d.order
    val fid = o.firebaseId ?: return
    val userUid = o.userId?.let { userDao.getById(it)?.firebaseUid }
    if (o.userId != null && userUid == null) return // el cliente aún no está vinculado a Firebase
    val couponFid = o.couponId?.let { couponDao.firebaseIdOf(it) }
    val dto = OrderDto(
      id = fid, userUid = userUid, couponId = couponFid,
      fulfillmentType = o.fulfillmentType.name, businessDate = o.businessDate, orderNumber = o.orderNumber,
      createdAt = o.createdAt, status = o.status.name, estimatedReadyAt = o.estimatedReadyAt,
      preparedByUid = o.preparedBy?.let { userDao.getById(it)?.firebaseUid },
      subtotal = o.subtotal, discountAmount = o.discountAmount, totalAmount = o.totalAmount,
      deliveryAddress = o.deliveryAddress, deliveryLat = o.deliveryLat, deliveryLng = o.deliveryLng,
      items = d.items.map {
        OrderItemDto(it.productId.toString(), catalogDao.getProduct(it.productId)?.title.orEmpty(), it.quantity, it.unitPrice)
      },
      statusHistory = d.history.sortedBy { it.changedAt }.map {
        OrderStatusDto(it.status.name, it.changedBy?.let { id -> userDao.getById(id)?.firebaseUid }, it.changedAt)
      }
    )
    val number = remoteOrNull { firestore.upsertOrder(fid, dto) } ?: return
    if (number != o.orderNumber) { try { orderDao.updateOrderNumber(localId, number) } catch (_: Exception) { } }
    orderDao.markSynced(localId, fid)
  }

  private fun redemptionRemoteId(uid: String, redeemedAt: Long) = "r_${uid}_$redeemedAt"

  private suspend fun pushRedemption(r: RewardRedemptionEntity) {
    val uid = userDao.getById(r.customerId)?.firebaseUid ?: return
    val fid = redemptionRemoteId(uid, r.redeemedAt)
    val dto = RewardRedemptionDto(
      customerUid = uid, productId = r.productId.toString(), pointsSpent = r.pointsSpent,
      redeemedAt = r.redeemedAt, attendedByUid = r.attendedBy?.let { userDao.getById(it)?.firebaseUid }
    )
    val ok = remoteOrNull { firestore.setDocument(FirestorePaths.REWARD_REDEMPTIONS, fid, dto) }
    if (ok != null) loyaltyDao.markRedemptionSynced(r.id, fid)
  }

  private suspend fun pushTransaction(t: LoyaltyTransactionEntity) {
    val uid = userDao.getById(t.customerId)?.firebaseUid ?: return
    val fid = "t_${uid}_${t.createdAt}_${t.points}"
    val dto = LoyaltyTransactionDto(
      customerUid = uid,
      orderId = t.orderId?.let { orderDao.firebaseIdOf(it) },
      redemptionId = t.redemptionId?.let { rid -> loyaltyDao.getRedemption(rid)?.let { redemptionRemoteId(uid, it.redeemedAt) } },
      points = t.points, type = t.type.name, createdAt = t.createdAt
    )
    val ok = remoteOrNull { firestore.pushLoyaltyTransaction(fid, dto) }
    if (ok != null) loyaltyDao.markTransactionSynced(t.id, fid)
  }

  private suspend fun pushClaim(c: EmployeeFreeClaimEntity) {
    val uid = userDao.getById(c.employeeId)?.firebaseUid ?: return
    val fid = "c_${uid}_${c.claimDate}"
    val dto = EmployeeFreeClaimDto(employeeUid = uid, productId = c.productId.toString(), claimDate = c.claimDate, claimedAt = c.claimedAt)
    val ok = remoteOrNull { firestore.setDocument(FirestorePaths.EMPLOYEE_FREE_CLAIMS, fid, dto) }
    if (ok != null) claimDao.markSynced(c.id, fid)
  }

  // ======================= PULL (Firestore -> Room) =======================

  suspend fun pullCatalogOnce() {
    applyCatalog(firestore.getCategories(), firestore.getSeasons(), firestore.getProducts())
  }

  /** Orden padre -> hijo para respetar las FK. Usa upsert (no REPLACE) para no borrar carrito ni historial. */
  suspend fun applyCatalog(cats: List<CategoryDto>, seasons: List<SeasonDto>, products: List<ProductDto>) {
    db.withTransaction {
      catalogDao.upsertCategories(cats.mapNotNull { it.toEntityOrNull() })
      catalogDao.upsertSeasons(seasons.mapNotNull { it.toEntityOrNull() })
      val validCats = catalogDao.getAllCategoryIds().toSet()
      val validSeasons = catalogDao.getAllSeasonIds().toSet()
      products.forEach { dto ->
        val e = dto.toEntityOrNull() ?: return@forEach
        if (e.categoryId !in validCats) return@forEach
        catalogDao.upsertProducts(listOf(e))
        catalogDao.clearSeasonsOf(e.id)
        catalogDao.upsertProductSeasons(
          dto.seasonIds.mapNotNull { it.toIntOrNull() }.filter { it in validSeasons }.map { ProductSeasonCrossRef(e.id, it) }
        )
      }
    }
  }

  suspend fun applyRemoteSettings(dto: LoyaltySettingsDto) = loyaltyDao.upsertSettings(dto.toEntity())

  suspend fun applyRemoteUser(dto: UserDto) {
    val local = userDao.getByFirebaseUid(dto.uid)?.id ?: return
    dto.customerProfile?.let {
      // no pisar puntos si hay movimientos locales sin subir
      if (loyaltyDao.countUnsyncedTransactions(local) == 0) userDao.setLoyaltyPoints(local, it.loyaltyPoints)
    }
    userDao.setActive(local, dto.isActive)
  }

  suspend fun applyRemoteCoupons(customerUid: String, list: List<CouponDto>) {
    val local = userDao.getByFirebaseUid(customerUid)?.id ?: return
    if (userDao.getCustomerProfile(local) == null) return
    list.forEach { dto ->
      val existing = couponDao.getByFirebaseId(dto.id)
      if (existing == null) {
        couponDao.upsert(dto.toEntity(local))
      } else {
        val merged = existing.copy(redeemedAt = existing.redeemedAt ?: dto.redeemedAt)
        if (merged != existing) couponDao.upsert(merged)
      }
    }
  }

  suspend fun applyRemoteTransactions(customerUid: String, list: List<LoyaltyTransactionDto>) {
    val local = userDao.getByFirebaseUid(customerUid)?.id ?: return
    if (userDao.getCustomerProfile(local) == null) return
    list.forEach { dto ->
      if (dto.points == 0) return@forEach
      if (loyaltyDao.countSimilarTransaction(local, dto.createdAt, dto.points) > 0) return@forEach
      loyaltyDao.insertTransaction(
        LoyaltyTransactionEntity(
          customerId = local, orderId = dto.orderId?.let { orderDao.getByFirebaseId(it)?.id },
          points = dto.points, type = parseTransactionType(dto.type), createdAt = dto.createdAt,
          firebaseId = dto.id, isSynced = true
        )
      )
    }
  }

  /** Aplica un pedido recibido en tiempo real (cliente o staff). */
  suspend fun applyRemoteOrder(dto: OrderDto) {
    val existing = orderDao.getByFirebaseId(dto.id)
    val status = parseOrderStatus(dto.status)
    val preparedBy = dto.preparedByUid?.let { ids.userToLocal(it) }?.takeIf { userDao.getEmployeeProfile(it) != null }

    if (existing != null) {
      if (!existing.isSynced) return // hay cambios locales pendientes; el push los fusiona
      db.withTransaction {
        orderDao.updateOrder(
          existing.copy(
            status = status, preparedBy = preparedBy ?: existing.preparedBy,
            estimatedReadyAt = dto.estimatedReadyAt ?: existing.estimatedReadyAt
          )
        )
        if (dto.orderNumber != existing.orderNumber && dto.orderNumber > 0) {
          try { orderDao.updateOrderNumber(existing.id, dto.orderNumber) } catch (_: Exception) { }
        }
        dto.statusHistory.forEach { h ->
          orderDao.insertHistory(
            OrderStatusHistoryEntity(
              orderId = existing.id, status = parseOrderStatus(h.status),
              changedBy = h.changedByUid?.let { ids.userToLocal(it) }?.takeIf { userDao.getEmployeeProfile(it) != null },
              changedAt = h.changedAt
            )
          )
        }
      }
      return
    }

    val userLocal = dto.userUid?.let { ids.userToLocal(it) }
    val couponLocal = dto.couponId?.let { couponDao.getByFirebaseId(it) }?.takeIf { it.customerId == userLocal }?.id
    db.withTransaction {
      val id = orderDao.insertOrder(
        OrderEntity(
          userId = userLocal, couponId = couponLocal, fulfillmentType = parseFulfillment(dto.fulfillmentType),
          businessDate = dto.businessDate, orderNumber = dto.orderNumber, createdAt = dto.createdAt, status = status,
          estimatedReadyAt = dto.estimatedReadyAt, preparedBy = preparedBy, subtotal = dto.subtotal,
          discountAmount = dto.discountAmount, totalAmount = dto.totalAmount, deliveryAddress = dto.deliveryAddress,
          deliveryLat = dto.deliveryLat, deliveryLng = dto.deliveryLng, firebaseId = dto.id, isSynced = true
        )
      ).toInt()
      orderDao.insertItems(dto.items.mapNotNull {
        val pid = it.productId.toIntOrNull() ?: return@mapNotNull null
        if (catalogDao.getProduct(pid) == null) null else OrderItemEntity(orderId = id, productId = pid, quantity = it.quantity, unitPrice = it.unitPrice)
      })
      dto.statusHistory.forEach { h ->
        orderDao.insertHistory(
          OrderStatusHistoryEntity(
            orderId = id, status = parseOrderStatus(h.status),
            changedBy = h.changedByUid?.let { ids.userToLocal(it) }?.takeIf { userDao.getEmployeeProfile(it) != null },
            changedAt = h.changedAt
          )
        )
      }
    }
  }

  // ======================= Herramienta de desarrollo =======================

  /** Publica en Firestore el catálogo local (categorías, temporadas, productos). Úsalo una vez para poblar la nube. */
  suspend fun publishLocalCatalog() {
    catalogDao.getAllCategories().forEach { firestore.setDocument(FirestorePaths.CATEGORIES, it.id.toString(), it.toDto()) }
    catalogDao.getAllSeasons().forEach {
      firestore.setDocument(FirestorePaths.SEASONS, it.id.toString(), SeasonDto(it.id.toString(), it.name, it.startDate, it.endDate))
    }
    catalogDao.getAllProducts().forEach {
      firestore.setDocument(FirestorePaths.PRODUCTS, it.id.toString(), it.toDto(catalogDao.seasonIdsOf(it.id)))
    }
    firestore.setDocument(
      FirestorePaths.LOYALTY_SETTINGS, FirestorePaths.LOYALTY_SETTINGS_DOC,
      loyaltyDao.getSettings()?.let { LoyaltySettingsDto(it.pointsPerCurrencyUnit, it.pointsToRedeem) } ?: LoyaltySettingsDto()
    )
  }
}

package com.example.donasdondonnet.data.remote.firebase

import com.example.donasdondonnet.data.remote.dto.*
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

object FirestorePaths {
  const val USERS = "users"
  const val CATEGORIES = "categories"
  const val PRODUCTS = "products"
  const val SEASONS = "seasons"
  const val ORDERS = "orders"
  const val LOYALTY_SETTINGS = "loyalty_settings"
  const val LOYALTY_SETTINGS_DOC = "global"
  const val COUPONS = "coupons"
  const val REWARD_REDEMPTIONS = "reward_redemptions"
  const val LOYALTY_TRANSACTIONS = "loyalty_transactions"
  const val EMPLOYEE_FREE_CLAIMS = "employee_free_claims"
  const val COUNTERS = "counters" // counters/{yyyy-MM-dd}.next = siguiente número de pedido
  const val PROMOTIONS = "promotions" // Bloque 4: promociones enviadas por el personal
}

/**
 * Acceso a Cloud Firestore. La persistencia offline de Firestore viene activada por defecto en Android,
 * así que los listeners funcionan con caché sin internet y las escrituras se encolan solas.
 */
class FirestoreDataSource(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {

  // ---------- helpers ----------
  private inline fun <reified T : Any> Query.listen(): Flow<List<T>> = callbackFlow {
    val reg = addSnapshotListener { snap, err ->
      if (err != null) { close(err); return@addSnapshotListener }
      trySend(snap?.documents?.mapNotNull { it.toObject(T::class.java) } ?: emptyList())
    }
    awaitClose { reg.remove() }
  }

  private inline fun <reified T : Any> com.google.firebase.firestore.DocumentReference.listen(): Flow<T?> = callbackFlow {
    val reg = addSnapshotListener { snap, err ->
      if (err != null) { close(err); return@addSnapshotListener }
      trySend(snap?.toObject(T::class.java))
    }
    awaitClose { reg.remove() }
  }

  // ---------- Usuarios (users + customer_profiles + employee_profiles) ----------
  suspend fun saveUser(user: UserDto) {
    db.collection(FirestorePaths.USERS).document(user.uid).set(user).await()
  }
  suspend fun getUser(uid: String): UserDto? =
    db.collection(FirestorePaths.USERS).document(uid).get().await().toObject(UserDto::class.java)
  fun observeUser(uid: String): Flow<UserDto?> = db.collection(FirestorePaths.USERS).document(uid).listen()

  // ---------- Catálogo ----------
  fun observeCategories(): Flow<List<CategoryDto>> = db.collection(FirestorePaths.CATEGORIES).listen()
  fun observeSeasons(): Flow<List<SeasonDto>> = db.collection(FirestorePaths.SEASONS).listen()
  fun observeProducts(): Flow<List<ProductDto>> = db.collection(FirestorePaths.PRODUCTS).listen()
  suspend fun getProducts(): List<ProductDto> =
    db.collection(FirestorePaths.PRODUCTS).get().await().toObjects(ProductDto::class.java)
  suspend fun getCategories(): List<CategoryDto> =
    db.collection(FirestorePaths.CATEGORIES).get().await().toObjects(CategoryDto::class.java)
  suspend fun getSeasons(): List<SeasonDto> =
    db.collection(FirestorePaths.SEASONS).get().await().toObjects(SeasonDto::class.java)

  /** Staff: crear/editar producto (el id debe venir definido, p. ej. el de Room como String). */
  suspend fun saveProduct(p: ProductDto) { db.collection(FirestorePaths.PRODUCTS).document(p.id).set(p).await() }
  suspend fun updateStock(productId: String, stock: Int) {
    db.collection(FirestorePaths.PRODUCTS).document(productId).update("stock", stock).await()
  }
  /** Descuento atómico de stock al confirmar pedido (evita sobreventa entre dispositivos). */
  suspend fun decrementStock(productId: String, qty: Int) {
    val ref = db.collection(FirestorePaths.PRODUCTS).document(productId)
    db.runTransaction { tx ->
      val stock = (tx.get(ref).getLong("stock") ?: 0L).toInt()
      check(stock >= qty) { "Sin stock suficiente" }
      tx.update(ref, "stock", stock - qty)
    }.await()
  }

  // ---------- Lealtad ----------
  fun observeLoyaltySettings(): Flow<LoyaltySettingsDto?> =
    db.collection(FirestorePaths.LOYALTY_SETTINGS).document(FirestorePaths.LOYALTY_SETTINGS_DOC).listen()
  suspend fun saveLoyaltySettings(s: LoyaltySettingsDto) {
    db.collection(FirestorePaths.LOYALTY_SETTINGS).document(FirestorePaths.LOYALTY_SETTINGS_DOC).set(s).await()
  }
  suspend fun addLoyaltyTransaction(t: LoyaltyTransactionDto): String {
    val ref = db.collection(FirestorePaths.LOYALTY_TRANSACTIONS).document()
    ref.set(t).await(); return ref.id
  }
  suspend fun addRedemption(r: RewardRedemptionDto): String {
    val ref = db.collection(FirestorePaths.REWARD_REDEMPTIONS).document()
    ref.set(r).await(); return ref.id
  }
  /** Suma/resta puntos de forma atómica en users/{uid}.customerProfile.loyaltyPoints (nunca baja de 0). */
  suspend fun adjustPoints(uid: String, delta: Int) {
    val ref = db.collection(FirestorePaths.USERS).document(uid)
    db.runTransaction { tx ->
      val current = (tx.get(ref).getLong("customerProfile.loyaltyPoints") ?: 0L).toInt()
      tx.update(ref, "customerProfile.loyaltyPoints", maxOf(0, current + delta))
    }.await()
  }

  // ---------- Cupones ----------
  fun observeCoupons(customerUid: String): Flow<List<CouponDto>> =
    db.collection(FirestorePaths.COUPONS).whereEqualTo("customerUid", customerUid).listen()
  suspend fun saveCoupon(c: CouponDto): String {
    val ref = if (c.id.isBlank()) db.collection(FirestorePaths.COUPONS).document()
    else db.collection(FirestorePaths.COUPONS).document(c.id)
    ref.set(c).await(); return ref.id
  }
  suspend fun findCouponByQr(qr: String): CouponDto? =
    db.collection(FirestorePaths.COUPONS).whereEqualTo("qrCode", qr).limit(1).get().await()
      .toObjects(CouponDto::class.java).firstOrNull()

  /** Canje atómico del QR: falla si ya se usó, expiró o no es del cliente. Evita doble uso. */
  suspend fun redeemCoupon(couponId: String, customerUid: String, now: Long = System.currentTimeMillis()) {
    val ref = db.collection(FirestorePaths.COUPONS).document(couponId)
    db.runTransaction { tx ->
      val c = tx.get(ref).toObject(CouponDto::class.java) ?: error("Cupón inexistente")
      check(c.customerUid == customerUid) { "El cupón no pertenece a este cliente" }
      check(c.redeemedAt == null) { "El cupón ya fue utilizado" }
      check(c.expirationDate > now) { "El cupón expiró" }
      tx.update(ref, "redeemedAt", now)
    }.await()
  }

  // ---------- Pedidos (tiempo real) ----------
  /** Crea el documento y devuelve su id (guárdalo en orders.firebaseId de Room). */
  suspend fun createOrder(order: OrderDto): String {
    val ref = db.collection(FirestorePaths.ORDERS).document()
    ref.set(order).await(); return ref.id
  }
  fun observeOrder(orderId: String): Flow<OrderDto?> = db.collection(FirestorePaths.ORDERS).document(orderId).listen()
  fun observeOrdersByUser(uid: String): Flow<List<OrderDto>> =
    db.collection(FirestorePaths.ORDERS).whereEqualTo("userUid", uid).listen()
  /** Bandeja del staff: pedidos activos del día (requiere índice compuesto; Firestore te da el link en el log la 1ª vez). */
  fun observeActiveOrders(businessDate: String): Flow<List<OrderDto>> =
    db.collection(FirestorePaths.ORDERS)
      .whereEqualTo("businessDate", businessDate)
      .whereIn("status", listOf("PENDING", "BAKING", "READY", "ON_THE_WAY"))
      .orderBy("createdAt").listen()

  suspend fun updateOrderStatus(orderId: String, status: String, employeeUid: String?, now: Long = System.currentTimeMillis()) {
    val updates = mutableMapOf<String, Any>(
      "status" to status,
      "statusHistory" to FieldValue.arrayUnion(OrderStatusDto(status, employeeUid, now))
    )
    if (employeeUid != null) updates["preparedByUid"] = employeeUid
    db.collection(FirestorePaths.ORDERS).document(orderId).update(updates).await()
  }

  // ---------- Empleados ----------
  suspend fun addFreeClaim(c: EmployeeFreeClaimDto): String {
    val ref = db.collection(FirestorePaths.EMPLOYEE_FREE_CLAIMS).document()
    ref.set(c).await(); return ref.id
  }
  /** monthPrefix = "2026-12" */
  suspend fun countFreeClaimsInMonth(employeeUid: String, monthPrefix: String): Int =
    db.collection(FirestorePaths.EMPLOYEE_FREE_CLAIMS)
      .whereEqualTo("employeeUid", employeeUid)
      .whereGreaterThanOrEqualTo("claimDate", "$monthPrefix-01")
      .whereLessThanOrEqualTo("claimDate", "$monthPrefix-31")
      .get().await().size()
  suspend fun hasClaimedOn(employeeUid: String, date: String): Boolean =
    !db.collection(FirestorePaths.EMPLOYEE_FREE_CLAIMS)
      .whereEqualTo("employeeUid", employeeUid).whereEqualTo("claimDate", date).limit(1).get().await().isEmpty

  // ---------- Promociones (Bloque 4) ----------
  /** Las más recientes primero. Sin internet responde desde la caché local de Firestore. */
  fun observePromotions(limit: Long = 30): Flow<List<PromotionDto>> =
    db.collection(FirestorePaths.PROMOTIONS)
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(limit)
      .listen()

  // ---------- Sincronización offline-first ----------
  /** Id nuevo generado en el cliente (sirve sin internet). */
  fun newId(collection: String): String = db.collection(collection).document().id

  /** set() idempotente: Firestore encola la escritura offline y la envía al reconectar. */
  suspend fun <T : Any> setDocument(collection: String, id: String, data: T) {
    db.collection(collection).document(id).set(data).await()
  }

  /** Todos los pedidos activos (bandeja del staff), sin filtro de fecha. */
  fun observeAllActiveOrders(): Flow<List<OrderDto>> =
    db.collection(FirestorePaths.ORDERS).whereIn("status", listOf("PENDING", "BAKING", "READY", "ON_THE_WAY")).listen()

  fun observeLoyaltyTransactions(uid: String): Flow<List<LoyaltyTransactionDto>> =
    db.collection(FirestorePaths.LOYALTY_TRANSACTIONS).whereEqualTo("customerUid", uid).listen()

  /** Idempotente: si el movimiento ya existe no hace nada; si no, lo crea y ajusta los puntos en la misma transacción. */
  suspend fun pushLoyaltyTransaction(id: String, dto: LoyaltyTransactionDto) {
    val ref = db.collection(FirestorePaths.LOYALTY_TRANSACTIONS).document(id)
    val userRef = db.collection(FirestorePaths.USERS).document(dto.customerUid)
    db.runTransaction<Unit> { tx ->
      if (!tx.get(ref).exists()) {
        val current = (tx.get(userRef).getLong("customerProfile.loyaltyPoints") ?: 0L).toInt()
        tx.set(ref, dto)
        tx.update(userRef, "customerProfile.loyaltyPoints", maxOf(0, current + dto.points))
      }
      Unit
    }.await()
  }

  /**
   * Crea o actualiza un pedido. Devuelve el número de pedido definitivo.
   *  - Si NO existe: asigna número con el contador del día y descuenta stock (atómico).
   *  - Si existe: agrega los estados nuevos al historial (y repone stock si se cancela).
   */
  suspend fun upsertOrder(id: String, dto: OrderDto): Int {
    val ref = db.collection(FirestorePaths.ORDERS).document(id)
    val products = db.collection(FirestorePaths.PRODUCTS)
    return db.runTransaction<Int> { tx ->
      fun stocksOf(): List<Triple<com.google.firebase.firestore.DocumentReference, Int, Long>> =
        dto.items.mapNotNull { item ->
          val pRef = products.document(item.productId)
          val snap = tx.get(pRef)
          if (snap.exists()) Triple(pRef, item.quantity, snap.getLong("stock") ?: 0L) else null
        }

      val snap = tx.get(ref)
      if (!snap.exists()) {
        val counterRef = db.collection(FirestorePaths.COUNTERS).document(dto.businessDate)
        val next = (tx.get(counterRef).getLong("next") ?: 1L).toInt()
        val stocks = stocksOf()
        tx.set(counterRef, mapOf("next" to next + 1))
        stocks.forEach { (pRef, qty, stock) -> tx.update(pRef, "stock", maxOf(0L, stock - qty)) }
        tx.set(ref, dto.copy(orderNumber = next))
        next
      } else {
        val remote = snap.toObject(OrderDto::class.java) ?: OrderDto()
        val missing = dto.statusHistory.filter { h -> remote.statusHistory.none { it.status == h.status } }
        val restock = dto.status == "CANCELLED" && remote.status != "CANCELLED"
        val stocks = if (restock) stocksOf() else emptyList()
        if (missing.isNotEmpty()) {
          val updates = mutableMapOf<String, Any>(
            "status" to dto.status,
            "statusHistory" to (remote.statusHistory + missing)
          )
          (dto.preparedByUid ?: remote.preparedByUid)?.let { updates["preparedByUid"] = it }
          dto.estimatedReadyAt?.let { updates["estimatedReadyAt"] = it }
          tx.update(ref, updates)
        }
        stocks.forEach { (pRef, qty, stock) -> tx.update(pRef, "stock", stock + qty) }
        remote.orderNumber
      }
    }.await()
  }
}

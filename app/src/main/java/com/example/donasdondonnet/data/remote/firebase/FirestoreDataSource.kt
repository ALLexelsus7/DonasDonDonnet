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
    db.collection(FirestorePaths.ORDERS).whereEqualTo("userUid", uid).orderBy("createdAt", Query.Direction.DESCENDING).listen()
  /** Bandeja del staff: pedidos activos del día (requiere índice compuesto; Firestore te da el link en el log la 1ª vez). */
  fun observeActiveOrders(businessDate: String): Flow<List<OrderDto>> =
    db.collection(FirestorePaths.ORDERS)
      .whereEqualTo("businessDate", businessDate)
      .whereIn("status", listOf("PENDING", "PREPARING", "READY"))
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
}

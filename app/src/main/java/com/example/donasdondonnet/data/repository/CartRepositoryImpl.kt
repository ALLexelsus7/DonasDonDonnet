package com.example.donasdondonnet.data.repository

import com.example.donasdondonnet.data.local.dao.CartDao
import com.example.donasdondonnet.data.local.dao.CatalogDao
import com.example.donasdondonnet.data.local.dao.CouponDao
import com.example.donasdondonnet.data.local.dao.UserDao
import com.example.donasdondonnet.data.mapper.toDomain
import com.example.donasdondonnet.data.mapper.toEntity
import com.example.donasdondonnet.data.remote.firebase.FirestoreDataSource
import com.example.donasdondonnet.domain.model.CartItem
import com.example.donasdondonnet.domain.model.Coupon
import com.example.donasdondonnet.domain.repository.CartRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine

class CartRepositoryImpl(
  private val cartDao: CartDao,
  private val catalogDao: CatalogDao,
  private val couponDao: CouponDao,
  private val userDao: UserDao,
  private val firestore: FirestoreDataSource,
  private val ids: IdResolver
) : CartRepository {

  /** El cupón aplicado solo vive en memoria; el carrito sí persiste en Room. */
  private val appliedCoupon = MutableStateFlow<Coupon?>(null)

  override fun observeCartItems(): Flow<List<CartItem>> =
    combine(cartDao.observeItems(), catalogDao.observeAllProducts()) { items, products ->
      val byId = products.associateBy { it.id }
      items.mapNotNull { i -> byId[i.productId]?.let { CartItem(it.toDomain(), i.quantity) } }
    }

  override fun observeAppliedCoupon(): Flow<Coupon?> = appliedCoupon.asStateFlow()

  override suspend fun addProduct(productId: String, quantity: Int): Result<Unit> = runCatching {
    require(quantity > 0) { "Cantidad inválida" }
    val pid = productId.toIntOrNull() ?: error("Producto inválido")
    val product = catalogDao.getProduct(pid) ?: error("Producto no encontrado")
    check(product.isActive) { "Este producto no está disponible" }
    val current = cartDao.get(pid)?.quantity ?: 0
    check(current + quantity <= product.stock) { "Solo quedan ${product.stock} piezas de ${product.title}" }
    cartDao.add(pid, quantity)
  }

  override suspend fun updateQuantity(productId: String, quantity: Int): Result<Unit> = runCatching {
    val pid = productId.toIntOrNull() ?: error("Producto inválido")
    if (quantity > 0) {
      val product = catalogDao.getProduct(pid) ?: error("Producto no encontrado")
      check(quantity <= product.stock) { "Solo quedan ${product.stock} piezas de ${product.title}" }
    }
    cartDao.setQuantity(pid, quantity)
  }

  override suspend fun removeProduct(productId: String): Result<Unit> = runCatching {
    cartDao.remove(productId.toIntOrNull() ?: error("Producto inválido"))
  }

  override suspend fun applyCouponByQr(customerId: String, qrCode: String): Result<Coupon> = runCatching {
    val qr = qrCode.trim()
    val customerLocal = ids.userToLocal(customerId) ?: error("Usuario no encontrado")
    var coupon = couponDao.findByQr(qr)
    if (coupon == null) {
      // cupón emitido en otro dispositivo (ej. por el staff): se busca en Firestore
      val dto = remoteOrNull { firestore.findCouponByQr(qr) }
      val owner = dto?.let { ids.userToLocal(it.customerUid) }
      if (dto != null && owner != null && userDao.getCustomerProfile(owner) != null) {
        couponDao.upsert(dto.toEntity(owner))
        coupon = couponDao.findByQr(qr)
      }
    }
    val c = coupon ?: error("Cupón no encontrado")
    check(c.customerId == customerLocal) { "Este cupón pertenece a otro cliente" }
    check(c.redeemedAt == null) { "Este cupón ya fue utilizado" }
    check(c.expirationDate > System.currentTimeMillis()) { "Este cupón expiró" }
    c.toDomain(customerId).also { appliedCoupon.value = it }
  }

  override suspend fun clearCoupon() { appliedCoupon.value = null }
  override suspend fun clearCart() = cartDao.clear()
}

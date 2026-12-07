package com.example.donasdondonnet.data.repository

import androidx.room.withTransaction
import com.example.donasdondonnet.data.local.dao.*
import com.example.donasdondonnet.data.local.database.AppDatabase
import com.example.donasdondonnet.data.local.entity.CouponEntity
import com.example.donasdondonnet.data.local.entity.LoyaltyTransactionEntity
import com.example.donasdondonnet.data.mapper.toDomain
import com.example.donasdondonnet.data.remote.firebase.FirestoreDataSource
import com.example.donasdondonnet.data.remote.firebase.FirestorePaths
import com.example.donasdondonnet.data.repository.sync.SyncManager
import com.example.donasdondonnet.domain.model.Coupon
import com.example.donasdondonnet.domain.model.CustomerProfile
import com.example.donasdondonnet.domain.model.LoyaltySettings
import com.example.donasdondonnet.domain.model.LoyaltyTransactionType
import com.example.donasdondonnet.domain.model.LoyaltyTransaction
import com.example.donasdondonnet.domain.model.RewardRedemption
import com.example.donasdondonnet.domain.repository.LoyaltyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class LoyaltyRepositoryImpl(
  private val db: AppDatabase,
  private val loyaltyDao: LoyaltyDao,
  private val catalogDao: CatalogDao,
  private val couponDao: CouponDao,
  private val userDao: UserDao,
  private val firestore: FirestoreDataSource,
  private val ids: IdResolver,
  private val sync: SyncManager
) : LoyaltyRepository {

  override fun observeCustomerProfile(userId: String): Flow<CustomerProfile?> = flow<CustomerProfile?> {
    val local = ids.userToLocal(userId)
    if (local == null) emit(null)
    else emitAll(userDao.observeCustomerProfile(local).map { it?.toDomain(userId) })
  }

  override fun observeLoyaltySettings(): Flow<LoyaltySettings?> = loyaltyDao.observeSettings().map { it?.toDomain() }

  override fun observeCustomerCoupons(customerId: String): Flow<List<Coupon>> = flow {
    val local = ids.userToLocal(customerId)
    if (local == null) emit(emptyList())
    else emitAll(couponDao.observeByCustomer(local).map { l -> l.map { it.toDomain(customerId) } })
  }

  override fun observeTransactions(customerId: String): Flow<List<LoyaltyTransaction>> = flow {
    val local = ids.userToLocal(customerId)
    if (local == null) emit(emptyList())
    else emitAll(loyaltyDao.observeTransactions(local).map { l ->
      l.map { it.toDomain(customerId, it.orderId?.let { oid -> ids.orderToDomain(oid) }) }
    })
  }

  override suspend fun redeemReward(
    customerId: String, productId: String, pointsSpent: Int, attendedBy: String?
  ): Result<RewardRedemption> = runCatching {
    val customerLocal = ids.userToLocal(customerId) ?: error("Usuario no encontrado")
    val pid = productId.toIntOrNull() ?: error("Producto inválido")
    val attendedLocal = attendedBy?.let { ids.userToLocal(it) }?.takeIf { userDao.getEmployeeProfile(it) != null }

    val redemptionId = db.withTransaction {
      val product = catalogDao.getProduct(pid) ?: error("Producto no encontrado")
      check(product.isActive && product.isRewardEligible) { "Este producto no se puede canjear con puntos" }
      check(catalogDao.decrementStock(pid, 1) > 0) { "Sin existencias de ${product.title}" }
      loyaltyDao.redeem(customerLocal, pid, pointsSpent, attendedLocal) ?: error("Puntos insuficientes")
    }
    sync.pushPendingAsync()
    loyaltyDao.getRedemption(redemptionId)!!.toDomain(customerId, attendedBy)
  }

  override suspend fun grantShakeSurpriseCoupon(customerId: String): Result<Coupon> = runCatching {
    val customerLocal = ids.userToLocal(customerId) ?: error("Usuario no encontrado")
    val now = System.currentTimeMillis()
    val localId = db.withTransaction {
      val balance = loyaltyDao.pointsOf(customerLocal) ?: error("El usuario no es cliente")
      check(balance >= SHAKE_POINTS_COST) { "Necesitas $SHAKE_POINTS_COST puntos para Shake to Surprise" }
      val id = couponDao.upsert(
        CouponEntity(
          customerId = customerLocal,
          qrCode = "SHAKE-" + UUID.randomUUID().toString().take(8).uppercase(),
          discountPercentage = listOf(20.0, 25.0, 30.0, 50.0).random(),
          issuedAt = now, expirationDate = now + 30L * 24 * 60 * 60 * 1000,
          firebaseId = firestore.newId(FirestorePaths.COUPONS), isSynced = false
        )
      ).toInt()
      loyaltyDao.insertTransaction(
        LoyaltyTransactionEntity(customerId = customerLocal, points = -SHAKE_POINTS_COST, type = LoyaltyTransactionType.SHAKE_BONUS)
      )
      loyaltyDao.addPoints(customerLocal, -SHAKE_POINTS_COST)
      id
    }
    sync.pushPendingAsync()
    couponDao.getById(localId)!!.toDomain(customerId)
  }

  private companion object {
    const val SHAKE_POINTS_COST = 5_000
  }
}

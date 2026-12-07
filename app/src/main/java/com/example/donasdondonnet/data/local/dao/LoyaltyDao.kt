package com.example.donasdondonnet.data.local.dao

import androidx.room.*
import com.example.donasdondonnet.data.local.entity.*
import com.example.donasdondonnet.domain.model.LoyaltyTransactionType
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Resultado de reclamar una dona gratis como empleado. */
sealed interface ClaimResult {
  data class Success(val claimId: Int, val remainingThisMonth: Int) : ClaimResult
  data object NotAnEmployee : ClaimResult
  data object AlreadyClaimedToday : ClaimResult
  data class MonthlyLimitReached(val limit: Int) : ClaimResult
  data object ProductUnavailable : ClaimResult
}

private fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

@Dao
abstract class LoyaltyDao {
  // ---- Ajustes globales ----
  @Query("SELECT * FROM loyalty_settings WHERE id = 1") abstract fun observeSettings(): Flow<LoyaltySettingsEntity?>
  @Query("SELECT * FROM loyalty_settings WHERE id = 1") abstract suspend fun getSettings(): LoyaltySettingsEntity?
  @Upsert abstract suspend fun upsertSettings(s: LoyaltySettingsEntity)

  // ---- Transacciones / canjes ----
  @Insert abstract suspend fun insertTransaction(t: LoyaltyTransactionEntity): Long
  @Insert abstract suspend fun insertRedemption(r: RewardRedemptionEntity): Long

  @Query("UPDATE customer_profiles SET loyaltyPoints = MAX(0, loyaltyPoints + :delta) WHERE userId = :customerId")
  abstract suspend fun addPoints(customerId: Int, delta: Int)

  @Query("SELECT loyaltyPoints FROM customer_profiles WHERE userId = :customerId")
  abstract suspend fun pointsOf(customerId: Int): Int?

  @Query("SELECT * FROM loyalty_transactions WHERE customerId = :customerId ORDER BY createdAt DESC")
  abstract fun observeTransactions(customerId: Int): Flow<List<LoyaltyTransactionEntity>>

  @Query("SELECT * FROM reward_redemptions WHERE customerId = :customerId ORDER BY redeemedAt DESC")
  abstract fun observeRedemptions(customerId: Int): Flow<List<RewardRedemptionEntity>>

  /** Puntos ganados por una compra (EARNED) + actualiza saldo. */
  @Transaction
  open suspend fun earnPoints(customerId: Int, orderId: Int, points: Int) {
    if (points == 0) return
    insertTransaction(LoyaltyTransactionEntity(customerId = customerId, orderId = orderId,
      points = points, type = LoyaltyTransactionType.EARNED))
    addPoints(customerId, points)
  }

  /** Canje: valida saldo, crea canje + movimiento negativo + descuenta puntos. Devuelve id del canje o null si no alcanza. */
  @Transaction
  open suspend fun redeem(customerId: Int, productId: Int, pointsCost: Int, attendedBy: Int? = null): Int? {
    val balance = pointsOf(customerId) ?: return null
    if (balance < pointsCost || pointsCost <= 0) return null
    val redemptionId = insertRedemption(RewardRedemptionEntity(customerId = customerId,
      productId = productId, pointsSpent = pointsCost, attendedBy = attendedBy)).toInt()
    insertTransaction(LoyaltyTransactionEntity(customerId = customerId, redemptionId = redemptionId,
      points = -pointsCost, type = LoyaltyTransactionType.REDEEMED))
    addPoints(customerId, -pointsCost)
    return redemptionId
  }

  // ---- Producto gratis para empleados ----
  @Query("SELECT monthlyFreeLimit FROM employee_profiles WHERE userId = :employeeId")
  abstract suspend fun monthlyLimitOf(employeeId: Int): Int?

  @Query("SELECT COUNT(*) FROM employee_free_claims WHERE employeeId = :employeeId AND claimDate = :date")
  abstract suspend fun countClaimsOnDay(employeeId: Int, date: String): Int

  /** monthPrefix = "2026-12" */
  @Query("SELECT COUNT(*) FROM employee_free_claims WHERE employeeId = :employeeId AND claimDate LIKE :monthPrefix || '%'")
  abstract suspend fun countClaimsInMonth(employeeId: Int, monthPrefix: String): Int

  @Insert abstract suspend fun insertFreeClaim(c: EmployeeFreeClaimEntity): Long

  @Query("UPDATE products SET stock = stock - 1 WHERE id = :productId AND isActive = 1 AND stock >= 1")
  abstract suspend fun takeOneFromStock(productId: Int): Int

  /**
   * Reclama un producto gratis. En una sola transacción valida:
   *  1) que sea empleado, 2) un reclamo por día, 3) límite mensual (monthlyFreeLimit),
   *  4) que el producto esté activo y con stock (y lo descuenta).
   */
  @Transaction
  open suspend fun claimFreeProduct(employeeId: Int, productId: Int, claimDate: String = todayIso()): ClaimResult {
    val limit = monthlyLimitOf(employeeId) ?: return ClaimResult.NotAnEmployee
    if (countClaimsOnDay(employeeId, claimDate) > 0) return ClaimResult.AlreadyClaimedToday
    val usedThisMonth = countClaimsInMonth(employeeId, claimDate.take(7))
    if (usedThisMonth >= limit) return ClaimResult.MonthlyLimitReached(limit)
    if (takeOneFromStock(productId) == 0) return ClaimResult.ProductUnavailable
    val id = insertFreeClaim(EmployeeFreeClaimEntity(employeeId = employeeId, productId = productId, claimDate = claimDate)).toInt()
    return ClaimResult.Success(id, remainingThisMonth = limit - usedThisMonth - 1)
  }

  // ---- soporte para repositorios / sincronización ----
  @Query("SELECT * FROM loyalty_transactions WHERE isSynced = 0") abstract suspend fun getUnsyncedTransactions(): List<LoyaltyTransactionEntity>
  @Query("SELECT * FROM reward_redemptions WHERE isSynced = 0") abstract suspend fun getUnsyncedRedemptions(): List<RewardRedemptionEntity>
  @Query("SELECT COUNT(*) FROM loyalty_transactions WHERE orderId = :orderId AND type = 'EARNED'")
  abstract suspend fun countEarnForOrder(orderId: Int): Int
  @Query("SELECT * FROM reward_redemptions WHERE id = :id") abstract suspend fun getRedemption(id: Int): RewardRedemptionEntity?
  @Query("SELECT * FROM employee_free_claims WHERE id = :id") abstract suspend fun getClaim(id: Int): EmployeeFreeClaimEntity?
  @Query("SELECT COUNT(*) FROM loyalty_transactions WHERE customerId = :customerId AND isSynced = 0")
  abstract suspend fun countUnsyncedTransactions(customerId: Int): Int
  @Query("SELECT COUNT(*) FROM loyalty_transactions WHERE customerId = :customerId AND createdAt = :createdAt AND points = :points")
  abstract suspend fun countSimilarTransaction(customerId: Int, createdAt: Long, points: Int): Int
  @Query("UPDATE loyalty_transactions SET firebaseId = :fid, isSynced = 1 WHERE id = :id")
  abstract suspend fun markTransactionSynced(id: Int, fid: String)
  @Query("UPDATE reward_redemptions SET firebaseId = :fid, isSynced = 1 WHERE id = :id")
  abstract suspend fun markRedemptionSynced(id: Int, fid: String)
}

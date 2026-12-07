package com.example.donasdondonnet.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.donasdondonnet.data.local.entity.LoyaltySettingsEntity
import com.example.donasdondonnet.data.local.entity.LoyaltyTransactionEntity
import com.example.donasdondonnet.data.local.entity.LoyaltyTransactionType
import com.example.donasdondonnet.data.local.entity.RewardRedemptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class LoyaltyDao {
  // ---- Ajustes globales ----
  @Query("SELECT * FROM loyalty_settings WHERE id = 1") abstract fun observeSettings(): Flow<LoyaltySettingsEntity?>
  @Query("SELECT * FROM loyalty_settings WHERE id = 1") abstract suspend fun getSettings(): LoyaltySettingsEntity?
  @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun upsertSettings(s: LoyaltySettingsEntity)

  // ---- Transacciones / canjes ----
  @Insert abstract suspend fun insertTransaction(t: LoyaltyTransactionEntity): Long
  @Insert abstract suspend fun insertRedemption(r: RewardRedemptionEntity): Long

  @Query("UPDATE customer_profiles SET loyaltyPoints = MAX(0, loyaltyPoints + :delta) WHERE userId = :customerId")
  abstract suspend fun addPoints(customerId: Int, delta: Int)

  @Query("SELECT * FROM loyalty_transactions WHERE customerId = :customerId ORDER BY createdAt DESC")
  abstract fun observeTransactions(customerId: Int): Flow<List<LoyaltyTransactionEntity>>

  @Query("SELECT * FROM reward_redemptions WHERE customerId = :customerId ORDER BY redeemedAt DESC")
  abstract fun observeRedemptions(customerId: Int): Flow<List<RewardRedemptionEntity>>

  /** Puntos ganados por una compra (EARN) + actualiza saldo. */
  @Transaction
  open suspend fun earnPoints(customerId: Int, orderId: Int, points: Int) {
    if (points == 0) return
    insertTransaction(LoyaltyTransactionEntity(customerId = customerId, orderId = orderId,
      points = points, type = LoyaltyTransactionType.EARN))
    addPoints(customerId, points)
  }

  @Query("SELECT loyaltyPoints FROM customer_profiles WHERE userId = :customerId")
  abstract suspend fun pointsOf(customerId: Int): Int?

  /** Canje: valida saldo, crea canje + movimiento negativo + descuenta puntos. Devuelve id del canje o null si no alcanza. */
  @Transaction
  open suspend fun redeem(customerId: Int, productId: Int, pointsCost: Int, attendedBy: Int? = null): Int? {
    val balance = pointsOf(customerId) ?: return null
    if (balance < pointsCost || pointsCost <= 0) return null
    val redemptionId = insertRedemption(RewardRedemptionEntity(customerId = customerId,
      productId = productId, pointsSpent = pointsCost, attendedBy = attendedBy)).toInt()
    insertTransaction(LoyaltyTransactionEntity(customerId = customerId, redemptionId = redemptionId,
      points = -pointsCost, type = LoyaltyTransactionType.REDEEM))
    addPoints(customerId, -pointsCost)
    return redemptionId
  }

  @Query("SELECT * FROM loyalty_transactions WHERE isSynced = 0") abstract suspend fun getUnsyncedTransactions(): List<LoyaltyTransactionEntity>
  @Query("SELECT * FROM reward_redemptions WHERE isSynced = 0") abstract suspend fun getUnsyncedRedemptions(): List<RewardRedemptionEntity>
}

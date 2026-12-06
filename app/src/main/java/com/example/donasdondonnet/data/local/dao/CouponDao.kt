package com.example.donasdondonnet.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.donasdondonnet.data.local.entity.CouponEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CouponDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(c: CouponEntity): Long
  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(list: List<CouponEntity>)

  @Query("SELECT * FROM coupons WHERE customerId = :customerId ORDER BY issuedAt DESC")
  fun observeByCustomer(customerId: Int): Flow<List<CouponEntity>>

  /** Cupones vigentes y sin usar. */
  @Query("SELECT * FROM coupons WHERE customerId = :customerId AND redeemedAt IS NULL AND expirationDate > :now ORDER BY expirationDate")
  fun observeAvailable(customerId: Int, now: Long = System.currentTimeMillis()): Flow<List<CouponEntity>>

  @Query("SELECT * FROM coupons WHERE qrCode = :qr LIMIT 1") suspend fun findByQr(qr: String): CouponEntity?
  @Query("SELECT * FROM coupons WHERE id = :id") suspend fun getById(id: Int): CouponEntity?

  @Query("UPDATE coupons SET redeemedAt = :at, isSynced = 0 WHERE id = :id AND redeemedAt IS NULL")
  suspend fun markRedeemed(id: Int, at: Long = System.currentTimeMillis()): Int

  @Query("SELECT * FROM coupons WHERE isSynced = 0") suspend fun getUnsynced(): List<CouponEntity>
  @Query("UPDATE coupons SET firebaseId = :fid, isSynced = 1 WHERE id = :id") suspend fun markSynced(id: Int, fid: String)
}

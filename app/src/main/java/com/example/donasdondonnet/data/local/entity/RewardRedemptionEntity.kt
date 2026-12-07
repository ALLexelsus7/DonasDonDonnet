package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "reward_redemptions",
  foreignKeys = [
    ForeignKey(CustomerProfileEntity::class, ["userId"], ["customerId"]),
    ForeignKey(ProductEntity::class, ["id"], ["productId"]),
    ForeignKey(EmployeeProfileEntity::class, ["userId"], ["attendedBy"], onDelete = ForeignKey.SET_NULL)
  ],
  indices = [Index("customerId"), Index("productId"), Index("attendedBy")]
)
data class RewardRedemptionEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val customerId: Int,
  val productId: Int,
  val pointsSpent: Int,
  val redeemedAt: Long = System.currentTimeMillis(),
  val attendedBy: Int? = null,
  val firebaseId: String? = null,
  val isSynced: Boolean = false
)

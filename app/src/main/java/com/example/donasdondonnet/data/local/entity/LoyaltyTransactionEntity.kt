package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.donasdondonnet.domain.model.LoyaltyTransactionType

@Entity(
  tableName = "loyalty_transactions",
  foreignKeys = [
    ForeignKey(CustomerProfileEntity::class, ["userId"], ["customerId"]),
    ForeignKey(OrderEntity::class, ["id"], ["orderId"], onDelete = ForeignKey.SET_NULL),
    ForeignKey(RewardRedemptionEntity::class, ["id"], ["redemptionId"], onDelete = ForeignKey.SET_NULL)
  ],
  indices = [Index("customerId"), Index("orderId"), Index("redemptionId")]
)
data class LoyaltyTransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val customerId: Int,
  val orderId: Int? = null,
  val redemptionId: Int? = null,
  val points: Int,
  val type: LoyaltyTransactionType,
  val createdAt: Long = System.currentTimeMillis(),
  val firebaseId: String? = null,
  val isSynced: Boolean = false
)

package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "coupons",
  foreignKeys = [ForeignKey(CustomerProfileEntity::class, ["userId"], ["customerId"], onDelete = ForeignKey.CASCADE)],
  indices = [
    Index("customerId"),
    Index(value = ["qrCode"], unique = true),
    Index(value = ["id", "customerId"], unique = true)
  ]
)
data class CouponEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val customerId: Int,
  val qrCode: String,
  val discountPercentage: Double,
  val issuedAt: Long = System.currentTimeMillis(),
  val expirationDate: Long,
  val redeemedAt: Long? = null,
  val firebaseId: String? = null,
  val isSynced: Boolean = false
)

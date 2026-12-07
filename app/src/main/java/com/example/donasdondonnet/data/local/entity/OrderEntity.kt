package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "orders",
  foreignKeys = [
    ForeignKey(UserEntity::class, ["id"], ["userId"]),
    ForeignKey(CouponEntity::class, ["id", "customerId"], ["couponId", "userId"]),
    ForeignKey(EmployeeProfileEntity::class, ["userId"], ["preparedBy"], onDelete = ForeignKey.SET_NULL)
  ],
  indices = [
    Index("userId"),
    Index(value = ["couponId"], unique = true),
    Index("preparedBy"),
    Index(value = ["businessDate", "orderNumber"], unique = true)
  ]
)
data class OrderEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val userId: Int? = null,
  val couponId: Int? = null,
  val fulfillmentType: FulfillmentType = FulfillmentType.PICKUP,
  val businessDate: String,
  val orderNumber: Int,
  val createdAt: Long = System.currentTimeMillis(),
  val status: OrderStatus = OrderStatus.PENDING,
  val estimatedReadyAt: Long? = null,
  val preparedBy: Int? = null,
  val subtotal: Double,
  val discountAmount: Double = 0.0,
  val totalAmount: Double,
  val deliveryAddress: String? = null,
  val deliveryLat: Double? = null,
  val deliveryLng: Double? = null,
  val firebaseId: String? = null,
  val isSynced: Boolean = false
)

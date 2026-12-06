package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "order_items",
  foreignKeys = [
    ForeignKey(OrderEntity::class, ["id"], ["orderId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(ProductEntity::class, ["id"], ["productId"])
  ],
  indices = [Index(value = ["orderId", "productId"], unique = true), Index("productId")]
)
data class OrderItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val orderId: Int = 0,
  val productId: Int,
  val quantity: Int,
  val unitPrice: Double
)

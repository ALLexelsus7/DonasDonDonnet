package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
  tableName = "cart_items",
  foreignKeys = [ForeignKey(ProductEntity::class, ["id"], ["productId"], onDelete = ForeignKey.CASCADE)]
)
data class CartItemEntity(
  @PrimaryKey val productId: Int,
  val quantity: Int
)


package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
  tableName = "product_seasons",
  primaryKeys = ["productId", "seasonId"],
  foreignKeys = [
    ForeignKey(ProductEntity::class, ["id"], ["productId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(SeasonEntity::class, ["id"], ["seasonId"], onDelete = ForeignKey.CASCADE)
  ],
  indices = [Index("seasonId")]
)
data class ProductSeasonCrossRef(val productId: Int, val seasonId: Int)

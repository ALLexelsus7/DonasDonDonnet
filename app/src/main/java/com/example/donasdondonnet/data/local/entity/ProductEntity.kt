package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "products",
  foreignKeys = [ForeignKey(CategoryEntity::class, ["id"], ["categoryId"])],
  indices = [Index("categoryId"), Index(value = ["title"], unique = true)]
)
data class ProductEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val categoryId: Int,
  val title: String,
  val description: String? = null,
  val price: Double,
  val stock: Int = 0,
  val imageUrl: String? = null,
  val isActive: Boolean = true,
  val isRewardEligible: Boolean = true
)

package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
  tableName = "customer_profiles",
  foreignKeys = [ForeignKey(UserEntity::class, ["id"], ["userId"], onDelete = ForeignKey.CASCADE)]
)
data class CustomerProfileEntity(
  @PrimaryKey val userId: Int,
  val loyaltyPoints: Int = 0
)


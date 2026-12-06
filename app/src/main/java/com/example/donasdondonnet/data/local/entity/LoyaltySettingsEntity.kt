package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Tabla global: una sola fila (id = 1). */
@Entity(tableName = "loyalty_settings")
data class LoyaltySettingsEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 1,
  val pointsPerCurrencyUnit: Double,
  val pointsToRedeem: Int
)

package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** startDate / endDate en formato ISO "yyyy-MM-dd". Validar endDate >= startDate en el repositorio. */
@Entity(tableName = "seasons", indices = [Index(value = ["name"], unique = true)])
data class SeasonEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val name: String,
  val startDate: String,
  val endDate: String
)

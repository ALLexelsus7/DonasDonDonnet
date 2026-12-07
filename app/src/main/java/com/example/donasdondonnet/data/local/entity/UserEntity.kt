package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.donasdondonnet.domain.model.UserRole

@Entity(
  tableName = "users",
  indices = [
    Index(value = ["email"], unique = true),
    Index(value = ["phone"], unique = true),
    Index(value = ["firebaseUid"], unique = true)
  ]
)
data class UserEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val firebaseUid: String? = null,
  val name: String,
  val email: String,
  val passwordHash: String = "",
  val phone: String? = null,
  val role: UserRole = UserRole.CUSTOMER,
  val isActive: Boolean = true,
  val createdAt: Long = System.currentTimeMillis()
)

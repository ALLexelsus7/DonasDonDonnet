package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "employee_free_claims",
  foreignKeys = [
    ForeignKey(EmployeeProfileEntity::class, ["userId"], ["employeeId"]),
    ForeignKey(ProductEntity::class, ["id"], ["productId"])
  ],
  indices = [Index(value = ["employeeId", "claimDate"], unique = true), Index("productId")]
)
data class EmployeeFreeClaimEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val employeeId: Int,
  val productId: Int,
  val claimDate: String, // "yyyy-MM-dd"
  val claimedAt: Long = System.currentTimeMillis(),
  val firebaseId: String? = null,
  val isSynced: Boolean = false
)

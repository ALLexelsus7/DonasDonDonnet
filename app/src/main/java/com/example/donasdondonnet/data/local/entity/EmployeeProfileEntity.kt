package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "employee_profiles",
  foreignKeys = [ForeignKey(UserEntity::class, ["id"], ["userId"], onDelete = ForeignKey.CASCADE)],
  indices = [Index(value = ["employeeCode"], unique = true)]
)
data class EmployeeProfileEntity(
  @PrimaryKey val userId: Int,
  val employeeCode: String,
  val hireDate: String,
  val monthlyFreeLimit: Int = 15
)

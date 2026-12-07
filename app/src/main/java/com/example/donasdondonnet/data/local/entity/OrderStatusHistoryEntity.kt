package com.example.donasdondonnet.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.donasdondonnet.domain.model.OrderStatus

@Entity(
  tableName = "order_status_history",
  foreignKeys = [
    ForeignKey(OrderEntity::class, ["id"], ["orderId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(EmployeeProfileEntity::class, ["userId"], ["changedBy"], onDelete = ForeignKey.SET_NULL)
  ],
  indices = [Index(value = ["orderId", "status"], unique = true), Index("changedBy")]
)
data class OrderStatusHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val orderId: Int,
  val status: OrderStatus,
  val changedBy: Int? = null,
  val changedAt: Long = System.currentTimeMillis()
)

package com.example.donasdondonnet.data.local.dao
import com.example.donasdondonnet.domain.model.OrderStatus

import androidx.room.*
import com.example.donasdondonnet.data.local.entity.*
import kotlinx.coroutines.flow.Flow

data class OrderWithDetails(
  @Embedded val order: OrderEntity,
  @Relation(parentColumn = "id", entityColumn = "orderId") val items: List<OrderItemEntity>,
  @Relation(parentColumn = "id", entityColumn = "orderId") val history: List<OrderStatusHistoryEntity>
)

@Dao
abstract class OrderDao {
  @Insert abstract suspend fun insertOrder(order: OrderEntity): Long
  @Insert abstract suspend fun insertItems(items: List<OrderItemEntity>)
  @Insert(onConflict = OnConflictStrategy.IGNORE) abstract suspend fun insertHistory(h: OrderStatusHistoryEntity): Long
  @Update abstract suspend fun updateOrder(order: OrderEntity)

  @Query("SELECT COALESCE(MAX(orderNumber), 0) + 1 FROM orders WHERE businessDate = :businessDate")
  abstract suspend fun nextOrderNumber(businessDate: String): Int

  /** Crea pedido + líneas + primer estado (PENDING) atómicamente. Devuelve id local. */
  @Transaction
  open suspend fun createOrder(order: OrderEntity, items: List<OrderItemEntity>): Int {
    val id = insertOrder(order.copy(isSynced = false)).toInt()
    insertItems(items.map { it.copy(orderId = id) })
    insertHistory(OrderStatusHistoryEntity(orderId = id, status = order.status, changedBy = null))
    return id
  }

  @Query("UPDATE orders SET status = :status, preparedBy = COALESCE(:employeeId, preparedBy), isSynced = 0 WHERE id = :orderId")
  abstract suspend fun updateStatusRaw(orderId: Int, status: OrderStatus, employeeId: Int?)

  /** Cambia estado y registra en historial (el staff pasa su employeeId). */
  @Transaction
  open suspend fun changeStatus(orderId: Int, status: OrderStatus, employeeId: Int?) {
    updateStatusRaw(orderId, status, employeeId)
    insertHistory(OrderStatusHistoryEntity(orderId = orderId, status = status, changedBy = employeeId))
  }

  @Transaction @Query("SELECT * FROM orders WHERE id = :id")
  abstract fun observeOrder(id: Int): Flow<OrderWithDetails?>

  @Transaction @Query("SELECT * FROM orders WHERE id = :id")
  abstract suspend fun getOrder(id: Int): OrderWithDetails?

  @Transaction @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY createdAt DESC")
  abstract fun observeByUser(userId: Int): Flow<List<OrderWithDetails>>

  /** Pedido activo para rastreo del cliente. */
  @Transaction @Query("""SELECT * FROM orders WHERE userId = :userId AND status IN ('PENDING','BAKING','READY','ON_THE_WAY')
                           ORDER BY createdAt DESC LIMIT 1""")
  abstract fun observeActiveOrder(userId: Int): Flow<OrderWithDetails?>

  /** Bandeja del staff. */
  @Transaction @Query("SELECT * FROM orders WHERE businessDate = :date AND status IN (:statuses) ORDER BY createdAt ASC")
  abstract fun observeByStatus(date: String, statuses: List<OrderStatus>): Flow<List<OrderWithDetails>>

  @Query("SELECT COUNT(*) FROM orders WHERE businessDate = :date AND status = :status")
  abstract fun observeCount(date: String, status: OrderStatus): Flow<Int>

  /** Bloque 4: todos los pedidos del día (cualquier estado) para el panel por turno. */
  @Transaction @Query("SELECT * FROM orders WHERE businessDate = :date ORDER BY createdAt ASC")
  abstract fun observeByBusinessDate(date: String): Flow<List<OrderWithDetails>>

  /** Bloque 4: guarda la URI local de la foto de evidencia de entrega. Devuelve filas afectadas. */
  @Query("UPDATE orders SET deliveryEvidenceUri = :uri WHERE id = :orderId")
  abstract suspend fun setDeliveryEvidence(orderId: Int, uri: String): Int

  // ---- sincronización ----
  @Query("SELECT * FROM orders WHERE isSynced = 0") abstract suspend fun getUnsynced(): List<OrderEntity>
  @Query("UPDATE orders SET firebaseId = :fid, isSynced = 1 WHERE id = :id") abstract suspend fun markSynced(id: Int, fid: String)
  @Query("SELECT * FROM orders WHERE firebaseId = :fid LIMIT 1") abstract suspend fun getByFirebaseId(fid: String): OrderEntity?

  @Query("UPDATE orders SET orderNumber = :n WHERE id = :id") abstract suspend fun updateOrderNumber(id: Int, n: Int)
  @Query("SELECT firebaseId FROM orders WHERE id = :id") abstract suspend fun firebaseIdOf(id: Int): String?
  /** Bandeja del staff sin filtrar por fecha. */
  @Transaction @Query("SELECT * FROM orders WHERE status IN (:statuses) ORDER BY createdAt ASC")
  abstract fun observeAllByStatus(statuses: List<OrderStatus>): Flow<List<OrderWithDetails>>
}

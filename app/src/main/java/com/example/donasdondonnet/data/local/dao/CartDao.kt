package com.example.donasdondonnet.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.donasdondonnet.data.local.entity.CartItemEntity
import kotlinx.coroutines.flow.Flow

data class CartLine(
  val productId: Int,
  val title: String,
  val imageUrl: String?,
  val price: Double,
  val stock: Int,
  val quantity: Int
)

@Dao
abstract class CartDao {
  @Query("""SELECT c.productId AS productId, p.title AS title, p.imageUrl AS imageUrl, p.price AS price,
                     p.stock AS stock, c.quantity AS quantity
              FROM cart_items c INNER JOIN products p ON p.id = c.productId ORDER BY p.title""")
  abstract fun observeLines(): Flow<List<CartLine>>

  @Query("SELECT COALESCE(SUM(quantity), 0) FROM cart_items") abstract fun observeCount(): Flow<Int>
  @Query("SELECT * FROM cart_items") abstract suspend fun getAll(): List<CartItemEntity>
  @Query("SELECT * FROM cart_items WHERE productId = :id") abstract suspend fun get(id: Int): CartItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun upsert(item: CartItemEntity)
  @Query("DELETE FROM cart_items WHERE productId = :id") abstract suspend fun remove(id: Int)
  @Query("DELETE FROM cart_items") abstract suspend fun clear()

  @Transaction
  open suspend fun add(productId: Int, qty: Int = 1) {
    val current = get(productId)?.quantity ?: 0
    upsert(CartItemEntity(productId, current + qty))
  }

  @Transaction
  open suspend fun setQuantity(productId: Int, qty: Int) {
    if (qty <= 0) remove(productId) else upsert(CartItemEntity(productId, qty))
  }
}

package com.example.donasdondonnet.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Junction
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.example.donasdondonnet.data.local.entity.CategoryEntity
import com.example.donasdondonnet.data.local.entity.ProductEntity
import com.example.donasdondonnet.data.local.entity.ProductSeasonCrossRef
import com.example.donasdondonnet.data.local.entity.SeasonEntity
import kotlinx.coroutines.flow.Flow

data class ProductWithSeasons(
  @Embedded val product: ProductEntity,
  @Relation(
    parentColumn = "id", entityColumn = "id",
    associateBy = Junction(ProductSeasonCrossRef::class, parentColumn = "productId", entityColumn = "seasonId")
  )
  val seasons: List<SeasonEntity>
)

@Dao
interface CatalogDao {
  // ---- Categorías ----
  @Query("SELECT * FROM categories ORDER BY name") fun observeCategories(): Flow<List<CategoryEntity>>
  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertCategories(list: List<CategoryEntity>)

  // ---- Productos ----
  @Query("SELECT * FROM products WHERE isActive = 1 ORDER BY title") fun observeActiveProducts(): Flow<List<ProductEntity>>
  @Query("SELECT * FROM products ORDER BY title") fun observeAllProducts(): Flow<List<ProductEntity>>  // staff / inventario
  @Query("SELECT * FROM products WHERE isActive = 1 AND categoryId = :categoryId ORDER BY title")
  fun observeByCategory(categoryId: Int): Flow<List<ProductEntity>>
  @Query("SELECT * FROM products WHERE isActive = 1 AND title LIKE '%' || :q || '%' ORDER BY title")
  fun search(q: String): Flow<List<ProductEntity>>
  @Query("SELECT * FROM products WHERE id = :id") fun observeProduct(id: Int): Flow<ProductEntity?>
  @Query("SELECT * FROM products WHERE id = :id") suspend fun getProduct(id: Int): ProductEntity?
  @Query("SELECT * FROM products WHERE isActive = 1 AND isRewardEligible = 1 ORDER BY price")
  fun observeRewardProducts(): Flow<List<ProductEntity>>
  @Query("SELECT * FROM products WHERE isActive = 1 AND stock <= :threshold ORDER BY stock")
  fun observeLowStock(threshold: Int = 5): Flow<List<ProductEntity>>
  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertProducts(list: List<ProductEntity>)
  @Update suspend fun updateProduct(product: ProductEntity)

  @Query("UPDATE products SET stock = :stock WHERE id = :id") suspend fun setStock(id: Int, stock: Int)
  @Query("UPDATE products SET isActive = :active WHERE id = :id") suspend fun setProductActive(id: Int, active: Boolean)
  @Query("UPDATE products SET imageUrl = :url WHERE id = :id") suspend fun setImageUrl(id: Int, url: String?)

  /** Descuenta stock solo si alcanza. Devuelve filas afectadas (0 = sin stock suficiente). */
  @Query("UPDATE products SET stock = stock - :qty WHERE id = :id AND stock >= :qty")
  suspend fun decrementStock(id: Int, qty: Int): Int

  @Query("UPDATE products SET stock = stock + :qty WHERE id = :id") suspend fun incrementStock(id: Int, qty: Int)

  // ---- Temporadas ----
  @Query("SELECT * FROM seasons ORDER BY startDate") fun observeSeasons(): Flow<List<SeasonEntity>>
  @Query("SELECT * FROM seasons WHERE :today BETWEEN startDate AND endDate")
  fun observeActiveSeasons(today: String): Flow<List<SeasonEntity>>
  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertSeasons(list: List<SeasonEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertProductSeasons(list: List<ProductSeasonCrossRef>)
  @Query("DELETE FROM product_seasons WHERE productId = :productId") suspend fun clearSeasonsOf(productId: Int)

  @Transaction @Query("SELECT * FROM products WHERE isActive = 1")
  fun observeProductsWithSeasons(): Flow<List<ProductWithSeasons>>

  @Query("""SELECT p.* FROM products p
              INNER JOIN product_seasons ps ON ps.productId = p.id
              WHERE ps.seasonId = :seasonId AND p.isActive = 1""")
  fun observeProductsOfSeason(seasonId: Int): Flow<List<ProductEntity>>

  @Query("SELECT COUNT(*) FROM categories") suspend fun categoryCount(): Int
}

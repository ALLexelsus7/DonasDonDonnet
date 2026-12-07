package com.example.donasdondonnet.data.local.dao

import androidx.room.*
import com.example.donasdondonnet.data.local.entity.*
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
  @Upsert suspend fun upsertCategories(list: List<CategoryEntity>)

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
  @Upsert suspend fun upsertProducts(list: List<ProductEntity>)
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
  @Upsert suspend fun upsertSeasons(list: List<SeasonEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertProductSeasons(list: List<ProductSeasonCrossRef>)
  @Query("DELETE FROM product_seasons WHERE productId = :productId") suspend fun clearSeasonsOf(productId: Int)

  @Transaction @Query("SELECT * FROM products WHERE isActive = 1")
  fun observeProductsWithSeasons(): Flow<List<ProductWithSeasons>>

  @Query("""SELECT p.* FROM products p
              INNER JOIN product_seasons ps ON ps.productId = p.id
              WHERE ps.seasonId = :seasonId AND p.isActive = 1""")
  fun observeProductsOfSeason(seasonId: Int): Flow<List<ProductEntity>>

  @Query("SELECT COUNT(*) FROM categories") suspend fun categoryCount(): Int

  @Insert suspend fun insertProduct(p: ProductEntity): Long
  @Transaction @Query("SELECT * FROM products ORDER BY title")
  fun observeAllProductsWithSeasons(): Flow<List<ProductWithSeasons>>
  @Query("SELECT id FROM categories") suspend fun getAllCategoryIds(): List<Int>
  @Query("SELECT id FROM seasons") suspend fun getAllSeasonIds(): List<Int>
  @Query("SELECT * FROM categories") suspend fun getAllCategories(): List<CategoryEntity>
  @Query("SELECT * FROM seasons") suspend fun getAllSeasons(): List<SeasonEntity>
  @Query("SELECT * FROM products") suspend fun getAllProducts(): List<ProductEntity>
  @Query("SELECT seasonId FROM product_seasons WHERE productId = :id") suspend fun seasonIdsOf(id: Int): List<Int>
}

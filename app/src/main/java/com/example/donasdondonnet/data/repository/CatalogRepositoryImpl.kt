package com.example.donasdondonnet.data.repository

import androidx.room.withTransaction
import com.example.donasdondonnet.data.local.dao.CatalogDao
import com.example.donasdondonnet.data.local.database.AppDatabase
import com.example.donasdondonnet.data.local.entity.ProductSeasonCrossRef
import com.example.donasdondonnet.data.mapper.toDomain
import com.example.donasdondonnet.data.mapper.toDto
import com.example.donasdondonnet.data.mapper.toEntity
import com.example.donasdondonnet.data.remote.firebase.FirestoreDataSource
import com.example.donasdondonnet.data.remote.firebase.FirestorePaths
import com.example.donasdondonnet.data.repository.sync.SyncManager
import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.Season
import com.example.donasdondonnet.domain.model.StoreStory
import com.example.donasdondonnet.domain.repository.CatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class CatalogRepositoryImpl(
  private val db: AppDatabase,
  private val catalogDao: CatalogDao,
  private val firestore: FirestoreDataSource,
  private val sync: SyncManager
) : CatalogRepository {

  override fun observeCategories(): Flow<List<Category>> = catalogDao.observeCategories().map { l -> l.map { it.toDomain() } }
  override fun observeSeasons(): Flow<List<Season>> = catalogDao.observeSeasons().map { l -> l.map { it.toDomain() } }

  /** Incluye inactivos (la UI filtra por isActive; el staff los necesita en inventario). */
  override fun observeProducts(): Flow<List<Product>> =
    catalogDao.observeAllProductsWithSeasons().map { l ->
      l.map { it.product.toDomain(it.seasons.map { s -> s.id.toString() }) }
    }

  override fun observeProductById(productId: String): Flow<Product?> {
    val id = productId.toIntOrNull() ?: return flowOf(null)
    return catalogDao.observeProduct(id).map { it?.toDomain() }
  }

  /** No hay tabla de historias: queda vacío hasta definir de dónde salen (Firestore / Storage). */
  override fun observeStoreStories(): Flow<List<StoreStory>> = flowOf(emptyList())

  override suspend fun syncCatalog(): Result<Unit> = runCatching {
    remoteOrNull(15_000L) { sync.pullCatalogOnce() } ?: error("No se pudo sincronizar (¿sin conexión?)")
  }

  override suspend fun upsertProduct(product: Product): Result<Unit> = runCatching {
    val entity = product.toEntity()
    val id = db.withTransaction {
      val saved = if (entity.id == 0) catalogDao.insertProduct(entity).toInt()
      else { catalogDao.upsertProducts(listOf(entity)); entity.id }
      val validSeasons = catalogDao.getAllSeasonIds().toSet()
      catalogDao.clearSeasonsOf(saved)
      catalogDao.upsertProductSeasons(
        product.seasonIds.mapNotNull { it.toIntOrNull() }.filter { it in validSeasons }.map { ProductSeasonCrossRef(saved, it) }
      )
      saved
    }
    val stored = catalogDao.getProduct(id)!!
    // Firestore encola esta escritura si no hay internet.
    remoteOrNull { firestore.saveProduct(stored.toDto(catalogDao.seasonIdsOf(id))) }
    Unit
  }

  override suspend fun updateStock(productId: String, newStock: Int): Result<Unit> = runCatching {
    require(newStock >= 0) { "El stock no puede ser negativo" }
    val id = productId.toIntOrNull() ?: error("Producto inválido")
    catalogDao.setStock(id, newStock)
    remoteOrNull { firestore.updateStock(productId, newStock) }
    Unit
  }

  /** Dev: sube el catálogo local a Firestore (úsalo una vez). */
  suspend fun publishLocalCatalog(): Result<Unit> = runCatching { sync.publishLocalCatalog() }
}

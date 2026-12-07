package com.example.donasdondonnet.data.remote.firebase

import com.example.donasdondonnet.data.local.database.AppDatabase
import com.example.donasdondonnet.data.local.database.DatabaseSeeder
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class FirestoreSeeder(
  private val firestore: FirebaseFirestore,
  private val db: AppDatabase,
) {
  /**
   * Asegura que Room tenga datos base, y si Firestore aún no tiene categorías,
   * sube categorías, temporadas, productos y ajustes globales de lealtad.
   */
  suspend fun seedCatalogAndSettingsIfMissing() {
    DatabaseSeeder { db }.seedIfEmpty(db)

    val existingCategories = firestore.collection("categories").limit(1).get().await()
    if (!existingCategories.isEmpty) return

    writeCatalogAndSettingsBatch()
  }

  /**
   * Fuerza la escritura/actualización de catálogo y ajustes en Firestore usando merge,
   * incluso si ya existen categorías.
   */
  suspend fun forceSeedCatalogAndSettings() {
    DatabaseSeeder { db }.seedIfEmpty(db)
    writeCatalogAndSettingsBatch()
  }

  private suspend fun writeCatalogAndSettingsBatch() {
    val catalogDao = db.catalogDao()
    val loyaltyDao = db.loyaltyDao()

    val categories = catalogDao.getAllCategories()
    val seasons = catalogDao.getAllSeasons()
    val products = catalogDao.getAllProducts()
    val settings = loyaltyDao.getSettings()

    val batch = firestore.batch()

    categories.forEach { category ->
      val ref = firestore.collection("categories").document(category.id.toString())
      batch.set(ref, mapOf("name" to category.name), SetOptions.merge())
    }

    seasons.forEach { season ->
      val ref = firestore.collection("seasons").document(season.id.toString())
      batch.set(
        ref,
        mapOf(
          "name" to season.name,
          "startDate" to season.startDate,
          "endDate" to season.endDate,
        ),
        SetOptions.merge(),
      )
    }

    products.forEach { product ->
      val seasonIds = catalogDao.seasonIdsOf(product.id).map { it.toString() }
      val ref = firestore.collection("products").document(product.id.toString())
      batch.set(
        ref,
        mapOf(
          "categoryId" to product.categoryId.toString(),
          "title" to product.title,
          "description" to product.description,
          "price" to product.price,
          "stock" to product.stock,
          "imageUrl" to product.imageUrl,
          "isActive" to product.isActive,
          "isRewardEligible" to product.isRewardEligible,
          "seasonIds" to seasonIds,
        ),
        SetOptions.merge(),
      )
    }

    if (settings != null) {
      val settingsRef = firestore.collection("loyalty_settings").document("global")
      batch.set(
        settingsRef,
        mapOf(
          "pointsPerCurrencyUnit" to settings.pointsPerCurrencyUnit,
          "pointsToRedeem" to settings.pointsToRedeem,
        ),
        SetOptions.merge(),
      )
    }

    batch.commit().await()
  }
}

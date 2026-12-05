package com.example.donasdondonnet.domain.repository

import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.Season
import com.example.donasdondonnet.domain.model.StoreStory
import kotlinx.coroutines.flow.Flow

interface CatalogRepository {
    fun observeCategories(): Flow<List<Category>>
    fun observeSeasons(): Flow<List<Season>>
    fun observeProducts(): Flow<List<Product>>
    fun observeProductById(productId: String): Flow<Product?>
    fun observeStoreStories(): Flow<List<StoreStory>>
    suspend fun syncCatalog(): Result<Unit>
    suspend fun upsertProduct(product: Product): Result<Unit>
    suspend fun updateStock(productId: String, newStock: Int): Result<Unit>
}

package com.example.donasdondonnet.data.repository.fake

import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.Season
import com.example.donasdondonnet.domain.model.StoreStory
import com.example.donasdondonnet.domain.repository.CatalogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * TODO(Bloque 1): Replace with Room + Firestore CatalogRepositoryImpl in RepositoryModule.kt.
 */
class InMemoryCatalogRepository : CatalogRepository {

    private val categories = MutableStateFlow(
        listOf(
            Category(id = "cat-glazed", name = "Glaseadas"),
            Category(id = "cat-filled", name = "Rellenas"),
            Category(id = "cat-season", name = "De temporada"),
            Category(id = "cat-coffee", name = "Café"),
        ),
    )

    private val seasons = MutableStateFlow(
        listOf(
            Season(
                id = "season-spring",
                name = "Primavera",
                startDate = 1_742_428_800_000L,
                endDate = 1_750_464_000_000L,
            ),
        ),
    )

    private val products = MutableStateFlow(
        listOf(
            Product(
                id = "prod-caramelo",
                categoryId = "cat-glazed",
                title = "Caramelo Don Don",
                description = "Glaseado de caramelo artesanal con toque de sal de mar.",
                price = 52.0,
                stock = 12,
                isActive = true,
                isRewardEligible = true,
            ),
            Product(
                id = "prod-fresa",
                categoryId = "cat-season",
                title = "Fresa Feliz",
                description = "Glaseado natural de fresa, vainilla y chispas de colores.",
                price = 48.0,
                stock = 9,
                isActive = true,
                isRewardEligible = true,
                seasonIds = listOf("season-spring"),
            ),
            Product(
                id = "prod-vainilla",
                categoryId = "cat-filled",
                title = "Nube de Vainilla",
                description = "Rellena de crema pastelera de vainilla artesanal.",
                price = 55.0,
                stock = 7,
                isActive = true,
                isRewardEligible = true,
            ),
            Product(
                id = "prod-moka",
                categoryId = "cat-filled",
                title = "Moka Crunch",
                description = "Chocolate oscuro, café expreso y trozos crujientes de cacao.",
                price = 58.0,
                stock = 4,
                isActive = true,
                isRewardEligible = true,
            ),
        ),
    )

    private val stories = MutableStateFlow<List<StoreStory>>(emptyList())

    override fun observeCategories(): Flow<List<Category>> = categories

    override fun observeSeasons(): Flow<List<Season>> = seasons

    override fun observeProducts(): Flow<List<Product>> = products

    override fun observeProductById(productId: String): Flow<Product?> =
        products.map { list -> list.firstOrNull { it.id == productId } }

    override fun observeStoreStories(): Flow<List<StoreStory>> = stories

    override suspend fun syncCatalog(): Result<Unit> = Result.success(Unit)

    override suspend fun upsertProduct(product: Product): Result<Unit> {
        products.value = products.value.filterNot { it.id == product.id } + product
        return Result.success(Unit)
    }

    override suspend fun updateStock(productId: String, newStock: Int): Result<Unit> {
        products.value = products.value.map { item ->
            if (item.id == productId) item.copy(stock = newStock.coerceAtLeast(0)) else item
        }
        return Result.success(Unit)
    }
}

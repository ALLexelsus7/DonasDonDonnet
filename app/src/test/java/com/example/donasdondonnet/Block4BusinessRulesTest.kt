package com.example.donasdondonnet

import com.example.donasdondonnet.data.repository.fake.InMemoryOrderRepository
import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.EmployeeFreeClaim
import com.example.donasdondonnet.domain.model.EmployeeProfile
import com.example.donasdondonnet.domain.model.FieldError
import com.example.donasdondonnet.domain.model.FulfillmentType
import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.ProductDraft
import com.example.donasdondonnet.domain.model.ProductField
import com.example.donasdondonnet.domain.model.Promotion
import com.example.donasdondonnet.domain.model.PromotionField
import com.example.donasdondonnet.domain.model.Season
import com.example.donasdondonnet.domain.model.StaffRules
import com.example.donasdondonnet.domain.model.StaffShift
import com.example.donasdondonnet.domain.model.StoreStory
import com.example.donasdondonnet.domain.model.isLowStock
import com.example.donasdondonnet.domain.model.nextStaffStatus
import com.example.donasdondonnet.domain.repository.CatalogRepository
import com.example.donasdondonnet.domain.repository.PromotionRepository
import com.example.donasdondonnet.domain.repository.StaffRepository
import com.example.donasdondonnet.domain.usecase.AdvanceOrderStatusUseCase
import com.example.donasdondonnet.domain.usecase.CancelOrderUseCase
import com.example.donasdondonnet.domain.usecase.ClaimEmployeeFreeProductUseCase
import com.example.donasdondonnet.domain.usecase.SaveProductUseCase
import com.example.donasdondonnet.domain.usecase.SendPromotionUseCase
import com.example.donasdondonnet.domain.usecase.StaffRuleException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas de negocio del Bloque 4 (Personal / Administrador). */
class Block4BusinessRulesTest {

    // -----------------------------------------------------------------------------------------
    // Pedidos: flujo de estados, evidencia y cancelación
    // -----------------------------------------------------------------------------------------

    @Test
    fun pickupOrderAdvancesToReadyThenDeliveredAndStops() = runBlocking {
        val repo = InMemoryOrderRepository()
        val advance = AdvanceOrderStatusUseCase(repo)
        repo.createOrder(order("p1", FulfillmentType.PICKUP, OrderStatus.PENDING))

        assertEquals(OrderStatus.BAKING, advance(repo.get("p1"), STAFF).getOrThrow())
        assertEquals(OrderStatus.READY, advance(repo.get("p1"), STAFF).getOrThrow())
        assertEquals(OrderStatus.DELIVERED, advance(repo.get("p1"), STAFF).getOrThrow())

        val finished = advance(repo.get("p1"), STAFF)
        assertTrue(finished.exceptionOrNull() is StaffRuleException.OrderAlreadyFinished)
        assertEquals(OrderStatus.DELIVERED, repo.get("p1").status)
    }

    @Test
    fun deliveryOrderGoesOnTheWayAndNeedsEvidenceToBeDelivered() = runBlocking {
        val repo = InMemoryOrderRepository()
        val advance = AdvanceOrderStatusUseCase(repo)
        repo.createOrder(order("d1", FulfillmentType.DELIVERY, OrderStatus.BAKING))

        assertEquals(OrderStatus.ON_THE_WAY, advance(repo.get("d1"), STAFF).getOrThrow())

        val withoutPhoto = advance(repo.get("d1"), STAFF)
        assertTrue(withoutPhoto.exceptionOrNull() is StaffRuleException.DeliveryEvidenceRequired)
        assertEquals(OrderStatus.ON_THE_WAY, repo.get("d1").status)

        val photo = "content://com.example.donasdondonnet.fileprovider/photos/IMG_test.jpg"
        assertEquals(OrderStatus.DELIVERED, advance(repo.get("d1"), STAFF, evidenceUri = photo).getOrThrow())
        assertEquals(photo, repo.get("d1").deliveryEvidenceUri)
    }

    @Test
    fun nextStaffStatusFollowsFulfillmentType() {
        assertEquals(OrderStatus.READY, order("a", FulfillmentType.PICKUP, OrderStatus.BAKING).nextStaffStatus())
        assertEquals(OrderStatus.ON_THE_WAY, order("b", FulfillmentType.DELIVERY, OrderStatus.BAKING).nextStaffStatus())
        assertNull(order("c", FulfillmentType.PICKUP, OrderStatus.CANCELLED).nextStaffStatus())
    }

    @Test
    fun onlyUnfinishedOrdersCanBeCancelled() = runBlocking {
        val repo = InMemoryOrderRepository()
        val cancel = CancelOrderUseCase(repo)
        repo.createOrder(order("c1", FulfillmentType.PICKUP, OrderStatus.PENDING))
        repo.createOrder(order("c2", FulfillmentType.DELIVERY, OrderStatus.DELIVERED))

        assertTrue(cancel(repo.get("c1"), STAFF).isSuccess)
        assertEquals(OrderStatus.CANCELLED, repo.get("c1").status)

        val delivered = cancel(repo.get("c2"), STAFF)
        assertTrue(delivered.exceptionOrNull() is StaffRuleException.OrderAlreadyFinished)
        assertEquals(OrderStatus.DELIVERED, repo.get("c2").status)

        // Un pedido cancelado tampoco puede volver a cancelarse.
        assertTrue(cancel(repo.get("c1"), STAFF).isFailure)
    }

    @Test
    fun shiftChangesAtTwoPm() {
        assertEquals(StaffShift.MORNING, StaffShift.fromHour(7))
        assertEquals(StaffShift.MORNING, StaffShift.fromHour(13))
        assertEquals(StaffShift.AFTERNOON, StaffShift.fromHour(14))
        assertEquals(StaffShift.AFTERNOON, StaffShift.fromHour(21))
    }

    // -----------------------------------------------------------------------------------------
    // Inventario: validación del producto
    // -----------------------------------------------------------------------------------------

    @Test
    fun productValidationReportsEachInvalidField() {
        val errors = SaveProductUseCase.validate(
            ProductDraft(title = "  ", description = "", priceText = "abc", stockText = "-1", categoryId = null),
        )
        assertEquals(FieldError.REQUIRED, errors[ProductField.TITLE])
        assertEquals(FieldError.NOT_A_NUMBER, errors[ProductField.PRICE])
        assertEquals(FieldError.NEGATIVE, errors[ProductField.STOCK])
        assertEquals(FieldError.REQUIRED, errors[ProductField.CATEGORY])

        val more = SaveProductUseCase.validate(
            ProductDraft(
                title = "x".repeat(StaffRules.PRODUCT_TITLE_MAX + 1),
                description = "",
                priceText = "0",
                stockText = "",
                categoryId = "1",
            ),
        )
        assertEquals(FieldError.TOO_LONG, more[ProductField.TITLE])
        assertEquals(FieldError.NOT_POSITIVE, more[ProductField.PRICE])
        assertEquals(FieldError.REQUIRED, more[ProductField.STOCK])
        assertNull(more[ProductField.CATEGORY])
    }

    @Test
    fun priceAcceptsCommaAndDollarSign() {
        assertEquals(45.5, SaveProductUseCase.parsePrice("$45,50")!!, 0.001)
        assertEquals(32.0, SaveProductUseCase.parsePrice(" 32 ")!!, 0.001)
        assertNull(SaveProductUseCase.parsePrice("treinta"))
    }

    @Test
    fun saveProductRejectsDuplicateTitleAndSavesValidOne() = runBlocking {
        val catalog = FakeCatalogRepository(listOf(product("1", "Glaseada clásica", stock = 10)))
        val save = SaveProductUseCase(catalog)

        val duplicate = save(draft(title = "glaseada CLÁSICA"))
        val error = duplicate.exceptionOrNull() as StaffRuleException.InvalidProduct
        assertEquals(FieldError.DUPLICATE, error.errors[ProductField.TITLE])

        // Editar el mismo producto conservando su nombre no cuenta como duplicado.
        assertTrue(save(draft(id = "1", title = "Glaseada clásica", stockText = "4")).isSuccess)
        assertEquals(4, catalog.products.value.first { it.id == "1" }.stock)

        assertTrue(save(draft(title = "Dona de cajeta", priceText = "$38,50")).isSuccess)
        val created = catalog.products.value.first { it.title == "Dona de cajeta" }
        assertEquals(38.5, created.price, 0.001)
        assertTrue(created.isLowStock.not())
    }

    // -----------------------------------------------------------------------------------------
    // Perfil: reclamo mensual de producto gratis
    // -----------------------------------------------------------------------------------------

    @Test
    fun employeeClaimChecksProfileProductStockAndMonthlyLimit() = runBlocking {
        val catalog = FakeCatalogRepository(
            listOf(
                product("1", "Glaseada clásica", stock = 10),
                product("2", "Rellena de fresa", stock = 0),
                product("3", "Oculta", stock = 5, isActive = false),
            ),
        )
        val staff = FakeStaffRepository(limit = 2)
        val claim = ClaimEmployeeFreeProductUseCase(staff, catalog)

        assertTrue(claim("otro", "1", TODAY).exceptionOrNull() is StaffRuleException.EmployeeProfileMissing)
        assertTrue(claim(STAFF, "2", TODAY).exceptionOrNull() is StaffRuleException.OutOfStock)
        assertTrue(claim(STAFF, "3", TODAY).exceptionOrNull() is StaffRuleException.ProductUnavailable)
        assertTrue(claim(STAFF, "99", TODAY).exceptionOrNull() is StaffRuleException.ProductUnavailable)

        assertTrue(claim(STAFF, "1", TODAY).isSuccess)
        assertTrue(claim(STAFF, "1", TODAY).isSuccess)

        val overLimit = claim(STAFF, "1", TODAY).exceptionOrNull()
        assertTrue(overLimit is StaffRuleException.MonthlyLimitReached)
        assertEquals(2, (overLimit as StaffRuleException.MonthlyLimitReached).limit)
        assertEquals(2, staff.claims.value.size)
    }

    // -----------------------------------------------------------------------------------------
    // Promociones
    // -----------------------------------------------------------------------------------------

    @Test
    fun promotionNeedsTitleAndBodyWithinLimits() = runBlocking {
        val promotions = FakePromotionRepository()
        val send = SendPromotionUseCase(promotions)

        val empty = send("  ", "", STAFF).exceptionOrNull() as StaffRuleException.InvalidPromotion
        assertEquals(FieldError.REQUIRED, empty.errors[PromotionField.TITLE])
        assertEquals(FieldError.REQUIRED, empty.errors[PromotionField.BODY])

        val tooLong = send("2x1", "x".repeat(StaffRules.PROMOTION_BODY_MAX + 1), STAFF)
            .exceptionOrNull() as StaffRuleException.InvalidPromotion
        assertEquals(FieldError.TOO_LONG, tooLong.errors[PromotionField.BODY])
        assertTrue(promotions.sent.isEmpty())

        val ok = send("  ¡2x1!  ", "Hoy 2x1 en glaseadas.", STAFF).getOrThrow()
        assertEquals("¡2x1!", ok.title)
        assertEquals(1, promotions.sent.size)
    }

    // -----------------------------------------------------------------------------------------
    // Helpers y repositorios falsos
    // -----------------------------------------------------------------------------------------

    private companion object {
        const val STAFF = "local-2"
        const val TODAY = "2026-12-07"

        fun order(id: String, type: FulfillmentType, status: OrderStatus) = Order(
            id = id,
            userId = "local-1",
            fulfillmentType = type,
            businessDate = TODAY,
            orderNumber = "#DD-$id",
            createdAt = System.currentTimeMillis(),
            status = status,
            subtotal = 64.0,
            totalAmount = 64.0,
            deliveryAddress = if (type == FulfillmentType.DELIVERY) "Av. Patria 1201" else null,
        )

        fun product(id: String, title: String, stock: Int, isActive: Boolean = true) = Product(
            id = id,
            categoryId = "1",
            title = title,
            description = "",
            price = 32.0,
            stock = stock,
            isActive = isActive,
        )

        fun draft(
            id: String? = null,
            title: String,
            priceText: String = "32",
            stockText: String = "12",
        ) = ProductDraft(
            id = id,
            title = title,
            description = "",
            priceText = priceText,
            stockText = stockText,
            categoryId = "1",
        )

        suspend fun InMemoryOrderRepository.get(id: String): Order =
            observeOrdersByBusinessDate(TODAY).first().first { it.id == id }
    }

    private class FakeCatalogRepository(initial: List<Product>) : CatalogRepository {
        val products = MutableStateFlow(initial)
        private var nextId = 100

        override fun observeCategories(): Flow<List<Category>> = flowOf(listOf(Category("1", "Glaseadas")))
        override fun observeSeasons(): Flow<List<Season>> = flowOf(emptyList())
        override fun observeProducts(): Flow<List<Product>> = products
        override fun observeProductById(productId: String): Flow<Product?> =
            products.map { list -> list.firstOrNull { it.id == productId } }

        override fun observeStoreStories(): Flow<List<StoreStory>> = flowOf(emptyList())
        override suspend fun syncCatalog(): Result<Unit> = Result.success(Unit)

        override suspend fun upsertProduct(product: Product): Result<Unit> {
            val saved = if (product.id.isBlank()) product.copy(id = (nextId++).toString()) else product
            products.update { list -> list.filterNot { it.id == saved.id } + saved }
            return Result.success(Unit)
        }

        override suspend fun updateStock(productId: String, newStock: Int): Result<Unit> {
            products.update { list -> list.map { if (it.id == productId) it.copy(stock = newStock) else it } }
            return Result.success(Unit)
        }
    }

    private class FakeStaffRepository(limit: Int) : StaffRepository {
        private val profile = EmployeeProfile(STAFF, "EMP-001", hireDate = 0L, monthlyFreeLimit = limit)
        val claims = MutableStateFlow<List<EmployeeFreeClaim>>(emptyList())

        override fun observeEmployeeProfile(userId: String): Flow<EmployeeProfile?> =
            flowOf(profile.takeIf { userId == it.userId })

        override fun observeMonthlyFreeClaims(employeeId: String, yearMonth: String): Flow<List<EmployeeFreeClaim>> =
            claims.map { list -> list.filter { it.employeeId == employeeId && it.claimDate.startsWith(yearMonth) } }

        override suspend fun claimFreeProduct(employeeId: String, productId: String): Result<EmployeeFreeClaim> {
            val claim = EmployeeFreeClaim(
                id = (claims.value.size + 1).toString(),
                employeeId = employeeId,
                productId = productId,
                claimDate = TODAY,
                claimedAt = System.currentTimeMillis(),
            )
            claims.update { it + claim }
            return Result.success(claim)
        }
    }

    private class FakePromotionRepository : PromotionRepository {
        val sent = mutableListOf<Promotion>()

        override fun observePromotions(): Flow<List<Promotion>> = flowOf(sent.toList())

        override suspend fun sendPromotion(title: String, body: String, sentByUserId: String?): Result<Promotion> {
            val promotion = Promotion(
                id = (sent.size + 1).toString(),
                title = title,
                body = body,
                createdAt = System.currentTimeMillis(),
                sentBy = sentByUserId,
            )
            sent += promotion
            return Result.success(promotion)
        }
    }
}

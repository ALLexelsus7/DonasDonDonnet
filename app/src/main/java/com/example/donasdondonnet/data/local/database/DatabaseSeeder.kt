package com.example.donasdondonnet.data.local.database

import androidx.room.RoomDatabase
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.donasdondonnet.data.local.entity.CategoryEntity
import com.example.donasdondonnet.data.local.entity.CouponEntity
import com.example.donasdondonnet.data.local.entity.CustomerProfileEntity
import com.example.donasdondonnet.data.local.entity.EmployeeProfileEntity
import com.example.donasdondonnet.data.local.entity.LoyaltySettingsEntity
import com.example.donasdondonnet.data.local.entity.LoyaltyTransactionEntity
import com.example.donasdondonnet.data.local.entity.OrderEntity
import com.example.donasdondonnet.data.local.entity.OrderItemEntity
import com.example.donasdondonnet.data.local.entity.OrderStatusHistoryEntity
import com.example.donasdondonnet.data.local.entity.ProductEntity
import com.example.donasdondonnet.data.local.entity.ProductSeasonCrossRef
import com.example.donasdondonnet.data.local.entity.SeasonEntity
import com.example.donasdondonnet.data.local.entity.UserEntity
import com.example.donasdondonnet.domain.model.FulfillmentType
import com.example.donasdondonnet.domain.model.LoyaltyTransactionType
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.UserRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Callback de Room que inserta los datos iniciales cuando se crea la BD (primera instalación).
 * Idempotente en seedIfEmpty: solo inserta si no hay categorías. Respeta el orden padres -> hijos por las FK.
 * @param dbProvider devuelve la instancia ya construida (se llama dentro de una corrutina, después del build).
 */
class DatabaseSeeder(private val dbProvider: () -> AppDatabase) : RoomDatabase.Callback() {

  override fun onCreate(db: SupportSQLiteDatabase) {
    super.onCreate(db)
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { seedIfEmpty(dbProvider()) }
  }

  private val dayMs = 86_400_000L
  private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  private fun date(ms: Long) = dateFmt.format(Date(ms))

  suspend fun seedIfEmpty(db: AppDatabase) {
    if (db.catalogDao().categoryCount() > 0) return
    seed(db)
  }

  suspend fun seed(db: AppDatabase) = db.withTransaction {
    val now = System.currentTimeMillis()
    val today = date(now)

    // ---------- Bloque 1: base ----------
    val userDao = db.userDao()
    val catalog = db.catalogDao()
    val loyalty = db.loyaltyDao()
    val couponDao = db.couponDao()

    catalog.upsertCategories(
      listOf(
        CategoryEntity(1, "Glaseadas"),
        CategoryEntity(2, "Rellenas"),
        CategoryEntity(3, "De temporada"),
        CategoryEntity(4, "Café"),
        CategoryEntity(5, "Cajas"),
      ),
    )
    catalog.upsertSeasons(
      listOf(SeasonEntity(1, "Primavera", date(now - 30 * dayMs), date(now + 60 * dayMs))),
    )
    loyalty.upsertSettings(
      LoyaltySettingsEntity(id = 1, pointsPerCurrencyUnit = 10.0, pointsToRedeem = 1800),
    )

    // Usuarios demo (firebaseUid se vincula al iniciar sesión con Firebase Auth usando el mismo email)
    userDao.upsertUser(
      UserEntity(1, null, "Valeria Ortega", "valeria@donas.mx", "", "3310000001", UserRole.CUSTOMER, true, now),
    )
    userDao.upsertUser(
      UserEntity(2, null, "Luis Mendoza", "luis@donas.mx", "", "3310000002", UserRole.STAFF, true, now),
    )

    // ---------- Bloque 2: perfiles y catálogo ----------
    userDao.upsertCustomerProfile(CustomerProfileEntity(userId = 1, loyaltyPoints = 4200))
    userDao.upsertEmployeeProfile(EmployeeProfileEntity(2, "EMP-001", date(now - 365 * dayMs), 15))

    catalog.upsertProducts(
      listOf(
        ProductEntity(1, 1, "Caramelo Don Don", "Glaseado de caramelo y sal", 52.0, 8, null, true, true),
        ProductEntity(2, 3, "Fresa Feliz", "Fresa, vainilla y sprinkles", 48.0, 5, null, true, true),
        ProductEntity(3, 2, "Nube de Vainilla", "Crema de vainilla artesanal", 55.0, 12, null, true, true),
        ProductEntity(4, 1, "Moka Crunch", "Chocolate, café y cacao", 58.0, 3, null, true, true),
        ProductEntity(5, 1, "Glaseado Clásico", "El de siempre, glaseado blanco", 38.0, 20, null, true, true),
        ProductEntity(6, 4, "Latte Vainilla", "Espresso con leche y vainilla", 45.0, 30, null, true, false),
        ProductEntity(7, 4, "Cold Brew", "Café frío de extracción lenta", 50.0, 30, null, true, false),
        ProductEntity(8, 5, "Caja Feliz (6)", "Caja con 6 donas surtidas", 240.0, 10, null, true, false),
      ),
    )
    catalog.upsertProductSeasons(listOf(ProductSeasonCrossRef(2, 1), ProductSeasonCrossRef(5, 1)))

    // ---------- Bloque 3: promociones y pedidos ----------
    couponDao.upsert(
      CouponEntity(1, 1, "DONCLUB-VALERIA-10", 10.0, now - dayMs, now + 30 * dayMs, redeemedAt = now),
    )
    couponDao.upsert(
      CouponEntity(2, 1, "DONCLUB-VALERIA-15", 15.0, now, now + 30 * dayMs),
    )

    val orderDao = db.orderDao()
    val orderId = orderDao.insertOrder(
      OrderEntity(
        id = 1,
        userId = 1,
        couponId = 1,
        fulfillmentType = FulfillmentType.PICKUP,
        businessDate = today,
        orderNumber = 284,
        createdAt = now - 20 * 60_000L,
        status = OrderStatus.BAKING,
        estimatedReadyAt = now + 10 * 60_000L,
        preparedBy = 2,
        subtotal = 100.0,
        discountAmount = 10.0,
        totalAmount = 90.0,
        isSynced = true,
      ),
    ).toInt()
    orderDao.insertItems(
      listOf(
        OrderItemEntity(orderId = orderId, productId = 1, quantity = 1, unitPrice = 52.0),
        OrderItemEntity(orderId = orderId, productId = 2, quantity = 1, unitPrice = 48.0),
      ),
    )
    orderDao.insertHistory(
      OrderStatusHistoryEntity(orderId = orderId, status = OrderStatus.PENDING, changedBy = null, changedAt = now - 20 * 60_000L),
    )
    orderDao.insertHistory(
      OrderStatusHistoryEntity(orderId = orderId, status = OrderStatus.BAKING, changedBy = 2, changedAt = now - 15 * 60_000L),
    )

    // ---------- Bloque 4: lealtad ----------
    loyalty.insertTransaction(
      LoyaltyTransactionEntity(
        customerId = 1,
        orderId = orderId,
        points = 900,
        type = LoyaltyTransactionType.EARNED,
        createdAt = now - 20 * 60_000L,
        isSynced = true,
      ),
    )
  }
}

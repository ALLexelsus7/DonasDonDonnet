package com.example.donasdondonnet.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.donasdondonnet.data.local.dao.CartDao
import com.example.donasdondonnet.data.local.dao.CatalogDao
import com.example.donasdondonnet.data.local.dao.CouponDao
import com.example.donasdondonnet.data.local.dao.EmployeeClaimDao
import com.example.donasdondonnet.data.local.dao.LoyaltyDao
import com.example.donasdondonnet.data.local.dao.OrderDao
import com.example.donasdondonnet.data.local.dao.UserDao
import com.example.donasdondonnet.data.local.entity.*

@Database(
  entities = [
    // Bloque 1
    UserEntity::class, CategoryEntity::class, SeasonEntity::class, LoyaltySettingsEntity::class,
    // Bloque 2
    CustomerProfileEntity::class, EmployeeProfileEntity::class, ProductEntity::class, ProductSeasonCrossRef::class,
    // Bloque 3
    CouponEntity::class, OrderEntity::class, OrderItemEntity::class, OrderStatusHistoryEntity::class,
    // Bloque 4
    RewardRedemptionEntity::class, LoyaltyTransactionEntity::class, EmployeeFreeClaimEntity::class,
    // Extra solo local (carrito)
    CartItemEntity::class
  ],
  version = 2,
  exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun userDao(): UserDao
  abstract fun catalogDao(): CatalogDao
  abstract fun orderDao(): OrderDao
  abstract fun loyaltyDao(): LoyaltyDao
  abstract fun couponDao(): CouponDao
  abstract fun employeeClaimDao(): EmployeeClaimDao
  abstract fun cartDao(): CartDao

  companion object {
    const val NAME = "donas_don_donnet.db"
    @Volatile private var INSTANCE: AppDatabase? = null

    /** v1 -> v2 (Bloque 4): columna para la foto de evidencia de entrega. No borra datos. */
    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE orders ADD COLUMN deliveryEvidenceUri TEXT")
      }
    }

    /** Singleton. Hilt/Koin deben llamar a esta función (el seeder necesita la misma instancia). */
    fun getInstance(context: Context): AppDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: build(context.applicationContext).also { INSTANCE = it }
      }

    private fun build(appContext: Context): AppDatabase =
      Room.databaseBuilder(appContext, AppDatabase::class.java, NAME)
        .addCallback(DatabaseSeeder { getInstance(appContext) })
        .addMigrations(MIGRATION_1_2)
        .fallbackToDestructiveMigration(dropAllTables = true) // solo desarrollo
        .build()
  }
}

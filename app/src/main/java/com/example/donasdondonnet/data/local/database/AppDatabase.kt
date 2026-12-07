package com.example.donasdondonnet.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.donasdondonnet.data.local.dao.CartDao
import com.example.donasdondonnet.data.local.dao.CatalogDao
import com.example.donasdondonnet.data.local.dao.CouponDao
import com.example.donasdondonnet.data.local.dao.EmployeeClaimDao
import com.example.donasdondonnet.data.local.dao.LoyaltyDao
import com.example.donasdondonnet.data.local.dao.OrderDao
import com.example.donasdondonnet.data.local.dao.UserDao
import com.example.donasdondonnet.data.local.entity.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
  entities = [
    UserEntity::class, CategoryEntity::class, SeasonEntity::class, LoyaltySettingsEntity::class,
    CustomerProfileEntity::class, EmployeeProfileEntity::class, ProductEntity::class, ProductSeasonCrossRef::class,
    CouponEntity::class, OrderEntity::class, OrderItemEntity::class, OrderStatusHistoryEntity::class,
    RewardRedemptionEntity::class, LoyaltyTransactionEntity::class, EmployeeFreeClaimEntity::class,
    CartItemEntity::class
  ],
  version = 1,
  exportSchema = true
)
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

    fun getInstance(context: Context): AppDatabase =
      INSTANCE ?: synchronized(this) { INSTANCE ?: build(context.applicationContext).also { INSTANCE = it } }

    fun build(appContext: Context, seed: Boolean = true): AppDatabase {
      val builder = Room.databaseBuilder(appContext, AppDatabase::class.java, NAME)
        .fallbackToDestructiveMigration(dropAllTables = true) // solo desarrollo: reemplazar por Migrations al publicar
      if (seed) {
        builder.addCallback(object : Callback() {
          override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
              DatabaseSeeder.seedIfEmpty(getInstance(appContext))
            }
          }
        })
      }
      return builder.build()
    }
  }
}

package com.example.donasdondonnet.data.local.dao
import com.example.donasdondonnet.domain.model.UserRole

import androidx.room.*
import com.example.donasdondonnet.data.local.entity.*
import kotlinx.coroutines.flow.Flow

data class UserWithProfiles(
  @Embedded val user: UserEntity,
  @Relation(parentColumn = "id", entityColumn = "userId") val customerProfile: CustomerProfileEntity?,
  @Relation(parentColumn = "id", entityColumn = "userId") val employeeProfile: EmployeeProfileEntity?
)

@Dao
abstract class UserDao {
  @Upsert abstract suspend fun upsertUser(user: UserEntity): Long
  @Upsert abstract suspend fun upsertCustomerProfile(p: CustomerProfileEntity)
  @Upsert abstract suspend fun upsertEmployeeProfile(p: EmployeeProfileEntity)

  @Query("SELECT * FROM users WHERE id = :id") abstract suspend fun getById(id: Int): UserEntity?
  @Query("SELECT * FROM users WHERE email = :email LIMIT 1") abstract suspend fun getByEmail(email: String): UserEntity?
  @Query("SELECT * FROM users WHERE firebaseUid = :uid LIMIT 1") abstract suspend fun getByFirebaseUid(uid: String): UserEntity?

  @Transaction @Query("SELECT * FROM users WHERE id = :id")
  abstract fun observeWithProfiles(id: Int): Flow<UserWithProfiles?>

  @Transaction @Query("SELECT * FROM users WHERE firebaseUid = :uid LIMIT 1")
  abstract fun observeWithProfilesByUid(uid: String): Flow<UserWithProfiles?>

  @Query("SELECT * FROM customer_profiles WHERE userId = :userId")
  abstract fun observeCustomerProfile(userId: Int): Flow<CustomerProfileEntity?>

  @Query("SELECT * FROM employee_profiles WHERE userId = :userId")
  abstract suspend fun getEmployeeProfile(userId: Int): EmployeeProfileEntity?

  @Query("UPDATE users SET isActive = :active WHERE id = :id")
  abstract suspend fun setActive(id: Int, active: Boolean)

  /** Registra usuario + perfil de cliente en una sola transacción. Devuelve el id local. */
  @Transaction
  open suspend fun registerCustomer(user: UserEntity, initialPoints: Int = 0): Int {
    val id = upsertUser(user.copy(role = UserRole.CUSTOMER)).toInt()
    upsertCustomerProfile(CustomerProfileEntity(id, initialPoints))
    return id
  }

  @Transaction
  open suspend fun registerEmployee(user: UserEntity, profile: EmployeeProfileEntity): Int {
    val id = upsertUser(user.copy(role = UserRole.STAFF)).toInt()
    upsertEmployeeProfile(profile.copy(userId = id))
    return id
  }

  @Query("DELETE FROM users") abstract suspend fun clearAll()

  @Update abstract suspend fun updateUser(user: UserEntity)
  @Query("UPDATE users SET firebaseUid = :uid WHERE id = :id") abstract suspend fun linkFirebaseUid(id: Int, uid: String)
  @Query("SELECT * FROM customer_profiles WHERE userId = :id") abstract suspend fun getCustomerProfile(id: Int): CustomerProfileEntity?
  @Query("SELECT * FROM employee_profiles WHERE userId = :id") abstract fun observeEmployeeProfile(id: Int): Flow<EmployeeProfileEntity?>
  @Query("UPDATE customer_profiles SET loyaltyPoints = :points WHERE userId = :id") abstract suspend fun setLoyaltyPoints(id: Int, points: Int)
}

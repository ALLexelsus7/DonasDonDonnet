package com.example.donasdondonnet.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.example.donasdondonnet.data.local.entity.CustomerProfileEntity
import com.example.donasdondonnet.data.local.entity.EmployeeProfileEntity
import com.example.donasdondonnet.data.local.entity.UserEntity
import com.example.donasdondonnet.data.local.entity.UserRole
import kotlinx.coroutines.flow.Flow

data class UserWithProfiles(
  @Embedded val user: UserEntity,
  @Relation(parentColumn = "id", entityColumn = "userId") val customerProfile: CustomerProfileEntity?,
  @Relation(parentColumn = "id", entityColumn = "userId") val employeeProfile: EmployeeProfileEntity?
)

@Dao
abstract class UserDao {
  @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun upsertUser(user: UserEntity): Long
  @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun upsertCustomerProfile(p: CustomerProfileEntity)
  @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun upsertEmployeeProfile(p: EmployeeProfileEntity)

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

  @Transaction
  open suspend fun registerCustomer(user: UserEntity, initialPoints: Int = 0): Int {
    val id = upsertUser(user.copy(role = UserRole.CUSTOMER)).toInt()
    upsertCustomerProfile(CustomerProfileEntity(id, initialPoints))
    return id
  }

  @Transaction
  open suspend fun registerEmployee(user: UserEntity, profile: EmployeeProfileEntity): Int {
    val id = upsertUser(user.copy(role = UserRole.EMPLOYEE)).toInt()
    upsertEmployeeProfile(profile.copy(userId = id))
    return id
  }

  @Query("DELETE FROM users") abstract suspend fun clearAll()
}

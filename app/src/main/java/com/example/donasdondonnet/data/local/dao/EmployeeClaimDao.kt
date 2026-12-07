package com.example.donasdondonnet.data.local.dao

import androidx.room.*
import com.example.donasdondonnet.data.local.entity.EmployeeFreeClaimEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EmployeeClaimDao {
  @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(c: EmployeeFreeClaimEntity): Long

  @Query("SELECT COUNT(*) FROM employee_free_claims WHERE employeeId = :employeeId AND claimDate = :date")
  suspend fun countForDay(employeeId: Int, date: String): Int

  /** monthPrefix = "2026-12" */
  @Query("SELECT COUNT(*) FROM employee_free_claims WHERE employeeId = :employeeId AND claimDate LIKE :monthPrefix || '%'")
  fun observeMonthCount(employeeId: Int, monthPrefix: String): Flow<Int>

  @Query("SELECT * FROM employee_free_claims WHERE employeeId = :employeeId ORDER BY claimedAt DESC")
  fun observeByEmployee(employeeId: Int): Flow<List<EmployeeFreeClaimEntity>>

  @Query("SELECT * FROM employee_free_claims WHERE isSynced = 0") suspend fun getUnsynced(): List<EmployeeFreeClaimEntity>

  @Query("UPDATE employee_free_claims SET firebaseId = :fid, isSynced = 1 WHERE id = :id")
  suspend fun markSynced(id: Int, fid: String)
}

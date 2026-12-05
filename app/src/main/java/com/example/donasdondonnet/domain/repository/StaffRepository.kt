package com.example.donasdondonnet.domain.repository

import com.example.donasdondonnet.domain.model.EmployeeFreeClaim
import com.example.donasdondonnet.domain.model.EmployeeProfile
import kotlinx.coroutines.flow.Flow

interface StaffRepository {
    fun observeEmployeeProfile(userId: String): Flow<EmployeeProfile?>
    fun observeMonthlyFreeClaims(employeeId: String, yearMonth: String): Flow<List<EmployeeFreeClaim>>
    suspend fun claimFreeProduct(employeeId: String, productId: String): Result<EmployeeFreeClaim>
}

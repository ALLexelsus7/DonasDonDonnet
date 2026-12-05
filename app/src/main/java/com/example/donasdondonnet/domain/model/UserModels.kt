package com.example.donasdondonnet.domain.model

data class User(
    val id: String,
    val name: String,
    val email: String,
    val phone: String = "",
    val role: UserRole = UserRole.CUSTOMER,
    val isActive: Boolean = true,
    val createdAt: Long = 0L,
)

data class CustomerProfile(
    val userId: String,
    val loyaltyPoints: Int = 0,
)

data class EmployeeProfile(
    val userId: String,
    val employeeCode: String,
    val hireDate: Long,
    val monthlyFreeLimit: Int,
)

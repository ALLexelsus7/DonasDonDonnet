package com.example.donasdondonnet.data.mapper

import com.example.donasdondonnet.data.local.entity.*
import com.example.donasdondonnet.data.remote.dto.*
import com.example.donasdondonnet.domain.model.CustomerProfile
import com.example.donasdondonnet.domain.model.EmployeeProfile
import com.example.donasdondonnet.domain.model.User
import com.example.donasdondonnet.domain.model.UserRole

/** id de dominio del usuario = uid de Firebase (o "local-N" si todavía no está vinculado). */
fun UserEntity.toDomain() = User(
  id = firebaseUid ?: "$LOCAL_ID_PREFIX$id",
  name = name, email = email, phone = phone.orEmpty(),
  role = role, isActive = isActive, createdAt = createdAt
)

fun CustomerProfileEntity.toDomain(domainUserId: String) = CustomerProfile(domainUserId, loyaltyPoints)

fun EmployeeProfileEntity.toDomain(domainUserId: String) =
  EmployeeProfile(domainUserId, employeeCode, IsoDates.toMillis(hireDate), monthlyFreeLimit)

fun parseUserRole(raw: String): UserRole = when (raw.uppercase()) {
  "EMPLOYEE" -> UserRole.STAFF // valor antiguo del diccionario
  else -> runCatching { UserRole.valueOf(raw.uppercase()) }.getOrDefault(UserRole.CUSTOMER)
}

fun UserDto.toEntity(localId: Int = 0) = UserEntity(
  id = localId, firebaseUid = uid, name = name, email = email, passwordHash = "",
  phone = phone, role = parseUserRole(role), isActive = isActive, createdAt = createdAt
)

fun UserEntity.toDto(customer: CustomerProfileEntity?, employee: EmployeeProfileEntity?) = UserDto(
  uid = firebaseUid.orEmpty(), name = name, email = email, phone = phone, role = role.name,
  isActive = isActive, createdAt = createdAt,
  customerProfile = customer?.let { CustomerProfileDto(it.loyaltyPoints) },
  employeeProfile = employee?.let { EmployeeProfileDto(it.employeeCode, it.hireDate, it.monthlyFreeLimit) }
)

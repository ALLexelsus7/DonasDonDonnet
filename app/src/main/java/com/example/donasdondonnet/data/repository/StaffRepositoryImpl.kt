package com.example.donasdondonnet.data.repository

import com.example.donasdondonnet.data.local.dao.*
import com.example.donasdondonnet.data.mapper.IsoDates
import com.example.donasdondonnet.data.mapper.toDomain
import com.example.donasdondonnet.data.remote.firebase.FirestoreDataSource
import com.example.donasdondonnet.data.repository.sync.SyncManager
import com.example.donasdondonnet.domain.model.EmployeeFreeClaim
import com.example.donasdondonnet.domain.model.EmployeeProfile
import com.example.donasdondonnet.domain.repository.StaffRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class StaffRepositoryImpl(
  private val userDao: UserDao,
  private val loyaltyDao: LoyaltyDao,
  private val claimDao: EmployeeClaimDao,
  private val firestore: FirestoreDataSource,
  private val ids: IdResolver,
  private val sync: SyncManager
) : StaffRepository {

  override fun observeEmployeeProfile(userId: String): Flow<EmployeeProfile?> = flow<EmployeeProfile?> {
    val local = ids.userToLocal(userId)
    if (local == null) emit(null)
    else emitAll(userDao.observeEmployeeProfile(local).map { it?.toDomain(userId) })
  }

  /** yearMonth = "2026-12" */
  override fun observeMonthlyFreeClaims(employeeId: String, yearMonth: String): Flow<List<EmployeeFreeClaim>> = flow {
    val local = ids.userToLocal(employeeId)
    if (local == null) emit(emptyList())
    else emitAll(claimDao.observeByEmployee(local).map { l ->
      l.filter { it.claimDate.startsWith(yearMonth) }.map { it.toDomain(employeeId) }
    })
  }

  override suspend fun claimFreeProduct(employeeId: String, productId: String): Result<EmployeeFreeClaim> = runCatching {
    val local = ids.userToLocal(employeeId) ?: error("Empleado no encontrado")
    val pid = productId.toIntOrNull() ?: error("Producto inválido")
    val today = IsoDates.today()

    // validación entre dispositivos (mejor esfuerzo; sin internet se valida solo en local)
    if (remoteOrNull(3_000L) { firestore.hasClaimedOn(employeeId, today) } == true) {
      error("Ya reclamaste tu producto gratis de hoy")
    }

    when (val r = loyaltyDao.claimFreeProduct(local, pid, today)) {
      is ClaimResult.Success -> {
        sync.pushPendingAsync()
        loyaltyDao.getClaim(r.claimId)!!.toDomain(employeeId)
      }
      ClaimResult.NotAnEmployee -> error("Solo el personal puede reclamar productos gratis")
      ClaimResult.AlreadyClaimedToday -> error("Ya reclamaste tu producto gratis de hoy")
      is ClaimResult.MonthlyLimitReached -> error("Alcanzaste tu límite mensual (${r.limit})")
      ClaimResult.ProductUnavailable -> error("Producto no disponible o sin existencias")
    }
  }
}

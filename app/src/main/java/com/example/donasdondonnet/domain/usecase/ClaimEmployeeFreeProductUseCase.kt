package com.example.donasdondonnet.domain.usecase

import com.example.donasdondonnet.domain.model.EmployeeFreeClaim
import com.example.donasdondonnet.domain.repository.CatalogRepository
import com.example.donasdondonnet.domain.repository.StaffRepository
import kotlinx.coroutines.flow.first

/**
 * Reclamo mensual de producto gratis del personal. Valida perfil de empleado, producto activo,
 * existencias y el límite mensual (employee_profiles.monthlyFreeLimit).
 * El repositorio vuelve a validar todo en una transacción y además permite un solo reclamo por día.
 */
class ClaimEmployeeFreeProductUseCase(
    private val staffRepository: StaffRepository,
    private val catalogRepository: CatalogRepository,
) {
    /** @param today fecha local "yyyy-MM-dd" (de ahí se toma el mes "yyyy-MM"). */
    suspend operator fun invoke(
        employeeId: String,
        productId: String,
        today: String,
    ): Result<EmployeeFreeClaim> {
        val profile = staffRepository.observeEmployeeProfile(employeeId).first()
            ?: return Result.failure(StaffRuleException.EmployeeProfileMissing())

        val product = catalogRepository.observeProductById(productId).first()
        if (product == null || !product.isActive) {
            return Result.failure(StaffRuleException.ProductUnavailable())
        }
        if (product.stock <= 0) {
            return Result.failure(StaffRuleException.OutOfStock())
        }

        val usedThisMonth = staffRepository.observeMonthlyFreeClaims(employeeId, today.take(7)).first().size
        if (usedThisMonth >= profile.monthlyFreeLimit) {
            return Result.failure(StaffRuleException.MonthlyLimitReached(profile.monthlyFreeLimit))
        }

        return staffRepository.claimFreeProduct(employeeId, productId)
    }
}

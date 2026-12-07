package com.example.donasdondonnet.domain.usecase

import com.example.donasdondonnet.domain.model.FieldError
import com.example.donasdondonnet.domain.model.ProductField
import com.example.donasdondonnet.domain.model.PromotionField

/**
 * Reglas de negocio del Bloque 4 que no se cumplieron.
 * La UI reconoce cada tipo y muestra su texto desde strings.xml; el mensaje es solo de respaldo.
 */
sealed class StaffRuleException(message: String) : IllegalStateException(message) {
    class OrderAlreadyFinished : StaffRuleException("El pedido ya está finalizado.")
    class DeliveryEvidenceRequired : StaffRuleException("Toma la foto de evidencia antes de entregar.")
    class EmployeeProfileMissing : StaffRuleException("No encontramos tu perfil de empleado.")
    class ProductUnavailable : StaffRuleException("El producto no está disponible.")
    class OutOfStock : StaffRuleException("El producto no tiene existencias.")
    class MonthlyLimitReached(val limit: Int) : StaffRuleException("Alcanzaste tu límite mensual ($limit).")
    class InvalidProduct(val errors: Map<ProductField, FieldError>) : StaffRuleException("Revisa los datos del producto.")
    class InvalidPromotion(val errors: Map<PromotionField, FieldError>) : StaffRuleException("Revisa los datos de la promoción.")
    /** El servidor (reglas de Firestore) rechazó el cambio porque la cuenta no tiene permiso de personal. */
    class PermissionDenied : StaffRuleException("No tienes permiso para guardar este cambio.")
}

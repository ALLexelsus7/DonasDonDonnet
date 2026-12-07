package com.example.donasdondonnet.domain.model

/**
 * Modelos y reglas puras del Bloque 4 (Personal / Administrador).
 * Solo Kotlin estándar: sin Android, Room ni Firebase.
 */

/** Turno de trabajo del personal. El vespertino empieza a las [AFTERNOON_START_HOUR] h. */
enum class StaffShift {
    MORNING,
    AFTERNOON,
    ;

    companion object {
        const val AFTERNOON_START_HOUR = 14

        fun fromHour(hourOfDay: Int): StaffShift =
            if (hourOfDay < AFTERNOON_START_HOUR) MORNING else AFTERNOON
    }
}

/** Promoción enviada por el personal (se guarda en Firestore y llega como notificación). */
data class Promotion(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: Long,
    val sentBy: String? = null,
)

/** Borrador del editor de producto: los números llegan como texto para validarlos aquí. */
data class ProductDraft(
    val id: String? = null,
    val title: String,
    val description: String,
    val priceText: String,
    val stockText: String,
    val categoryId: String?,
    val imageUrl: String? = null,
    val isActive: Boolean = true,
    val isRewardEligible: Boolean = false,
    val seasonIds: List<String> = emptyList(),
)

enum class ProductField { TITLE, DESCRIPTION, PRICE, STOCK, CATEGORY }

enum class PromotionField { TITLE, BODY }

/** Motivo por el que un campo de formulario no es válido (la UI lo traduce a strings.xml). */
enum class FieldError { REQUIRED, TOO_LONG, NOT_A_NUMBER, NOT_POSITIVE, NEGATIVE, TOO_LARGE, DUPLICATE }

object StaffRules {
    const val LOW_STOCK_THRESHOLD = 5
    const val PRODUCT_TITLE_MAX = 40
    const val PRODUCT_DESCRIPTION_MAX = 160
    const val PRODUCT_PRICE_MAX = 10_000.0
    const val PRODUCT_STOCK_MAX = 9_999
    const val PROMOTION_TITLE_MAX = 40
    const val PROMOTION_BODY_MAX = 140
}

val OrderStatus.isFinal: Boolean
    get() = this == OrderStatus.DELIVERED || this == OrderStatus.CANCELLED

/** Siguiente estado en el flujo del personal, o null si el pedido ya terminó. */
fun Order.nextStaffStatus(): OrderStatus? = when (status) {
    OrderStatus.PENDING -> OrderStatus.BAKING
    OrderStatus.BAKING -> if (fulfillmentType == FulfillmentType.PICKUP) OrderStatus.READY else OrderStatus.ON_THE_WAY
    OrderStatus.READY, OrderStatus.ON_THE_WAY -> OrderStatus.DELIVERED
    OrderStatus.DELIVERED, OrderStatus.CANCELLED -> null
}

/** Un pedido a domicilio necesita foto de evidencia para pasar a entregado. */
fun Order.needsEvidenceToAdvance(): Boolean =
    fulfillmentType == FulfillmentType.DELIVERY && nextStaffStatus() == OrderStatus.DELIVERED

val Product.isLowStock: Boolean
    get() = stock <= StaffRules.LOW_STOCK_THRESHOLD

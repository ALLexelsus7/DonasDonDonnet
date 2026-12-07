package com.example.donasdondonnet.data.remote.dto

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

/*
 * DTOs de Firestore. Reglas:
 *  - Todas las propiedades tienen valor por defecto (Firestore necesita constructor vacío).
 *  - Los booleanos "isXxx" llevan @PropertyName para que Firestore NO los guarde como "xxx".
 *  - Las referencias entre documentos usan el UID de Firebase / id de documento (String),
 *    NO los Int autoincrementales de Room (esos solo tienen sentido en un dispositivo).
 *  - @DocumentId se rellena solo al leer; no se escribe como campo.
 */

data class CustomerProfileDto(val loyaltyPoints: Int = 0)
data class EmployeeProfileDto(val employeeCode: String = "", val hireDate: String = "", val monthlyFreeLimit: Int = 15)

data class UserDto(
  @DocumentId var uid: String = "",
  val name: String = "",
  val email: String = "",
  val phone: String? = null,
  val role: String = "CUSTOMER",
  @get:PropertyName("isActive") @set:PropertyName("isActive") var isActive: Boolean = true,
  val createdAt: Long = 0L,
  val customerProfile: CustomerProfileDto? = null,
  val employeeProfile: EmployeeProfileDto? = null
)

data class CategoryDto(@DocumentId var id: String = "", val name: String = "")

data class SeasonDto(@DocumentId var id: String = "", val name: String = "", val startDate: String = "", val endDate: String = "")

data class ProductDto(
  @DocumentId var id: String = "",
  val categoryId: String = "",
  val title: String = "",
  val description: String? = null,
  val price: Double = 0.0,
  val stock: Int = 0,
  val imageUrl: String? = null,
  @get:PropertyName("isActive") @set:PropertyName("isActive") var isActive: Boolean = true,
  @get:PropertyName("isRewardEligible") @set:PropertyName("isRewardEligible") var isRewardEligible: Boolean = true,
  val seasonIds: List<String> = emptyList() // reemplaza a product_seasons
)

data class LoyaltySettingsDto(val pointsPerCurrencyUnit: Double = 10.0, val pointsToRedeem: Int = 1800)

data class CouponDto(
  @DocumentId var id: String = "",
  val customerUid: String = "",
  val qrCode: String = "",
  val discountPercentage: Double = 0.0,
  val issuedAt: Long = 0L,
  val expirationDate: Long = 0L,
  val redeemedAt: Long? = null
)

data class OrderItemDto(val productId: String = "", val title: String = "", val quantity: Int = 0, val unitPrice: Double = 0.0)

data class OrderStatusDto(val status: String = "PENDING", val changedByUid: String? = null, val changedAt: Long = 0L)

/** orders + order_items + order_status_history en un solo documento (tiempo real barato para Cliente y Staff). */
data class OrderDto(
  @DocumentId var id: String = "",
  val userUid: String? = null,
  val couponId: String? = null,
  val fulfillmentType: String = "PICKUP",
  val businessDate: String = "",
  val orderNumber: Int = 0,
  val createdAt: Long = 0L,
  val status: String = "PENDING",
  val estimatedReadyAt: Long? = null,
  val preparedByUid: String? = null,
  val subtotal: Double = 0.0,
  val discountAmount: Double = 0.0,
  val totalAmount: Double = 0.0,
  val deliveryAddress: String? = null,
  val deliveryLat: Double? = null,
  val deliveryLng: Double? = null,
  val items: List<OrderItemDto> = emptyList(),
  val statusHistory: List<OrderStatusDto> = emptyList()
)

data class RewardRedemptionDto(
  @DocumentId var id: String = "",
  val customerUid: String = "",
  val productId: String = "",
  val pointsSpent: Int = 0,
  val redeemedAt: Long = 0L,
  val attendedByUid: String? = null
)

data class LoyaltyTransactionDto(
  @DocumentId var id: String = "",
  val customerUid: String = "",
  val orderId: String? = null,
  val redemptionId: String? = null,
  val points: Int = 0,
  val type: String = "EARNED",
  val createdAt: Long = 0L
)

data class EmployeeFreeClaimDto(
  @DocumentId var id: String = "",
  val employeeUid: String = "",
  val productId: String = "",
  val claimDate: String = "",
  val claimedAt: Long = 0L
)

/** Bloque 4: promoción enviada por el personal (colección "promotions"). */
data class PromotionDto(
  @DocumentId var id: String = "",
  val title: String = "",
  val body: String = "",
  val createdAt: Long = 0L,
  val sentByUid: String? = null
)

package com.example.donasdondonnet.domain.model

data class Coupon(
    val id: String,
    val customerId: String,
    val qrCode: String,
    val discountPercentage: Int,
    val issuedAt: Long,
    val expirationDate: Long,
    val redeemedAt: Long? = null,
) {
    val isRedeemed: Boolean
        get() = redeemedAt != null
}

data class LoyaltySettings(
    val id: String,
    val pointsPerCurrencyUnit: Double,
    val pointsToRedeem: Int,
)

data class RewardRedemption(
    val id: String,
    val customerId: String,
    val productId: String,
    val pointsSpent: Int,
    val redeemedAt: Long,
    val attendedBy: String? = null,
)

data class LoyaltyTransaction(
    val id: String,
    val customerId: String,
    val orderId: String? = null,
    val redemptionId: String? = null,
    val points: Int,
    val type: LoyaltyTransactionType,
    val createdAt: Long,
)

data class EmployeeFreeClaim(
    val id: String,
    val employeeId: String,
    val productId: String,
    val claimDate: String,
    val claimedAt: Long,
)

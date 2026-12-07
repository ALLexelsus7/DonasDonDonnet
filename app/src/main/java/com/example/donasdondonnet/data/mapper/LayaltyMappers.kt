package com.example.donasdondonnet.data.mapper

import com.example.donasdondonnet.data.local.entity.*
import com.example.donasdondonnet.data.remote.dto.*
import com.example.donasdondonnet.domain.model.Coupon
import com.example.donasdondonnet.domain.model.EmployeeFreeClaim
import com.example.donasdondonnet.domain.model.LoyaltySettings
import com.example.donasdondonnet.domain.model.LoyaltyTransaction
import com.example.donasdondonnet.domain.model.LoyaltyTransactionType
import com.example.donasdondonnet.domain.model.RewardRedemption
import kotlin.math.roundToInt

fun CouponEntity.toDomain(customerDomainId: String) = Coupon(
  id = firebaseId ?: "$LOCAL_ID_PREFIX$id", customerId = customerDomainId, qrCode = qrCode,
  discountPercentage = discountPercentage.roundToInt(), issuedAt = issuedAt,
  expirationDate = expirationDate, redeemedAt = redeemedAt
)

fun CouponEntity.toDto(customerUid: String) = CouponDto(
  id = firebaseId.orEmpty(), customerUid = customerUid, qrCode = qrCode,
  discountPercentage = discountPercentage, issuedAt = issuedAt,
  expirationDate = expirationDate, redeemedAt = redeemedAt
)

fun CouponDto.toEntity(localCustomerId: Int) = CouponEntity(
  customerId = localCustomerId, qrCode = qrCode, discountPercentage = discountPercentage,
  issuedAt = issuedAt, expirationDate = expirationDate, redeemedAt = redeemedAt,
  firebaseId = id, isSynced = true
)

fun LoyaltySettingsEntity.toDomain() = LoyaltySettings(id.toString(), pointsPerCurrencyUnit, pointsToRedeem)
fun LoyaltySettingsDto.toEntity() = LoyaltySettingsEntity(1, pointsPerCurrencyUnit, pointsToRedeem)

fun RewardRedemptionEntity.toDomain(customerDomainId: String, attendedByDomainId: String?) = RewardRedemption(
  id = firebaseId ?: "$LOCAL_ID_PREFIX$id", customerId = customerDomainId, productId = productId.toString(),
  pointsSpent = pointsSpent, redeemedAt = redeemedAt, attendedBy = attendedByDomainId
)

fun LoyaltyTransactionEntity.toDomain(customerDomainId: String, orderDomainId: String?) = LoyaltyTransaction(
  id = firebaseId ?: "$LOCAL_ID_PREFIX$id", customerId = customerDomainId, orderId = orderDomainId,
  redemptionId = redemptionId?.let { "$LOCAL_ID_PREFIX$it" }, points = points, type = type, createdAt = createdAt
)

fun EmployeeFreeClaimEntity.toDomain(employeeDomainId: String) = EmployeeFreeClaim(
  id = firebaseId ?: "$LOCAL_ID_PREFIX$id", employeeId = employeeDomainId,
  productId = productId.toString(), claimDate = claimDate, claimedAt = claimedAt
)

fun parseTransactionType(raw: String): LoyaltyTransactionType = when (raw) {
  "EARN" -> LoyaltyTransactionType.EARNED       // valores antiguos del diccionario
  "REDEEM" -> LoyaltyTransactionType.REDEEMED
  else -> runCatching { LoyaltyTransactionType.valueOf(raw) }.getOrDefault(LoyaltyTransactionType.ADJUSTMENT)
}

package com.example.donasdondonnet.data.repository.fake

import com.example.donasdondonnet.domain.model.Coupon
import com.example.donasdondonnet.domain.model.CustomerProfile
import com.example.donasdondonnet.domain.model.LoyaltySettings
import com.example.donasdondonnet.domain.model.LoyaltyTransaction
import com.example.donasdondonnet.domain.model.LoyaltyTransactionType
import com.example.donasdondonnet.domain.model.RewardRedemption
import com.example.donasdondonnet.domain.repository.LoyaltyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * TODO(Bloque 1): Replace with Room + Firestore LoyaltyRepositoryImpl in RepositoryModule.kt.
 */
class InMemoryLoyaltyRepository : LoyaltyRepository {

    private val now = System.currentTimeMillis()
    private val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L

    private val profiles = MutableStateFlow(
        mapOf(
            DEFAULT_DEMO_CUSTOMER_ID to CustomerProfile(
                userId = DEFAULT_DEMO_CUSTOMER_ID,
                loyaltyPoints = 5_200,
            ),
        ),
    )

    private val settings = MutableStateFlow(
        LoyaltySettings(
            id = "default",
            pointsPerCurrencyUnit = 10.0,
            pointsToRedeem = 1_500,
        ),
    )

    private val coupons = MutableStateFlow(
        listOf(
            Coupon(
                id = "cpn-welcome-1",
                customerId = DEFAULT_DEMO_CUSTOMER_ID,
                qrCode = "DONAS-BIENVENIDA-15",
                discountPercentage = 15,
                issuedAt = now - 5L * 86_400_000L,
                expirationDate = now + thirtyDaysMs,
            ),
            Coupon(
                id = "cpn-club-2",
                customerId = DEFAULT_DEMO_CUSTOMER_ID,
                qrCode = "DONCLUB-ORO-20",
                discountPercentage = 20,
                issuedAt = now - 2L * 86_400_000L,
                expirationDate = now + thirtyDaysMs,
            ),
            Coupon(
                id = "cpn-fresa-3",
                customerId = DEFAULT_DEMO_CUSTOMER_ID,
                qrCode = "PRIMAVERA-10",
                discountPercentage = 10,
                issuedAt = now - 86_400_000L,
                expirationDate = now + thirtyDaysMs,
            ),
        ),
    )

    private val transactions = MutableStateFlow(
        listOf(
            LoyaltyTransaction(
                id = "tx-1",
                customerId = DEFAULT_DEMO_CUSTOMER_ID,
                orderId = "DD-284",
                points = 900,
                type = LoyaltyTransactionType.EARNED,
                createdAt = now - 3_600_000L,
            ),
            LoyaltyTransaction(
                id = "tx-2",
                customerId = DEFAULT_DEMO_CUSTOMER_ID,
                orderId = "DD-270",
                points = 3_300,
                type = LoyaltyTransactionType.EARNED,
                createdAt = now - 3L * 86_400_000L,
            ),
        ),
    )

    override fun observeCustomerProfile(userId: String): Flow<CustomerProfile?> =
        profiles.map { map -> map[userId] ?: map[DEFAULT_DEMO_CUSTOMER_ID] }

    override fun observeLoyaltySettings(): Flow<LoyaltySettings?> = settings

    override fun observeCustomerCoupons(customerId: String): Flow<List<Coupon>> =
        coupons.map { list -> list.filter { it.customerId == customerId || customerId == DEFAULT_DEMO_CUSTOMER_ID } }

    override fun observeTransactions(customerId: String): Flow<List<LoyaltyTransaction>> =
        transactions.map { list ->
            list.filter { it.customerId == customerId || customerId == DEFAULT_DEMO_CUSTOMER_ID }
                .sortedByDescending { it.createdAt }
        }

    override suspend fun redeemReward(
        customerId: String,
        productId: String,
        pointsSpent: Int,
        attendedBy: String?,
    ): Result<RewardRedemption> {
        val current = profiles.value[customerId] ?: profiles.value[DEFAULT_DEMO_CUSTOMER_ID]
            ?: return Result.failure(IllegalStateException("Cliente no encontrado"))

        if (current.loyaltyPoints < pointsSpent) {
            return Result.failure(IllegalStateException("Puntos insuficientes"))
        }

        val timestamp = System.currentTimeMillis()
        val redemption = RewardRedemption(
            id = "red-${UUID.randomUUID().toString().take(8)}",
            customerId = current.userId,
            productId = productId,
            pointsSpent = pointsSpent,
            redeemedAt = timestamp,
            attendedBy = attendedBy,
        )

        profiles.update { map ->
            map + (current.userId to current.copy(loyaltyPoints = current.loyaltyPoints - pointsSpent))
        }

        transactions.update { list ->
            list + LoyaltyTransaction(
                id = "tx-${UUID.randomUUID().toString().take(8)}",
                customerId = current.userId,
                redemptionId = redemption.id,
                points = -pointsSpent,
                type = LoyaltyTransactionType.REDEEMED,
                createdAt = timestamp,
            )
        }

        return Result.success(redemption)
    }

    override suspend fun grantShakeSurpriseCoupon(customerId: String): Result<Coupon> {
        val current = profiles.value[customerId] ?: profiles.value[DEFAULT_DEMO_CUSTOMER_ID]
            ?: return Result.failure(IllegalStateException("Cliente no encontrado"))

        val timestamp = System.currentTimeMillis()
        val discountOptions = listOf(20, 25, 30, 50)
        val discount = discountOptions.random()
        val suffix = UUID.randomUUID().toString().take(5).uppercase()
        val newCoupon = Coupon(
            id = "cpn-shake-$suffix",
            customerId = current.userId,
            qrCode = "SHAKE-$discount-$suffix",
            discountPercentage = discount,
            issuedAt = timestamp,
            expirationDate = timestamp + thirtyDaysMs,
        )

        // Deduct 5,000 points threshold upon claiming the Shake to Surprise reward
        profiles.update { map ->
            val remaining = (current.loyaltyPoints - 5_000).coerceAtLeast(0)
            map + (current.userId to current.copy(loyaltyPoints = remaining))
        }

        coupons.update { list -> listOf(newCoupon) + list }

        transactions.update { list ->
            list + LoyaltyTransaction(
                id = "tx-${UUID.randomUUID().toString().take(8)}",
                customerId = current.userId,
                points = -5_000,
                type = LoyaltyTransactionType.SHAKE_BONUS,
                createdAt = timestamp,
            )
        }

        return Result.success(newCoupon)
    }

    companion object {
        const val DEFAULT_DEMO_CUSTOMER_ID = "demo-customer-1"
    }
}

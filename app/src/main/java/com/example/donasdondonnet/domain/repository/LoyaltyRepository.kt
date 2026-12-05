package com.example.donasdondonnet.domain.repository

import com.example.donasdondonnet.domain.model.Coupon
import com.example.donasdondonnet.domain.model.CustomerProfile
import com.example.donasdondonnet.domain.model.LoyaltySettings
import com.example.donasdondonnet.domain.model.LoyaltyTransaction
import com.example.donasdondonnet.domain.model.RewardRedemption
import kotlinx.coroutines.flow.Flow

interface LoyaltyRepository {
    fun observeCustomerProfile(userId: String): Flow<CustomerProfile?>
    fun observeLoyaltySettings(): Flow<LoyaltySettings?>
    fun observeCustomerCoupons(customerId: String): Flow<List<Coupon>>
    fun observeTransactions(customerId: String): Flow<List<LoyaltyTransaction>>
    suspend fun redeemReward(
        customerId: String,
        productId: String,
        pointsSpent: Int,
        attendedBy: String? = null,
    ): Result<RewardRedemption>
    suspend fun grantShakeSurpriseCoupon(customerId: String): Result<Coupon>
}

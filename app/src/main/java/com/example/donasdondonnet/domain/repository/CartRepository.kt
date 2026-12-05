package com.example.donasdondonnet.domain.repository

import com.example.donasdondonnet.domain.model.CartItem
import com.example.donasdondonnet.domain.model.Coupon
import kotlinx.coroutines.flow.Flow

interface CartRepository {
    fun observeCartItems(): Flow<List<CartItem>>
    fun observeAppliedCoupon(): Flow<Coupon?>
    suspend fun addProduct(productId: String, quantity: Int = 1): Result<Unit>
    suspend fun updateQuantity(productId: String, quantity: Int): Result<Unit>
    suspend fun removeProduct(productId: String): Result<Unit>
    suspend fun applyCouponByQr(customerId: String, qrCode: String): Result<Coupon>
    suspend fun clearCoupon()
    suspend fun clearCart()
}

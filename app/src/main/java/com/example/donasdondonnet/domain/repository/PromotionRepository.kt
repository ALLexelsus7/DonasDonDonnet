package com.example.donasdondonnet.domain.repository

import com.example.donasdondonnet.domain.model.Promotion
import kotlinx.coroutines.flow.Flow

interface PromotionRepository {
    /** Promociones enviadas, de la más reciente a la más antigua. */
    fun observePromotions(): Flow<List<Promotion>>

    suspend fun sendPromotion(title: String, body: String, sentByUserId: String?): Result<Promotion>
}

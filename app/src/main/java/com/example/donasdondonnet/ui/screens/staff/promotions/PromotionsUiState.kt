package com.example.donasdondonnet.ui.screens.staff.promotions

import com.example.donasdondonnet.domain.model.FieldError
import com.example.donasdondonnet.domain.model.Promotion
import com.example.donasdondonnet.domain.model.PromotionField
import com.example.donasdondonnet.ui.screens.staff.StaffMessage

data class PromotionsUiState(
    val title: String = "",
    val body: String = "",
    val errors: Map<PromotionField, FieldError> = emptyMap(),
    val isSending: Boolean = false,
    val isHistoryLoading: Boolean = true,
    val history: List<Promotion> = emptyList(),
)

sealed interface PromotionsEvent {
    data class ShowMessage(val message: StaffMessage) : PromotionsEvent
}

package com.example.donasdondonnet.ui.screens.staff.inventory

import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.FieldError
import com.example.donasdondonnet.domain.model.ProductField
import com.example.donasdondonnet.domain.model.Season
import com.example.donasdondonnet.ui.screens.staff.StaffMessage

data class ProductEditorUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val notFound: Boolean = false,
    val title: String = "",
    val description: String = "",
    val priceText: String = "",
    val stockText: String = "",
    val categoryId: String? = null,
    val imageUrl: String? = null,
    val isActive: Boolean = true,
    val isRewardEligible: Boolean = false,
    val seasonIds: Set<String> = emptySet(),
    val categories: List<Category> = emptyList(),
    val seasons: List<Season> = emptyList(),
    val errors: Map<ProductField, FieldError> = emptyMap(),
    val isSaving: Boolean = false,
    val isCameraOpen: Boolean = false,
)

sealed interface ProductEditorEvent {
    data object Saved : ProductEditorEvent
    data class ShowMessage(val message: StaffMessage) : ProductEditorEvent
}

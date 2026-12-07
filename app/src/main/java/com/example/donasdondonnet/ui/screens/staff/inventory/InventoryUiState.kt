package com.example.donasdondonnet.ui.screens.staff.inventory

import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.ui.screens.staff.StaffMessage

enum class InventoryFilter { ALL, LOW_STOCK, HIDDEN }

data class InventoryUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val selectedFilter: InventoryFilter = InventoryFilter.ALL,
    val selectedCategoryId: String? = null,
    val categories: List<Category> = emptyList(),
    /** Productos con búsqueda, filtro y categoría aplicados. */
    val products: List<Product> = emptyList(),
    val totalProducts: Int = 0,
    val counts: Map<InventoryFilter, Int> = emptyMap(),
    val updatingProductIds: Set<String> = emptySet(),
) {
    fun countOf(filter: InventoryFilter): Int = counts[filter] ?: 0

    fun categoryName(categoryId: String): String? = categories.firstOrNull { it.id == categoryId }?.name
}

sealed interface InventoryEvent {
    data class ShowMessage(val message: StaffMessage) : InventoryEvent
}

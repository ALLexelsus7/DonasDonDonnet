package com.example.donasdondonnet.ui.screens.customer.menu

import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.Season

data class MenuUiState(
    val searchQuery: String = "",
    val categories: List<Category> = emptyList(),
    val seasons: List<Season> = emptyList(),
    val selectedCategoryId: String? = null,
    val selectedSeasonId: String? = null,
    val filteredProducts: List<Product> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

sealed interface MenuEvent {
    data class ShowSnackbar(val message: String) : MenuEvent
    data object NavigateToCart : MenuEvent
}

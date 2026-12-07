package com.example.donasdondonnet.ui.screens.staff.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.StaffRules
import com.example.donasdondonnet.domain.model.isLowStock
import com.example.donasdondonnet.domain.repository.CatalogRepository
import com.example.donasdondonnet.ui.screens.staff.StaffMessage
import com.example.donasdondonnet.ui.screens.staff.toStaffMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class InventoryViewModel(
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(InventoryFilter.ALL)
    private val selectedCategoryId = MutableStateFlow<String?>(null)
    private val updatingIds = MutableStateFlow<Set<String>>(emptySet())

    private val _events = Channel<InventoryEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val catalog = combine(
        catalogRepository.observeProducts(),
        catalogRepository.observeCategories(),
    ) { products, categories -> products to categories }

    private val filters = combine(query, selectedFilter, selectedCategoryId) { q, f, c -> Triple(q, f, c) }

    val uiState: StateFlow<InventoryUiState> = combine(
        catalog,
        filters,
        updatingIds,
    ) { (products, categories), (q, filter, categoryId), updating ->
        buildState(products, categories, q, filter, categoryId, updating)
    }.catch { error ->
        _events.send(InventoryEvent.ShowMessage(error.toStaffMessage()))
        emit(InventoryUiState(isLoading = false))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InventoryUiState(),
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onFilterSelected(filter: InventoryFilter) {
        selectedFilter.value = filter
    }

    fun onCategorySelected(categoryId: String?) {
        selectedCategoryId.value = categoryId
    }

    fun onStockChange(product: Product, delta: Int) {
        val newStock = (product.stock + delta).coerceIn(0, StaffRules.PRODUCT_STOCK_MAX)
        if (newStock == product.stock) return
        runForProduct(product) {
            catalogRepository.updateStock(product.id, newStock)
                .onFailure { send(it.toStaffMessage()) }
        }
    }

    fun onVisibilityChange(product: Product, visible: Boolean) {
        if (product.isActive == visible) return
        runForProduct(product) {
            catalogRepository.upsertProduct(product.copy(isActive = visible))
                .onSuccess {
                    send(
                        StaffMessage.Res(
                            if (visible) R.string.inventory_product_visible_msg else R.string.inventory_product_hidden_msg,
                            listOf(product.title),
                        ),
                    )
                }
                .onFailure { send(it.toStaffMessage()) }
        }
    }

    private fun runForProduct(product: Product, block: suspend () -> Unit) {
        if (product.id in updatingIds.value) return
        updatingIds.update { it + product.id }
        viewModelScope.launch {
            try {
                block()
            } finally {
                updatingIds.update { it - product.id }
            }
        }
    }

    private suspend fun send(message: StaffMessage) {
        _events.send(InventoryEvent.ShowMessage(message))
    }

    private companion object {
        fun buildState(
            products: List<Product>,
            categories: List<Category>,
            query: String,
            filter: InventoryFilter,
            categoryId: String?,
            updating: Set<String>,
        ): InventoryUiState {
            val trimmed = query.trim()
            val searched = products.filter { product ->
                (categoryId == null || product.categoryId == categoryId) &&
                    (trimmed.isEmpty() || product.title.contains(trimmed, ignoreCase = true))
            }
            val counts = InventoryFilter.entries.associateWith { f -> searched.count { it.matches(f) } }
            return InventoryUiState(
                isLoading = false,
                query = query,
                selectedFilter = filter,
                selectedCategoryId = categoryId,
                categories = categories,
                products = searched
                    .filter { it.matches(filter) }
                    // Lo que necesita atención primero: stock bajo, luego por nombre.
                    .sortedWith(compareByDescending<Product> { it.isActive && it.isLowStock }.thenBy { it.title }),
                totalProducts = products.size,
                counts = counts,
                updatingProductIds = updating,
            )
        }

        fun Product.matches(filter: InventoryFilter): Boolean = when (filter) {
            InventoryFilter.ALL -> true
            InventoryFilter.LOW_STOCK -> isActive && isLowStock
            InventoryFilter.HIDDEN -> !isActive
        }
    }
}

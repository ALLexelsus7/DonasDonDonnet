package com.example.donasdondonnet.ui.screens.customer.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.Season
import com.example.donasdondonnet.domain.repository.CartRepository
import com.example.donasdondonnet.domain.repository.CatalogRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MenuViewModel(
    private val catalogRepository: CatalogRepository,
    private val cartRepository: CartRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MenuUiState())
    val uiState: StateFlow<MenuUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    private val _selectedSeasonId = MutableStateFlow<String?>(null)

    private val _events = Channel<MenuEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        observeMenu()
        syncCatalog()
    }

    private fun observeMenu() {
        viewModelScope.launch {
            combine(
                catalogRepository.observeProducts(),
                catalogRepository.observeCategories(),
                catalogRepository.observeSeasons(),
                _searchQuery,
                _selectedCategoryId,
                _selectedSeasonId,
            ) { args: Array<Any?> ->
                @Suppress("UNCHECKED_CAST")
                val products = args[0] as List<Product>
                @Suppress("UNCHECKED_CAST")
                val categories = args[1] as List<Category>
                @Suppress("UNCHECKED_CAST")
                val seasons = args[2] as List<Season>
                val query = args[3] as String
                val catId = args[4] as String?
                val seasonId = args[5] as String?

                val filtered = products.filter { product ->
                    val matchesQuery = query.isBlank() ||
                            product.title.contains(query, ignoreCase = true) ||
                            product.description.contains(query, ignoreCase = true)

                    val matchesCategory = catId == null || product.categoryId == catId

                    val matchesSeason = seasonId == null || product.seasonIds.contains(seasonId)

                    // Bloque 4: el personal puede ocultar productos del menú (isActive = false).
                    product.isActive && matchesQuery && matchesCategory && matchesSeason
                }

                MenuUiState(
                    searchQuery = query,
                    categories = categories,
                    seasons = seasons,
                    selectedCategoryId = catId,
                    selectedSeasonId = seasonId,
                    filteredProducts = filtered,
                    isLoading = false,
                )
            }.catch { exc ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = exc.localizedMessage ?: "Error al cargar menú",
                    )
                }
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    private fun syncCatalog() {
        viewModelScope.launch {
            catalogRepository.syncCatalog()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(categoryId: String?) {
        _selectedCategoryId.value = if (_selectedCategoryId.value == categoryId) null else categoryId
    }

    fun onSeasonSelected(seasonId: String?) {
        _selectedSeasonId.value = if (_selectedSeasonId.value == seasonId) null else seasonId
    }

    fun onAddProductToCart(product: Product, quantity: Int = 1) {
        viewModelScope.launch {
            val result = cartRepository.addProduct(product.id, quantity)
            result.onSuccess {
                _events.send(MenuEvent.ShowSnackbar("¡${product.title} agregada al carrito!"))
            }.onFailure { exc ->
                val errorMsg = exc.localizedMessage ?: "Error al agregar producto"
                _events.send(MenuEvent.ShowSnackbar(errorMsg))
            }
        }
    }
}

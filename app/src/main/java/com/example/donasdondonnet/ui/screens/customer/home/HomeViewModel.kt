package com.example.donasdondonnet.ui.screens.customer.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.StoreStory
import com.example.donasdondonnet.domain.repository.AuthRepository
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

class HomeViewModel(
    private val catalogRepository: CatalogRepository,
    private val authRepository: AuthRepository,
    private val cartRepository: CartRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        observeHomeData()
        syncCatalog()
    }

    private fun observeHomeData() {
        viewModelScope.launch {
            combine(
                authRepository.observeCurrentUser(),
                catalogRepository.observeStoreStories(),
                catalogRepository.observeSeasons(),
                catalogRepository.observeProducts(),
            ) { user, stories, seasons, products ->
                HomeUiState(
                    currentUser = user,
                    storeStories = stories,
                    activeSeasons = seasons,
                    popularProducts = products.filter { it.isActive }.take(6),
                    isLoading = false,
                )
            }.catch { exception ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = exception.localizedMessage ?: "Error al cargar inicio",
                    )
                }
            }.collect { newState ->
                _uiState.update { currentState ->
                    newState.copy(
                        selectedStory = currentState.selectedStory,
                    )
                }
            }
        }
    }

    private fun syncCatalog() {
        viewModelScope.launch {
            catalogRepository.syncCatalog()
        }
    }

    fun onStoryClick(story: StoreStory) {
        _uiState.update { it.copy(selectedStory = story) }
    }

    fun onCloseStoryPlayer() {
        _uiState.update { it.copy(selectedStory = null) }
    }

    fun onQuickAddProduct(product: Product) {
        viewModelScope.launch {
            val result = cartRepository.addProduct(product.id, 1)
            result.onSuccess {
                _events.send(HomeEvent.ShowSnackbar("¡${product.title} agregada al carrito!"))
            }.onFailure { exc ->
                val errorMsg = exc.localizedMessage ?: "Error al agregar al carrito"
                _events.send(HomeEvent.ShowSnackbar(errorMsg))
            }
        }
    }
}

package com.example.donasdondonnet.ui.screens.staff.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.core.camera.PhotoCaptureManager
import com.example.donasdondonnet.domain.model.ProductDraft
import com.example.donasdondonnet.domain.model.ProductField
import com.example.donasdondonnet.domain.repository.CatalogRepository
import com.example.donasdondonnet.domain.usecase.SaveProductUseCase
import com.example.donasdondonnet.domain.usecase.StaffRuleException
import com.example.donasdondonnet.ui.screens.staff.toStaffMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Alta y edición de producto. [productId] vacío = producto nuevo.
 * Las fotos tomadas y descartadas durante la edición se borran del teléfono.
 */
class ProductEditorViewModel(
    private val productId: String,
    private val catalogRepository: CatalogRepository,
    private val saveProduct: SaveProductUseCase,
    private val photoCaptureManager: PhotoCaptureManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductEditorUiState(isNew = productId.isBlank()))
    val uiState: StateFlow<ProductEditorUiState> = _uiState.asStateFlow()

    private val _events = Channel<ProductEditorEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** Fotos tomadas en esta sesión del editor (para limpiar las que no se usen). */
    private val sessionPhotos = mutableSetOf<String>()
    private var savedImageUrl: String? = null

    init {
        viewModelScope.launch {
            catalogRepository.observeCategories().collect { categories ->
                _uiState.update { state ->
                    state.copy(
                        categories = categories,
                        // Producto nuevo: preseleccionar la primera categoría.
                        categoryId = state.categoryId ?: if (state.isNew) categories.firstOrNull()?.id else null,
                    )
                }
            }
        }
        viewModelScope.launch {
            catalogRepository.observeSeasons().collect { seasons ->
                _uiState.update { it.copy(seasons = seasons) }
            }
        }
        viewModelScope.launch { loadProduct() }
    }

    private suspend fun loadProduct() {
        if (productId.isBlank()) {
            _uiState.update { it.copy(isLoading = false) }
            return
        }
        // observeProducts incluye las temporadas de cada producto.
        val product = runCatching { catalogRepository.observeProducts().first() }
            .getOrDefault(emptyList())
            .firstOrNull { it.id == productId }
        if (product == null) {
            _uiState.update { it.copy(isLoading = false, notFound = true) }
            return
        }
        savedImageUrl = product.imageUrl
        _uiState.update {
            it.copy(
                isLoading = false,
                title = product.title,
                description = product.description,
                priceText = formatPriceInput(product.price),
                stockText = product.stock.toString(),
                categoryId = product.categoryId,
                imageUrl = product.imageUrl,
                isActive = product.isActive,
                isRewardEligible = product.isRewardEligible,
                seasonIds = product.seasonIds.toSet(),
            )
        }
    }

    fun onTitleChange(value: String) = updateField(ProductField.TITLE) { copy(title = value) }

    fun onDescriptionChange(value: String) = updateField(ProductField.DESCRIPTION) { copy(description = value) }

    fun onPriceChange(value: String) = updateField(ProductField.PRICE) {
        copy(priceText = value.filter { it.isDigit() || it == '.' || it == ',' })
    }

    fun onStockChange(value: String) = updateField(ProductField.STOCK) { copy(stockText = value.filter { it.isDigit() }) }

    fun onCategorySelected(categoryId: String) = updateField(ProductField.CATEGORY) { copy(categoryId = categoryId) }

    fun onSeasonToggled(seasonId: String) {
        _uiState.update {
            it.copy(seasonIds = if (seasonId in it.seasonIds) it.seasonIds - seasonId else it.seasonIds + seasonId)
        }
    }

    fun onActiveChange(value: Boolean) {
        _uiState.update { it.copy(isActive = value) }
    }

    fun onRewardEligibleChange(value: Boolean) {
        _uiState.update { it.copy(isRewardEligible = value) }
    }

    fun onOpenCamera() {
        _uiState.update { it.copy(isCameraOpen = true) }
    }

    fun onDismissCamera() {
        _uiState.update { it.copy(isCameraOpen = false) }
    }

    fun onPhotoTaken(uri: String) {
        val previous = _uiState.value.imageUrl
        // Si reemplaza una foto que se tomó en esta misma sesión, la anterior ya no sirve.
        if (previous != null && previous in sessionPhotos) {
            photoCaptureManager.deletePhoto(previous)
            sessionPhotos.remove(previous)
        }
        sessionPhotos += uri
        _uiState.update { it.copy(imageUrl = uri, isCameraOpen = false) }
    }

    fun onSave() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading || state.notFound) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val draft = ProductDraft(
                id = productId.ifBlank { null },
                title = state.title,
                description = state.description,
                priceText = state.priceText,
                stockText = state.stockText,
                categoryId = state.categoryId,
                imageUrl = state.imageUrl,
                isActive = state.isActive,
                isRewardEligible = state.isRewardEligible,
                seasonIds = state.seasonIds.toList(),
            )
            saveProduct(draft)
                .onSuccess {
                    savedImageUrl = state.imageUrl
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(ProductEditorEvent.Saved)
                }
                .onFailure { error ->
                    val fieldErrors = (error as? StaffRuleException.InvalidProduct)?.errors.orEmpty()
                    _uiState.update { it.copy(isSaving = false, errors = fieldErrors) }
                    _events.send(ProductEditorEvent.ShowMessage(error.toStaffMessage()))
                }
        }
    }

    override fun onCleared() {
        // Borra las fotos que se tomaron pero no quedaron guardadas en el producto.
        sessionPhotos.filter { it != savedImageUrl }.forEach { photoCaptureManager.deletePhoto(it) }
        super.onCleared()
    }

    private inline fun updateField(field: ProductField, crossinline change: ProductEditorUiState.() -> ProductEditorUiState) {
        _uiState.update { it.change().copy(errors = it.errors - field) }
    }

    private companion object {
        fun formatPriceInput(price: Double): String =
            if (price % 1.0 == 0.0) price.toLong().toString() else String.format(java.util.Locale.US, "%.2f", price)
    }
}

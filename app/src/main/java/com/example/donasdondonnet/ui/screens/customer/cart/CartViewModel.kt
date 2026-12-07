package com.example.donasdondonnet.ui.screens.customer.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.core.location.AddressGeocoder
import com.example.donasdondonnet.core.location.AddressSuggestion
import com.example.donasdondonnet.core.media.OrderJinglePlayer
import com.example.donasdondonnet.domain.model.FulfillmentType
import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderItem
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.repository.AuthRepository
import com.example.donasdondonnet.domain.repository.CartRepository
import com.example.donasdondonnet.domain.repository.OrderRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

class CartViewModel(
    private val cartRepository: CartRepository,
    private val orderRepository: OrderRepository,
    private val authRepository: AuthRepository,
    private val orderJinglePlayer: OrderJinglePlayer,
    private val addressGeocoder: AddressGeocoder,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    private val _events = Channel<CartEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var addressSearchJob: Job? = null

    init {
        observeCart()
    }

    private fun observeCart() {
        viewModelScope.launch {
            combine(
                cartRepository.observeCartItems(),
                cartRepository.observeAppliedCoupon(),
                authRepository.observeCurrentUser(),
            ) { items, coupon, user ->
                val subtotal = items.sumOf { it.lineTotal }
                val discount = if (coupon != null) subtotal * (coupon.discountPercentage / 100.0) else 0.0
                val total = (subtotal - discount).coerceAtLeast(0.0)

                _uiState.value.copy(
                    currentUser = user,
                    cartItems = items,
                    appliedCoupon = coupon,
                    subtotal = subtotal,
                    discountAmount = discount,
                    totalAmount = total,
                    isLoading = false,
                )
            }.catch { exc ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = exc.localizedMessage ?: "Error al cargar carrito",
                    )
                }
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun onQuantityChanged(productId: String, newQuantity: Int) {
        viewModelScope.launch {
            if (newQuantity <= 0) {
                cartRepository.removeProduct(productId)
            } else {
                cartRepository.updateQuantity(productId, newQuantity)
            }
        }
    }

    fun onRemoveItem(productId: String) {
        viewModelScope.launch {
            cartRepository.removeProduct(productId)
        }
    }

    fun onManualCouponCodeChanged(code: String) {
        _uiState.update { it.copy(manualCouponCode = code) }
    }

    fun onApplyManualCoupon() {
        val code = _uiState.value.manualCouponCode.trim()
        if (code.isBlank()) return

        applyCoupon(code)
    }

    fun onQrScanned(qrCode: String) {
        onCloseQrScanner()
        applyCoupon(qrCode)
    }

    private fun applyCoupon(code: String) {
        val customerId = _uiState.value.currentUser?.id ?: "customer_default"
        viewModelScope.launch {
            val result = cartRepository.applyCouponByQr(customerId, code)
            result.onSuccess { coupon ->
                _uiState.update { it.copy(manualCouponCode = "") }
                _events.send(CartEvent.ShowSnackbar("¡Cupón del ${coupon.discountPercentage}% aplicado!"))
            }.onFailure { exc ->
                val errorMsg = exc.localizedMessage ?: "Cupón inválido o no disponible"
                _events.send(CartEvent.ShowSnackbar(errorMsg))
            }
        }
    }

    fun onClearCoupon() {
        viewModelScope.launch {
            cartRepository.clearCoupon()
            _events.send(CartEvent.ShowSnackbar("Cupón removido"))
        }
    }

    fun onOpenQrScanner() {
        _uiState.update { it.copy(isQrScannerOpen = true) }
    }

    fun onCloseQrScanner() {
        _uiState.update { it.copy(isQrScannerOpen = false) }
    }

    fun onFulfillmentTypeSelected(type: FulfillmentType) {
        if (type == FulfillmentType.PICKUP) {
            addressSearchJob?.cancel()
            _uiState.update {
                it.copy(
                    fulfillmentType = type,
                    addressSuggestions = emptyList(),
                    isSearchingAddress = false,
                    addressSearchError = null,
                    errorMessage = null,
                )
            }
        } else {
            _uiState.update { it.copy(fulfillmentType = type, errorMessage = null) }
        }
    }

    fun onDeliveryAddressChanged(address: String) {
        _uiState.update {
            it.copy(
                deliveryAddress = address,
                selectedDeliveryLocation = null,
                addressSearchError = null,
                errorMessage = null,
            )
        }
        scheduleAddressSearch(query = address, immediate = false)
    }

    fun onSearchAddress() {
        scheduleAddressSearch(query = _uiState.value.deliveryAddress, immediate = true)
    }

    fun onAddressSuggestionSelected(suggestion: AddressSuggestion) {
        addressSearchJob?.cancel()
        _uiState.update {
            it.copy(
                deliveryAddress = suggestion.displayName,
                selectedDeliveryLocation = suggestion.location,
                addressSuggestions = emptyList(),
                isSearchingAddress = false,
                addressSearchError = null,
                errorMessage = null,
            )
        }
    }

    private fun scheduleAddressSearch(query: String, immediate: Boolean) {
        addressSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 3) {
            _uiState.update {
                it.copy(
                    addressSuggestions = emptyList(),
                    isSearchingAddress = false,
                    addressSearchError = null,
                )
            }
            return
        }

        addressSearchJob = viewModelScope.launch {
            if (!immediate) {
                delay(550.milliseconds)
            }
            _uiState.update { it.copy(isSearchingAddress = true, addressSearchError = null) }
            val results = addressGeocoder.searchPlaces(trimmed, limit = 4)
            _uiState.update { state ->
                if (state.deliveryAddress.trim() != trimmed) {
                    state
                } else {
                    state.copy(
                        addressSuggestions = results,
                        isSearchingAddress = false,
                        addressSearchError = if (results.isEmpty() && immediate) {
                            "not_found"
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }

    fun onConfirmOrder() {
        val state = _uiState.value

        if (state.cartItems.isEmpty()) {
            viewModelScope.launch {
                _events.send(CartEvent.ShowSnackbar("El carrito está vacío"))
            }
            return
        }

        if (state.fulfillmentType == FulfillmentType.DELIVERY && state.deliveryAddress.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Ingresa tu dirección de entrega") }
            return
        }

        _uiState.update { it.copy(isSubmittingOrder = true, errorMessage = null, addressSearchError = null) }

        viewModelScope.launch {
            var resolvedAddress: String? = null
            var resolvedLat: Double? = null
            var resolvedLng: Double? = null

            if (state.fulfillmentType == FulfillmentType.DELIVERY) {
                val existingPoint = state.selectedDeliveryLocation
                if (existingPoint != null) {
                    resolvedAddress = state.deliveryAddress.trim()
                    resolvedLat = existingPoint.latitude
                    resolvedLng = existingPoint.longitude
                } else {
                    val geocoded = addressGeocoder.geocodeFirst(state.deliveryAddress.trim())
                    if (geocoded == null) {
                        _uiState.update {
                            it.copy(
                                isSubmittingOrder = false,
                                addressSearchError = "not_found",
                            )
                        }
                        return@launch
                    }
                    resolvedAddress = geocoded.displayName
                    resolvedLat = geocoded.location.latitude
                    resolvedLng = geocoded.location.longitude
                    _uiState.update {
                        it.copy(
                            deliveryAddress = geocoded.displayName,
                            selectedDeliveryLocation = geocoded.location,
                            addressSuggestions = emptyList(),
                        )
                    }
                }
            }

            val userId = state.currentUser?.id ?: "anonymous_user"
            val orderId = "DD-${(1000..9999).random()}"
            val businessDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

            val orderItems = state.cartItems.map { cartItem ->
                OrderItem(
                    id = UUID.randomUUID().toString(),
                    orderId = orderId,
                    productId = cartItem.product.id,
                    productTitle = cartItem.product.title,
                    quantity = cartItem.quantity,
                    unitPrice = cartItem.product.price,
                )
            }

            val newOrder = Order(
                id = orderId,
                userId = userId,
                couponId = state.appliedCoupon?.id,
                fulfillmentType = state.fulfillmentType,
                businessDate = businessDate,
                orderNumber = orderId,
                createdAt = System.currentTimeMillis(),
                status = OrderStatus.PENDING,
                subtotal = state.subtotal,
                discountAmount = state.discountAmount,
                totalAmount = state.totalAmount,
                deliveryAddress = resolvedAddress,
                deliveryLat = resolvedLat,
                deliveryLng = resolvedLng,
                items = orderItems,
            )

            val result = orderRepository.createOrder(newOrder)

            result.onSuccess { createdOrder ->
                orderJinglePlayer.playConfirmationJingle()
                cartRepository.clearCoupon()
                cartRepository.clearCart()
                _uiState.update {
                    it.copy(
                        isSubmittingOrder = false,
                        deliveryAddress = "",
                        selectedDeliveryLocation = null,
                        addressSuggestions = emptyList(),
                    )
                }
                _events.send(CartEvent.OrderSuccess(createdOrder.id))
            }.onFailure { exc ->
                val errorMsg = exc.localizedMessage ?: "Error al procesar el pedido"
                _uiState.update {
                    it.copy(
                        isSubmittingOrder = false,
                        errorMessage = errorMsg,
                    )
                }
                _events.send(CartEvent.ShowSnackbar(errorMsg))
            }
        }
    }
}

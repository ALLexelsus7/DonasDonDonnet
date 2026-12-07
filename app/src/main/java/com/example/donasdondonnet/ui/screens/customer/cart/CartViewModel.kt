package com.example.donasdondonnet.ui.screens.customer.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.core.media.OrderJinglePlayer
import com.example.donasdondonnet.domain.model.FulfillmentType
import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderItem
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.repository.AuthRepository
import com.example.donasdondonnet.domain.repository.CartRepository
import com.example.donasdondonnet.domain.repository.OrderRepository
import kotlinx.coroutines.channels.Channel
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

class CartViewModel(
    private val cartRepository: CartRepository,
    private val orderRepository: OrderRepository,
    private val authRepository: AuthRepository,
    private val orderJinglePlayer: OrderJinglePlayer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    private val _events = Channel<CartEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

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
        _uiState.update { it.copy(fulfillmentType = type) }
    }

    fun onDeliveryAddressChanged(address: String) {
        _uiState.update { it.copy(deliveryAddress = address) }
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

        _uiState.update { it.copy(isSubmittingOrder = true, errorMessage = null) }

        viewModelScope.launch {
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
                deliveryAddress = if (state.fulfillmentType == FulfillmentType.DELIVERY) state.deliveryAddress else null,
                items = orderItems,
            )

            val result = orderRepository.createOrder(newOrder)

            result.onSuccess { createdOrder ->
                orderJinglePlayer.playConfirmationJingle()
                cartRepository.clearCoupon()
                cartRepository.clearCart()
                _uiState.update { it.copy(isSubmittingOrder = false) }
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

package com.example.donasdondonnet.ui.screens.customer.cart

import com.example.donasdondonnet.core.location.AddressSuggestion
import com.example.donasdondonnet.core.location.LatLngPoint
import com.example.donasdondonnet.domain.model.CartItem
import com.example.donasdondonnet.domain.model.Coupon
import com.example.donasdondonnet.domain.model.FulfillmentType
import com.example.donasdondonnet.domain.model.User

data class CartUiState(
    val currentUser: User? = null,
    val cartItems: List<CartItem> = emptyList(),
    val appliedCoupon: Coupon? = null,
    val manualCouponCode: String = "",
    val fulfillmentType: FulfillmentType = FulfillmentType.PICKUP,
    val deliveryAddress: String = "",
    val selectedDeliveryLocation: LatLngPoint? = null,
    val addressSuggestions: List<AddressSuggestion> = emptyList(),
    val isSearchingAddress: Boolean = false,
    val addressSearchError: String? = null,
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val isQrScannerOpen: Boolean = false,
    val isLoading: Boolean = false,
    val isSubmittingOrder: Boolean = false,
    val errorMessage: String? = null,
)

sealed interface CartEvent {
    data class ShowSnackbar(val message: String) : CartEvent
    data class OrderSuccess(val orderId: String) : CartEvent
    data object NavigateToMenu : CartEvent
}

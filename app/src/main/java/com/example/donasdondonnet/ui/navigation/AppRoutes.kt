package com.example.donasdondonnet.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    // Auth graph
    @Serializable
    data object Login : AppRoute

    @Serializable
    data object Register : AppRoute

    @Serializable
    data object ForgotPassword : AppRoute

    // Customer graph
    @Serializable
    data object CustomerHome : AppRoute

    @Serializable
    data object CustomerMenu : AppRoute

    @Serializable
    data object CustomerCart : AppRoute

    @Serializable
    data object CustomerLoyalty : AppRoute

    @Serializable
    data class OrderTracking(val orderId: String) : AppRoute

    @Serializable
    data object CustomerProfile : AppRoute

    // Staff / Admin graph
    @Serializable
    data object StaffOrders : AppRoute

    @Serializable
    data object StaffInventory : AppRoute

    @Serializable
    data object StaffPromotions : AppRoute

    @Serializable
    data object StaffProfile : AppRoute

    /** Bloque 4: alta (productId = null) o edición de un producto del catálogo. */
    @Serializable
    data class StaffProductEditor(val productId: String? = null) : AppRoute
}

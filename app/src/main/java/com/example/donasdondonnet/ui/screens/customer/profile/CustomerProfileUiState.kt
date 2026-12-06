package com.example.donasdondonnet.ui.screens.customer.profile

import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.ThemeMode

data class CustomerProfileUiState(
    val themeMode: ThemeMode = ThemeMode.AUTO_LUX,
    val ambientLux: Float? = null,
    val isAmbientDark: Boolean = false,
    val isLightSensorAvailable: Boolean = true,
    val recentOrders: List<Order> = emptyList(),
)

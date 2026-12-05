package com.example.donasdondonnet.ui.screens.customer.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.core.sensors.AmbientLightObserver
import com.example.donasdondonnet.domain.model.ThemeMode
import com.example.donasdondonnet.domain.repository.OrderRepository
import com.example.donasdondonnet.domain.repository.PreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerProfileViewModel(
    private val preferencesRepository: PreferencesRepository,
    orderRepository: OrderRepository,
    ambientLightObserver: AmbientLightObserver,
) : ViewModel() {

    private val customerOrdersFlow = preferencesRepository.observeActiveUserId().flatMapLatest { userId ->
        orderRepository.observeCustomerOrders(userId ?: DEFAULT_CUSTOMER_ID)
    }

    val uiState: StateFlow<CustomerProfileUiState> = combine(
        preferencesRepository.observeThemeMode(),
        ambientLightObserver.observe(),
        customerOrdersFlow,
    ) { themeMode, lightState, orders ->
        CustomerProfileUiState(
            themeMode = themeMode,
            ambientLux = lightState.lux,
            isAmbientDark = lightState.isDark,
            isLightSensorAvailable = lightState.isSensorAvailable,
            recentOrders = orders,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CustomerProfileUiState(
            isLightSensorAvailable = ambientLightObserver.isAvailable,
        ),
    )

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    companion object {
        private const val DEFAULT_CUSTOMER_ID = "demo-customer-1"
    }
}

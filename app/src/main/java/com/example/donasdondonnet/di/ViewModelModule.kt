package com.example.donasdondonnet.di

import com.example.donasdondonnet.ui.screens.auth.ForgotPasswordViewModel
import com.example.donasdondonnet.ui.screens.auth.LoginViewModel
import com.example.donasdondonnet.ui.screens.auth.RegisterViewModel
import com.example.donasdondonnet.ui.screens.customer.cart.CartViewModel
import com.example.donasdondonnet.ui.screens.customer.home.HomeViewModel
import com.example.donasdondonnet.ui.screens.customer.loyalty.LoyaltyViewModel
import com.example.donasdondonnet.ui.screens.customer.menu.MenuViewModel
import com.example.donasdondonnet.ui.screens.customer.profile.CustomerProfileViewModel
import com.example.donasdondonnet.ui.screens.customer.tracking.OrderTrackingViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelModule = module {
    viewModelOf(::LoginViewModel)
    viewModelOf(::RegisterViewModel)
    viewModelOf(::ForgotPasswordViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::MenuViewModel)
    viewModelOf(::CartViewModel)
    viewModelOf(::LoyaltyViewModel)
    viewModelOf(::CustomerProfileViewModel)
    viewModel { params ->
        OrderTrackingViewModel(
            orderId = params.get(),
            orderRepository = get(),
            locationTracker = get(),
            geofenceManager = get(),
            streetRouteProvider = get(),
            addressGeocoder = get(),
            localNotificationManager = get(),
            pickupReminderScheduler = get(),
        )
    }
}

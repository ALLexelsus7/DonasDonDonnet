package com.example.donasdondonnet.di

import com.example.donasdondonnet.ui.screens.auth.ForgotPasswordViewModel
import com.example.donasdondonnet.ui.screens.auth.LoginViewModel
import com.example.donasdondonnet.ui.screens.auth.RegisterViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelModule = module {
    viewModelOf(::LoginViewModel)
    viewModelOf(::RegisterViewModel)
    viewModelOf(::ForgotPasswordViewModel)
}

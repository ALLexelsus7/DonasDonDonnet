package com.example.donasdondonnet.di

import com.example.donasdondonnet.domain.usecase.RedeemRewardUseCase
import com.example.donasdondonnet.domain.usecase.TriggerShakeSurpriseUseCase
import org.koin.dsl.module

val useCaseModule = module {
    factory { RedeemRewardUseCase(get()) }
    factory { TriggerShakeSurpriseUseCase(get()) }
}

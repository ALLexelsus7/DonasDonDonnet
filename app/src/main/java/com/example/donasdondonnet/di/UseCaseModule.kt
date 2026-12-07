package com.example.donasdondonnet.di

import com.example.donasdondonnet.domain.usecase.AdvanceOrderStatusUseCase
import com.example.donasdondonnet.domain.usecase.CancelOrderUseCase
import com.example.donasdondonnet.domain.usecase.ClaimEmployeeFreeProductUseCase
import com.example.donasdondonnet.domain.usecase.RedeemRewardUseCase
import com.example.donasdondonnet.domain.usecase.SaveProductUseCase
import com.example.donasdondonnet.domain.usecase.SendPromotionUseCase
import com.example.donasdondonnet.domain.usecase.TriggerShakeSurpriseUseCase
import org.koin.dsl.module

val useCaseModule = module {
    factory { RedeemRewardUseCase(get()) }
    factory { TriggerShakeSurpriseUseCase(get()) }

    // Bloque 4: Personal / Administrador
    factory { AdvanceOrderStatusUseCase(get()) }
    factory { CancelOrderUseCase(get()) }
    factory { SaveProductUseCase(get()) }
    factory { ClaimEmployeeFreeProductUseCase(get(), get()) }
    factory { SendPromotionUseCase(get()) }
}

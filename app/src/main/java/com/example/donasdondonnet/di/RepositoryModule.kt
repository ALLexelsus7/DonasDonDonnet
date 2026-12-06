package com.example.donasdondonnet.di

import com.example.donasdondonnet.data.repository.fake.InMemoryCatalogRepository
import com.example.donasdondonnet.data.repository.fake.InMemoryLoyaltyRepository
import com.example.donasdondonnet.data.repository.fake.InMemoryOrderRepository
import com.example.donasdondonnet.data.repository.fake.InMemoryPreferencesRepository
import com.example.donasdondonnet.domain.repository.CatalogRepository
import com.example.donasdondonnet.domain.repository.LoyaltyRepository
import com.example.donasdondonnet.domain.repository.OrderRepository
import com.example.donasdondonnet.domain.repository.PreferencesRepository
import org.koin.dsl.module

val repositoryModule = module {
    // TODO(Bloque 1): Replace these temporary in-memory implementations with Room + DataStore + Firebase repositories.
    single<CatalogRepository> { InMemoryCatalogRepository() }
    single<LoyaltyRepository> { InMemoryLoyaltyRepository() }
    single<OrderRepository> { InMemoryOrderRepository() }
    single<PreferencesRepository> { InMemoryPreferencesRepository() }
}

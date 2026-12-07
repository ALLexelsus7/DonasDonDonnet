package com.example.donasdondonnet.di

import com.example.donasdondonnet.data.repository.*
import com.example.donasdondonnet.data.repository.sync.SyncCoordinator
import com.example.donasdondonnet.data.repository.sync.SyncManager
import com.example.donasdondonnet.domain.repository.*
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val repositoryModule = module {
  // Infraestructura offline-first
  singleOf(::IdResolver)
  singleOf(::SyncManager)
  singleOf(::SyncCoordinator)

  // Implementaciones reales (Room + DataStore + Firebase). Ya no se usan los InMemory*.
  singleOf(::PreferencesRepositoryImpl) bind PreferencesRepository::class
  singleOf(::AuthRepositoryImpl) bind AuthRepository::class
  singleOf(::CatalogRepositoryImpl) bind CatalogRepository::class
  singleOf(::CartRepositoryImpl) bind CartRepository::class
  singleOf(::OrderRepositoryImpl) bind OrderRepository::class
  singleOf(::LoyaltyRepositoryImpl) bind LoyaltyRepository::class
  singleOf(::StaffRepositoryImpl) bind StaffRepository::class
  // Bloque 4: promociones del personal (Firestore)
  singleOf(::PromotionRepositoryImpl) bind PromotionRepository::class
}

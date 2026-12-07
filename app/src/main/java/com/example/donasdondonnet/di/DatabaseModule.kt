package com.example.donasdondonnet.di

import com.example.donasdondonnet.data.local.database.AppDatabase
import com.example.donasdondonnet.data.local.datastore.UserPreferencesDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
  single { AppDatabase.getInstance(androidContext()) }

  single { get<AppDatabase>().userDao() }
  single { get<AppDatabase>().catalogDao() }
  single { get<AppDatabase>().orderDao() }
  single { get<AppDatabase>().loyaltyDao() }
  single { get<AppDatabase>().couponDao() }
  single { get<AppDatabase>().employeeClaimDao() }
  single { get<AppDatabase>().cartDao() }

  single { UserPreferencesDataStore(androidContext()) }
}

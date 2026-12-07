package com.example.donasdondonnet.di

import com.example.donasdondonnet.data.remote.firebase.FirebaseAuthDataSource
import com.example.donasdondonnet.data.remote.firebase.FirestoreDataSource
import com.example.donasdondonnet.data.remote.firebase.FirestoreSeeder
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val firebaseModule = module {
  single { FirebaseAuth.getInstance() }
  single { FirebaseFirestore.getInstance() }
  single<FirebaseAnalytics> { FirebaseAnalytics.getInstance(androidContext()) }

  single { FirebaseAuthDataSource(get()) }
  single { FirestoreDataSource(get()) }
  single { FirestoreSeeder(get(), get()) }
}

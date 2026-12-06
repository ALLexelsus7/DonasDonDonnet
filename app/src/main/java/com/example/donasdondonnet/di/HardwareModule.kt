package com.example.donasdondonnet.di

import com.example.donasdondonnet.core.alarms.PickupReminderScheduler
import com.example.donasdondonnet.core.location.GeofenceManager
import com.example.donasdondonnet.core.location.LocationTracker
import com.example.donasdondonnet.core.notifications.LocalNotificationManager
import com.example.donasdondonnet.core.sensors.AmbientLightObserver
import com.example.donasdondonnet.core.sensors.ShakeDetector
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val hardwareModule = module {
    single { AmbientLightObserver(androidContext()) }
    single { ShakeDetector(androidContext()) }
    single { LocationTracker(androidContext()) }
    single { GeofenceManager() }
    single { LocalNotificationManager(androidContext()) }
    single { PickupReminderScheduler(androidContext()) }
    single { com.example.donasdondonnet.core.media.StoreStoriesPlayerManager(androidContext()) }
    single { com.example.donasdondonnet.core.media.OrderJinglePlayer(androidContext()) }
}

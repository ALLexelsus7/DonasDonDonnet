package com.example.donasdondonnet.di

import com.example.donasdondonnet.core.alarms.PickupReminderScheduler
import com.example.donasdondonnet.core.location.AddressGeocoder
import com.example.donasdondonnet.core.location.GeofenceManager
import com.example.donasdondonnet.core.location.LocationTracker
import com.example.donasdondonnet.core.location.NominatimAddressGeocoder
import com.example.donasdondonnet.core.location.OsrmRouteProvider
import com.example.donasdondonnet.core.location.StreetRouteProvider
import com.example.donasdondonnet.core.camera.PhotoCaptureManager
import com.example.donasdondonnet.core.notifications.LocalNotificationManager
import com.example.donasdondonnet.core.notifications.PromotionNotifier
import com.example.donasdondonnet.core.sensors.AmbientLightObserver
import com.example.donasdondonnet.core.sensors.ShakeDetector
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val hardwareModule = module {
    single { AmbientLightObserver(androidContext()) }
    single { ShakeDetector(androidContext()) }
    single { LocationTracker(androidContext()) }
    single { GeofenceManager() }
    single<StreetRouteProvider> { OsrmRouteProvider() }
    single<AddressGeocoder> { NominatimAddressGeocoder(androidContext()) }
    single { LocalNotificationManager(androidContext()) }
    single { PickupReminderScheduler(androidContext()) }
    single { com.example.donasdondonnet.core.media.StoreStoriesPlayerManager(androidContext()) }
    single { com.example.donasdondonnet.core.media.OrderJinglePlayer(androidContext()) }

    // Bloque 4: cámara (fotos de producto / evidencia) y promociones
    single { PhotoCaptureManager(androidContext()) }
    single { PromotionNotifier(get(), get(), get()) }
}

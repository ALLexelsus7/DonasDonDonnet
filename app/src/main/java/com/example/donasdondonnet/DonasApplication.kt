package com.example.donasdondonnet

import android.app.Application
import com.example.donasdondonnet.core.notifications.DonasFirebaseMessagingService
import com.example.donasdondonnet.core.notifications.NotificationChannels
import com.example.donasdondonnet.core.notifications.PromotionNotifier
import com.example.donasdondonnet.di.appModules
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.osmdroid.config.Configuration
import java.io.File

class DonasApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        configureOsmdroid()
        NotificationChannels.registerAll(this)
        startKoin {
            androidLogger()
            androidContext(this@DonasApplication)
            modules(appModules)
        }
        startPromotions()
    }

    /** Bloque 4: promociones del personal (Firestore) y push de FCM (tema "promociones"). */
    private fun startPromotions() {
        val promotionNotifier: PromotionNotifier by inject()
        promotionNotifier.start()
        DonasFirebaseMessagingService.subscribeToPromotions()
    }

    private fun configureOsmdroid() {
        val osmdroidConfig = Configuration.getInstance()
        osmdroidConfig.userAgentValue =
            "DonasDonDonnet/1.0 (Android; +https://github.com/ALLexelsus7/DonasDonDonnet)"
        val basePath = File(cacheDir, "osmdroid_osm")
        osmdroidConfig.osmdroidBasePath = basePath
        osmdroidConfig.osmdroidTileCache = File(basePath, "tiles")
    }
}

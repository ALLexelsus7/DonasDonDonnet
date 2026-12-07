package com.example.donasdondonnet.core.notifications

import android.util.Log
import com.example.donasdondonnet.R
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.koin.android.ext.android.inject

/**
 * Bloque 4: recibe promociones push de Firebase Cloud Messaging.
 *
 * Todos los dispositivos se suscriben al tema [PROMOTIONS_TOPIC]. Desde Firebase Console → Messaging se
 * envía una campaña a ese tema. Con la app en segundo plano Android muestra la notificación solo
 * (canal e ícono por defecto en el AndroidManifest); con la app abierta llega a [onMessageReceived].
 *
 * Enviar FCM desde el teléfono del personal requeriría un servidor (Cloud Functions / plan Blaze);
 * por eso las promociones del personal viajan por Firestore ([PromotionNotifier]).
 */
class DonasFirebaseMessagingService : FirebaseMessagingService() {

    private val notificationManager: LocalNotificationManager by inject()

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.promotions_default_title)
        val body = message.notification?.body ?: message.data["body"] ?: return
        val id = message.messageId ?: System.currentTimeMillis().toString()
        notificationManager.showPromotionNotification(id, title, body)
    }

    companion object {
        const val PROMOTIONS_TOPIC = "promociones"
        private const val TAG = "DonasFCM"

        fun subscribeToPromotions() {
            runCatching {
                FirebaseMessaging.getInstance().subscribeToTopic(PROMOTIONS_TOPIC)
                    .addOnFailureListener { Log.w(TAG, "No se pudo suscribir al tema: ${it.message}") }
            }.onFailure { Log.w(TAG, "FCM no disponible: ${it.message}") }
        }
    }
}

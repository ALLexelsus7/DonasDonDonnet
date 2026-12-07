package com.example.donasdondonnet.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.OrderStatus

class LocalNotificationManager(
    private val context: Context,
) {
    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showOrderStatusNotification(orderNumber: String, status: OrderStatus): Boolean {
        val message = when (status) {
            OrderStatus.PENDING -> context.getString(R.string.notification_order_pending, orderNumber)
            OrderStatus.BAKING -> context.getString(R.string.notification_order_baking, orderNumber)
            OrderStatus.READY -> context.getString(R.string.notification_order_ready, orderNumber)
            OrderStatus.ON_THE_WAY -> context.getString(R.string.notification_order_on_the_way, orderNumber)
            OrderStatus.DELIVERED -> context.getString(R.string.notification_order_delivered, orderNumber)
            OrderStatus.CANCELLED -> context.getString(R.string.notification_order_cancelled, orderNumber)
        }
        return notify(
            channelId = NotificationChannels.ORDER_STATUS_ID,
            notificationId = orderNumber.hashCode(),
            title = context.getString(R.string.notification_order_title, orderNumber),
            body = message,
        )
    }

    fun showPickupReminderNotification(orderNumber: String): Boolean {
        return notify(
            channelId = NotificationChannels.PICKUP_REMINDERS_ID,
            notificationId = ("pickup_$orderNumber").hashCode(),
            title = context.getString(R.string.notification_pickup_title),
            body = context.getString(R.string.notification_pickup_body, orderNumber),
        )
    }

    /** Bloque 4: promoción del día (enviada por el personal o por FCM desde la consola). */
    fun showPromotionNotification(promotionId: String, title: String, body: String): Boolean {
        return notify(
            channelId = NotificationChannels.PROMOTIONS_ID,
            notificationId = ("promo_$promotionId").hashCode(),
            title = title,
            body = body,
            priority = NotificationCompat.PRIORITY_DEFAULT,
        )
    }

    fun showProximityNotification(orderNumber: String): Boolean {
        return notify(
            channelId = NotificationChannels.ORDER_STATUS_ID,
            notificationId = ("geofence_$orderNumber").hashCode(),
            title = context.getString(R.string.notification_geofence_title),
            body = context.getString(R.string.notification_geofence_body, orderNumber),
        )
    }

    private fun notify(
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        priority: Int = NotificationCompat.PRIORITY_HIGH,
    ): Boolean {
        if (!hasNotificationPermission()) return false

        NotificationChannels.registerAll(context)

        val notification = NotificationCompat.Builder(context, channelId)
            // Ícono monocromo de dona: el de la app (a color) se veía como un círculo sólido.
            .setSmallIcon(R.drawable.ic_donut)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /** Al tocar la notificación se abre (o regresa a) la app. */
    private fun openAppIntent(): PendingIntent? {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            ?: return null
        return PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

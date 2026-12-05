package com.example.donasdondonnet.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.donasdondonnet.R

object NotificationChannels {
    const val ORDER_STATUS_ID = "donas_order_status"
    const val PICKUP_REMINDERS_ID = "donas_pickup_reminders"
    const val PROMOTIONS_ID = "donas_promotions"

    fun registerAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channels = listOf(
            NotificationChannel(
                ORDER_STATUS_ID,
                context.getString(R.string.notification_channel_order_status_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notification_channel_order_status_desc)
            },
            NotificationChannel(
                PICKUP_REMINDERS_ID,
                context.getString(R.string.notification_channel_pickup_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notification_channel_pickup_desc)
            },
            NotificationChannel(
                PROMOTIONS_ID,
                context.getString(R.string.notification_channel_promotions_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_promotions_desc)
            },
        )

        manager.createNotificationChannels(channels)
    }
}

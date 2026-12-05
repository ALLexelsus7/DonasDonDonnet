package com.example.donasdondonnet.core.alarms

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.donasdondonnet.core.notifications.LocalNotificationManager

class PickupReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val orderNumber = inputData.getString(KEY_ORDER_NUMBER) ?: return Result.failure()
        val notificationManager = LocalNotificationManager(applicationContext)
        notificationManager.showPickupReminderNotification(orderNumber)
        return Result.success()
    }

    companion object {
        const val KEY_ORDER_NUMBER = "order_number"
    }
}

package com.example.donasdondonnet.core.alarms

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class PickupReminderScheduler(
    context: Context,
) {
    private val workManager = WorkManager.getInstance(context)

    fun schedulePickupReminder(
        orderId: String,
        orderNumber: String,
        delaySeconds: Long,
    ) {
        val safeDelay = delaySeconds.coerceAtLeast(1L)
        val request = OneTimeWorkRequestBuilder<PickupReminderWorker>()
            .setInitialDelay(safeDelay, TimeUnit.SECONDS)
            .setInputData(workDataOf(PickupReminderWorker.KEY_ORDER_NUMBER to orderNumber))
            .addTag(uniqueWorkName(orderId))
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(orderId),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelPickupReminder(orderId: String) {
        workManager.cancelUniqueWork(uniqueWorkName(orderId))
    }

    private fun uniqueWorkName(orderId: String): String = "pickup_reminder_$orderId"
}

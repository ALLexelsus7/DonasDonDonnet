package com.example.donasdondonnet.ui.screens.customer.tracking

import com.example.donasdondonnet.core.location.LatLngPoint
import com.example.donasdondonnet.core.location.RoutePolylineHelper
import com.example.donasdondonnet.core.location.RouteSummary
import com.example.donasdondonnet.domain.model.FulfillmentType
import com.example.donasdondonnet.domain.model.OrderStatus

enum class TimelineStepType {
    PENDING,
    BAKING,
    ON_THE_WAY,
    DELIVERED,
}

data class OrderTimelineStepUi(
    val type: TimelineStepType,
    val isCompleted: Boolean,
    val isCurrent: Boolean,
    val formattedTime: String? = null,
)

data class OrderTrackingUiState(
    val orderId: String = "DD-284",
    val orderNumber: String = "#DD-284",
    val fulfillmentType: FulfillmentType = FulfillmentType.DELIVERY,
    val status: OrderStatus = OrderStatus.ON_THE_WAY,
    val deliveryAddress: String = "",
    val routeSummary: RouteSummary = RoutePolylineHelper.buildRouteSummary(
        destination = RoutePolylineHelper.DEFAULT_CUSTOMER_DESTINATION,
        status = OrderStatus.ON_THE_WAY,
    ),
    val userLocation: LatLngPoint? = null,
    val hasLocationPermission: Boolean = false,
    val isCourierNearby: Boolean = false,
    val isReminderScheduled: Boolean = false,
    val isSimulatingRoute: Boolean = false,
    val timelineSteps: List<OrderTimelineStepUi> = defaultTimeline(OrderStatus.ON_THE_WAY),
)

sealed interface OrderTrackingEvent {
    data object ReminderScheduled : OrderTrackingEvent
    data object StatusNotificationSent : OrderTrackingEvent
    data object NotificationPermissionMissing : OrderTrackingEvent
    data object HelpRequested : OrderTrackingEvent
    data object ExternalMapsUnavailable : OrderTrackingEvent
}

fun defaultTimeline(
    status: OrderStatus,
    timeByStatus: Map<OrderStatus, String> = emptyMap(),
): List<OrderTimelineStepUi> {
    val activeRank = when (status) {
        OrderStatus.PENDING -> 0
        OrderStatus.BAKING -> 1
        OrderStatus.READY, OrderStatus.ON_THE_WAY -> 2
        OrderStatus.DELIVERED -> 3
        OrderStatus.CANCELLED -> -1
    }
    val orderedSteps = listOf(
        TimelineStepType.PENDING to timeByStatus[OrderStatus.PENDING],
        TimelineStepType.BAKING to timeByStatus[OrderStatus.BAKING],
        TimelineStepType.ON_THE_WAY to (timeByStatus[OrderStatus.ON_THE_WAY] ?: timeByStatus[OrderStatus.READY]),
        TimelineStepType.DELIVERED to timeByStatus[OrderStatus.DELIVERED],
    )
    return orderedSteps.mapIndexed { index, (stepType, timestamp) ->
        OrderTimelineStepUi(
            type = stepType,
            isCompleted = activeRank >= index && activeRank >= 0,
            isCurrent = activeRank == index,
            formattedTime = timestamp,
        )
    }
}

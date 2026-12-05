package com.example.donasdondonnet.ui.screens.customer.tracking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.core.alarms.PickupReminderScheduler
import com.example.donasdondonnet.core.location.GeofenceManager
import com.example.donasdondonnet.core.location.LatLngPoint
import com.example.donasdondonnet.core.location.LocationTracker
import com.example.donasdondonnet.core.location.RoutePolylineHelper
import com.example.donasdondonnet.core.notifications.LocalNotificationManager
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.repository.OrderRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class OrderTrackingViewModel(
    private val orderId: String,
    private val orderRepository: OrderRepository,
    private val locationTracker: LocationTracker,
    private val geofenceManager: GeofenceManager,
    private val localNotificationManager: LocalNotificationManager,
    private val pickupReminderScheduler: PickupReminderScheduler,
) : ViewModel() {

    private val locationPermissionGranted = MutableStateFlow(locationTracker.hasLocationPermission())
    private val reminderScheduled = MutableStateFlow(false)
    private var proximityNotified = false

    private val _events = MutableSharedFlow<OrderTrackingEvent>()
    val events: SharedFlow<OrderTrackingEvent> = _events.asSharedFlow()

    private val userLocationFlow = locationPermissionGranted.flatMapLatest { granted ->
        if (granted) locationTracker.observeLocation() else flowOf(null)
    }

    val uiState: StateFlow<OrderTrackingUiState> = combine(
        orderRepository.observeOrderById(orderId),
        orderRepository.observeOrderStatusHistory(orderId),
        userLocationFlow,
        locationPermissionGranted,
        reminderScheduled,
    ) { order, history, userLocation, hasPermission, isReminderSet ->
        val status = order?.status ?: OrderStatus.ON_THE_WAY
        val orderNumber = order?.orderNumber ?: "#$orderId"
        val destination = if (order?.deliveryLat != null && order.deliveryLng != null) {
            LatLngPoint(order.deliveryLat, order.deliveryLng)
        } else {
            userLocation ?: RoutePolylineHelper.DEFAULT_CUSTOMER_DESTINATION
        }

        val routeSummary = RoutePolylineHelper.buildRouteSummary(
            destination = destination,
            status = status,
        )

        val proximityTarget = userLocation ?: destination
        val isNearby = geofenceManager.isWithinGeofence(
            currentLocation = routeSummary.courierLocation,
            targetCenter = proximityTarget,
        )
        if (isNearby && !proximityNotified && status == OrderStatus.ON_THE_WAY) {
            proximityNotified = true
            localNotificationManager.showProximityNotification(orderNumber)
        }

        val timeFormatter = SimpleDateFormat("HH:mm", Locale.forLanguageTag("es-MX"))
        val timeByStatus = history.associate { entry ->
            entry.status to timeFormatter.format(Date(entry.changedAt))
        }

        OrderTrackingUiState(
            orderId = order?.id ?: orderId,
            orderNumber = orderNumber,
            status = status,
            deliveryAddress = order?.deliveryAddress.orEmpty(),
            routeSummary = routeSummary,
            userLocation = userLocation,
            hasLocationPermission = hasPermission,
            isCourierNearby = isNearby,
            isReminderScheduled = isReminderSet,
            timelineSteps = defaultTimeline(status = status, timeByStatus = timeByStatus),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OrderTrackingUiState(
            orderId = orderId,
            orderNumber = "#$orderId",
            hasLocationPermission = locationTracker.hasLocationPermission(),
        ),
    )

    fun onLocationPermissionResult(granted: Boolean) {
        locationPermissionGranted.value = granted || locationTracker.hasLocationPermission()
    }

    fun onSchedulePickupReminder() {
        viewModelScope.launch {
            if (!localNotificationManager.hasNotificationPermission()) {
                _events.emit(OrderTrackingEvent.NotificationPermissionMissing)
                return@launch
            }
            val current = uiState.value
            pickupReminderScheduler.schedulePickupReminder(
                orderId = current.orderId,
                orderNumber = current.orderNumber,
                delaySeconds = 10L,
            )
            reminderScheduled.value = true
            _events.emit(OrderTrackingEvent.ReminderScheduled)
        }
    }

    fun onAdvanceAndNotifyStatus() {
        viewModelScope.launch {
            if (!localNotificationManager.hasNotificationPermission()) {
                _events.emit(OrderTrackingEvent.NotificationPermissionMissing)
                return@launch
            }
            val current = uiState.value
            val nextStatus = when (current.status) {
                OrderStatus.PENDING -> OrderStatus.BAKING
                OrderStatus.BAKING -> OrderStatus.ON_THE_WAY
                OrderStatus.READY, OrderStatus.ON_THE_WAY -> OrderStatus.DELIVERED
                OrderStatus.DELIVERED, OrderStatus.CANCELLED -> OrderStatus.BAKING
            }
            orderRepository.updateOrderStatus(
                orderId = current.orderId,
                newStatus = nextStatus,
                changedByUserId = "demo-staff-1",
            )
            val sent = localNotificationManager.showOrderStatusNotification(
                orderNumber = current.orderNumber,
                status = nextStatus,
            )
            if (sent) {
                _events.emit(OrderTrackingEvent.StatusNotificationSent)
            } else {
                _events.emit(OrderTrackingEvent.NotificationPermissionMissing)
            }
        }
    }

    fun onHelpClick() {
        viewModelScope.launch {
            _events.emit(OrderTrackingEvent.HelpRequested)
        }
    }
}

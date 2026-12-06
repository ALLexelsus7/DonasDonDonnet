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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
import kotlin.time.Duration.Companion.milliseconds

private data class TrackingControlsState(
    val userLocation: LatLngPoint?,
    val hasPermission: Boolean,
    val isReminderSet: Boolean,
    val simulatedProgress: Double?,
    val isSimulating: Boolean,
)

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
    private val simulatedProgress = MutableStateFlow<Double?>(null)
    private val isSimulatingRoute = MutableStateFlow(false)
    private var simulationJob: Job? = null
    private var proximityNotified = false

    private val _events = MutableSharedFlow<OrderTrackingEvent>()
    val events: SharedFlow<OrderTrackingEvent> = _events.asSharedFlow()

    private val userLocationFlow = locationPermissionGranted.flatMapLatest { granted ->
        if (granted) locationTracker.observeLocation() else flowOf(null)
    }

    private val controlsFlow = combine(
        userLocationFlow,
        locationPermissionGranted,
        reminderScheduled,
        simulatedProgress,
        isSimulatingRoute,
    ) { userLocation, hasPermission, isReminderSet, simProgress, isSimulating ->
        TrackingControlsState(
            userLocation = userLocation,
            hasPermission = hasPermission,
            isReminderSet = isReminderSet,
            simulatedProgress = simProgress,
            isSimulating = isSimulating,
        )
    }

    val uiState: StateFlow<OrderTrackingUiState> = combine(
        orderRepository.observeOrderById(orderId),
        orderRepository.observeOrderStatusHistory(orderId),
        controlsFlow,
    ) { order, history, controls ->
        val status = order?.status ?: OrderStatus.ON_THE_WAY
        val orderNumber = order?.orderNumber ?: "#$orderId"
        val destination = if (order?.deliveryLat != null && order.deliveryLng != null) {
            LatLngPoint(order.deliveryLat, order.deliveryLng)
        } else {
            controls.userLocation ?: RoutePolylineHelper.DEFAULT_CUSTOMER_DESTINATION
        }

        val routeSummary = RoutePolylineHelper.buildRouteSummary(
            destination = destination,
            status = status,
            progressOverride = controls.simulatedProgress,
        )

        val proximityTarget = controls.userLocation ?: destination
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
            userLocation = controls.userLocation,
            hasLocationPermission = controls.hasPermission,
            isCourierNearby = isNearby,
            isReminderScheduled = controls.isReminderSet,
            isSimulatingRoute = controls.isSimulating,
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

    fun onToggleRouteSimulation() {
        if (isSimulatingRoute.value) {
            stopSimulation(clearProgress = false)
            return
        }

        simulationJob?.cancel()
        simulationJob = viewModelScope.launch {
            val current = uiState.value
            if (current.status != OrderStatus.ON_THE_WAY) {
                proximityNotified = false
                orderRepository.updateOrderStatus(
                    orderId = current.orderId,
                    newStatus = OrderStatus.ON_THE_WAY,
                    changedByUserId = "demo-courier-sim",
                )
            }

            isSimulatingRoute.value = true
            val startProgress = (simulatedProgress.value ?: 0.12).let { value ->
                if (value >= 0.98) 0.12 else value
            }
            val totalSteps = 18
            val startStep = (startProgress * totalSteps).toInt().coerceIn(0, totalSteps - 1)

            for (step in startStep..totalSteps) {
                simulatedProgress.value = step.toDouble() / totalSteps.toDouble()
                if (step < totalSteps) {
                    delay(550.milliseconds)
                }
            }

            orderRepository.updateOrderStatus(
                orderId = current.orderId,
                newStatus = OrderStatus.DELIVERED,
                changedByUserId = "demo-courier-sim",
            )
            localNotificationManager.showOrderStatusNotification(
                orderNumber = current.orderNumber,
                status = OrderStatus.DELIVERED,
            )
            isSimulatingRoute.value = false
            simulatedProgress.value = null
        }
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
        stopSimulation(clearProgress = true)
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
            if (nextStatus != OrderStatus.ON_THE_WAY) {
                proximityNotified = false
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

    fun onExternalMapsUnavailable() {
        viewModelScope.launch {
            _events.emit(OrderTrackingEvent.ExternalMapsUnavailable)
        }
    }

    private fun stopSimulation(clearProgress: Boolean) {
        simulationJob?.cancel()
        simulationJob = null
        isSimulatingRoute.value = false
        if (clearProgress) {
            simulatedProgress.value = null
        }
    }

    override fun onCleared() {
        stopSimulation(clearProgress = false)
        super.onCleared()
    }
}

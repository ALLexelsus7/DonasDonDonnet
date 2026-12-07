package com.example.donasdondonnet.ui.screens.customer.tracking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.core.alarms.PickupReminderScheduler
import com.example.donasdondonnet.core.location.AddressGeocoder
import com.example.donasdondonnet.core.location.GeofenceManager
import com.example.donasdondonnet.core.location.LatLngPoint
import com.example.donasdondonnet.core.location.LocationTracker
import com.example.donasdondonnet.core.location.OsrmRouteProvider
import com.example.donasdondonnet.core.location.RoutePolylineHelper
import com.example.donasdondonnet.core.location.StreetRouteProvider
import com.example.donasdondonnet.core.location.StreetRouteResult
import com.example.donasdondonnet.core.notifications.LocalNotificationManager
import com.example.donasdondonnet.domain.model.FulfillmentType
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
    private val streetRouteProvider: StreetRouteProvider,
    private val addressGeocoder: AddressGeocoder,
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

    private val orderFlow = orderRepository.observeOrderById(orderId)

    private val userLocationFlow = locationPermissionGranted.flatMapLatest { granted ->
        if (granted) locationTracker.observeLocation() else flowOf(null)
    }

    /**
     * Geocodes free-text delivery addresses for orders that do not yet carry stored coordinates.
     */
    private val geocodedOrderAddressFlow = orderFlow
        .map { order ->
            if (order != null &&
                order.fulfillmentType == FulfillmentType.DELIVERY &&
                (order.deliveryLat == null || order.deliveryLng == null) &&
                !order.deliveryAddress.isNullOrBlank()
            ) {
                order.deliveryAddress.trim()
            } else {
                null
            }
        }
        .distinctUntilChanged()
        .flatMapLatest { address ->
            if (address == null) {
                flowOf<LatLngPoint?>(null)
            } else {
                flow {
                    emit(null)
                    emit(addressGeocoder.geocodeFirst(address)?.location)
                }
            }
        }

    private val resolvedDestinationFlow = combine(
        orderFlow,
        userLocationFlow,
        geocodedOrderAddressFlow,
    ) { order, userLocation, geocodedLocation ->
        val fulfillmentType = order?.fulfillmentType ?: FulfillmentType.DELIVERY
        if (fulfillmentType == FulfillmentType.PICKUP) {
            null
        } else if (order?.deliveryLat != null && order.deliveryLng != null) {
            LatLngPoint(order.deliveryLat, order.deliveryLng)
        } else {
            geocodedLocation ?: userLocation ?: RoutePolylineHelper.DEFAULT_CUSTOMER_DESTINATION
        }
    }.distinctUntilChanged { old, new ->
        when {
            old == null && new == null -> true
            old == null || new == null -> false
            else -> OsrmRouteProvider.cacheKey(RoutePolylineHelper.DEFAULT_BRANCH_LOCATION, old) ==
                OsrmRouteProvider.cacheKey(RoutePolylineHelper.DEFAULT_BRANCH_LOCATION, new)
        }
    }

    private val streetRouteFlow = resolvedDestinationFlow.flatMapLatest { destination ->
        if (destination == null) {
            flowOf<StreetRouteResult?>(null)
        } else {
            flow {
                val origin = RoutePolylineHelper.DEFAULT_BRANCH_LOCATION
                val cached = streetRouteProvider.getCachedRoute(origin, destination)
                emit(cached)
                if (cached == null) {
                    val fetched = streetRouteProvider.getDrivingRoute(origin, destination)
                    if (fetched != null) {
                        emit(fetched)
                    }
                }
            }
        }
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
        orderFlow,
        orderRepository.observeOrderStatusHistory(orderId),
        controlsFlow,
        resolvedDestinationFlow,
        streetRouteFlow,
    ) { order, history, controls, resolvedDestination, streetRoute ->
        val fulfillmentType = order?.fulfillmentType ?: FulfillmentType.DELIVERY
        val status = order?.status ?: OrderStatus.ON_THE_WAY
        val orderNumber = order?.orderNumber ?: "#$orderId"
        val destination = resolvedDestination ?: RoutePolylineHelper.DEFAULT_CUSTOMER_DESTINATION

        val routeSummary = RoutePolylineHelper.buildRouteSummary(
            destination = destination,
            status = status,
            progressOverride = if (fulfillmentType == FulfillmentType.DELIVERY) controls.simulatedProgress else null,
            streetRoute = streetRoute,
        )

        val isNearby = if (fulfillmentType == FulfillmentType.DELIVERY) {
            val proximityTarget = controls.userLocation ?: destination
            geofenceManager.isWithinGeofence(
                currentLocation = routeSummary.courierLocation,
                targetCenter = proximityTarget,
            )
        } else {
            false
        }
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
            fulfillmentType = fulfillmentType,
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
        if (uiState.value.fulfillmentType != FulfillmentType.DELIVERY) return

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
            val startProgress = (simulatedProgress.value ?: 0.08).let { value ->
                if (value >= 0.98) 0.08 else value
            }
            val totalSteps = 30
            val startStep = (startProgress * totalSteps).toInt().coerceIn(0, totalSteps - 1)

            for (step in startStep..totalSteps) {
                simulatedProgress.value = step.toDouble() / totalSteps.toDouble()
                if (step < totalSteps) {
                    delay(400.milliseconds)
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
            val isPickup = current.fulfillmentType == FulfillmentType.PICKUP
            val nextStatus = when (current.status) {
                OrderStatus.PENDING -> OrderStatus.BAKING
                OrderStatus.BAKING -> if (isPickup) OrderStatus.READY else OrderStatus.ON_THE_WAY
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

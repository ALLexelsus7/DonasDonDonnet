package com.example.donasdondonnet.ui.screens.staff.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.StaffShift
import com.example.donasdondonnet.domain.model.needsEvidenceToAdvance
import com.example.donasdondonnet.domain.repository.OrderRepository
import com.example.donasdondonnet.domain.repository.PreferencesRepository
import com.example.donasdondonnet.domain.usecase.AdvanceOrderStatusUseCase
import com.example.donasdondonnet.domain.usecase.CancelOrderUseCase
import com.example.donasdondonnet.ui.screens.staff.StaffMessage
import com.example.donasdondonnet.ui.screens.staff.formatLongDay
import com.example.donasdondonnet.ui.screens.staff.labelRes
import com.example.donasdondonnet.ui.screens.staff.toStaffMessage
import com.example.donasdondonnet.ui.screens.staff.todayIso
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class StaffOrdersViewModel(
    orderRepository: OrderRepository,
    preferencesRepository: PreferencesRepository,
    private val advanceOrderStatus: AdvanceOrderStatusUseCase,
    private val cancelOrder: CancelOrderUseCase,
) : ViewModel() {

    private val businessDate = MutableStateFlow(todayIso())
    private val selectedShift = MutableStateFlow(StaffShift.fromHour(currentHour()))
    private val selectedFilter = MutableStateFlow(StaffOrderFilter.ALL)
    private val processingIds = MutableStateFlow<Set<String>>(emptySet())
    private val pendingCancel = MutableStateFlow<Order?>(null)
    private val awaitingEvidence = MutableStateFlow<Order?>(null)

    private val staffUserId: StateFlow<String?> = preferencesRepository.observeActiveUserId()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _events = Channel<StaffOrdersEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val dayOrders = businessDate.flatMapLatest { date -> orderRepository.observeOrdersByBusinessDate(date) }

    private val dialogs = combine(processingIds, pendingCancel, awaitingEvidence) { processing, cancel, evidence ->
        Triple(processing, cancel, evidence)
    }

    val uiState: StateFlow<StaffOrdersUiState> = combine(
        dayOrders,
        selectedShift,
        selectedFilter,
        dialogs,
    ) { orders, shift, filter, (processing, cancel, evidence) ->
        val shiftOrders = orders.filter { StaffShift.fromHour(hourOf(it.createdAt)) == shift }
        StaffOrdersUiState(
            isLoading = false,
            dayLabel = formatLongDay(System.currentTimeMillis()),
            selectedShift = shift,
            selectedFilter = filter,
            counts = StaffOrderFilter.entries.associateWith { f -> shiftOrders.count { it.status in f.statuses } },
            orders = shiftOrders
                .filter { it.status in filter.statuses }
                // Primero lo que falta atender; los terminados al final.
                .sortedWith(compareBy<Order> { it.status.sortRank() }.thenBy { it.createdAt }),
            processingOrderIds = processing,
            orderPendingCancel = cancel,
            orderAwaitingEvidence = evidence,
        )
    }.catch { error ->
        _events.send(StaffOrdersEvent.ShowMessage(error.toStaffMessage()))
        emit(StaffOrdersUiState(isLoading = false))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StaffOrdersUiState(),
    )

    /** Al volver a la pantalla revisamos si ya cambió el día. */
    fun onScreenResumed() {
        businessDate.value = todayIso()
    }

    fun onShiftSelected(shift: StaffShift) {
        selectedShift.value = shift
    }

    fun onFilterSelected(filter: StaffOrderFilter) {
        selectedFilter.value = filter
    }

    fun onAdvanceClicked(order: Order) {
        // A domicilio: primero la foto de evidencia (la regla vive en AdvanceOrderStatusUseCase).
        if (order.needsEvidenceToAdvance() && order.deliveryEvidenceUri.isNullOrBlank()) {
            awaitingEvidence.value = order
        } else {
            advance(order, evidenceUri = null)
        }
    }

    fun onEvidencePhotoTaken(uri: String) {
        val order = awaitingEvidence.value ?: return
        awaitingEvidence.value = null
        advance(order, evidenceUri = uri)
    }

    fun onDismissEvidenceCamera() {
        awaitingEvidence.value = null
    }

    fun onCancelClicked(order: Order) {
        pendingCancel.value = order
    }

    fun onDismissCancel() {
        pendingCancel.value = null
    }

    fun onConfirmCancel() {
        val order = pendingCancel.value ?: return
        pendingCancel.value = null
        runForOrder(order) {
            cancelOrder(order, staffUserId.value.orEmpty())
                .onSuccess { send(StaffMessage.Res(R.string.staff_order_cancelled, listOf(order.orderNumber))) }
                .onFailure { send(it.toStaffMessage()) }
        }
    }

    private fun advance(order: Order, evidenceUri: String?) {
        runForOrder(order) {
            advanceOrderStatus(order, staffUserId.value.orEmpty(), evidenceUri)
                .onSuccess { newStatus ->
                    send(
                        StaffMessage.Res(
                            R.string.staff_order_status_changed,
                            listOf(order.orderNumber, StaffMessage.Res(newStatus.labelRes())),
                        ),
                    )
                }
                .onFailure { send(it.toStaffMessage()) }
        }
    }

    private fun runForOrder(order: Order, block: suspend () -> Unit) {
        if (order.id in processingIds.value) return
        processingIds.update { it + order.id }
        viewModelScope.launch {
            try {
                block()
            } finally {
                processingIds.update { it - order.id }
            }
        }
    }

    private suspend fun send(message: StaffMessage) {
        _events.send(StaffOrdersEvent.ShowMessage(message))
    }

    private companion object {
        fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        fun hourOf(millis: Long): Int =
            Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)

        fun OrderStatus.sortRank(): Int = when (this) {
            OrderStatus.PENDING -> 0
            OrderStatus.BAKING -> 1
            OrderStatus.READY, OrderStatus.ON_THE_WAY -> 2
            OrderStatus.DELIVERED -> 3
            OrderStatus.CANCELLED -> 4
        }
    }
}

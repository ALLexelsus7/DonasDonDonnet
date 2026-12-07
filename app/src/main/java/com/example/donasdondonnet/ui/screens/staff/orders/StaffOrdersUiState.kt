package com.example.donasdondonnet.ui.screens.staff.orders

import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.StaffShift
import com.example.donasdondonnet.ui.screens.staff.StaffMessage

enum class StaffOrderFilter(val statuses: Set<OrderStatus>) {
    ALL(OrderStatus.entries.toSet()),
    PENDING(setOf(OrderStatus.PENDING)),
    BAKING(setOf(OrderStatus.BAKING)),
    READY(setOf(OrderStatus.READY, OrderStatus.ON_THE_WAY)),
    DELIVERED(setOf(OrderStatus.DELIVERED)),
    CANCELLED(setOf(OrderStatus.CANCELLED)),
}

data class StaffOrdersUiState(
    val isLoading: Boolean = true,
    val dayLabel: String = "",
    val selectedShift: StaffShift = StaffShift.MORNING,
    val selectedFilter: StaffOrderFilter = StaffOrderFilter.ALL,
    /** Conteo de pedidos del turno por filtro. */
    val counts: Map<StaffOrderFilter, Int> = emptyMap(),
    /** Pedidos del turno con el filtro aplicado. */
    val orders: List<Order> = emptyList(),
    val processingOrderIds: Set<String> = emptySet(),
    val orderPendingCancel: Order? = null,
    /** Pedido a domicilio para el que está abierta la cámara de evidencia. */
    val orderAwaitingEvidence: Order? = null,
) {
    fun countOf(filter: StaffOrderFilter): Int = counts[filter] ?: 0
}

sealed interface StaffOrdersEvent {
    data class ShowMessage(val message: StaffMessage) : StaffOrdersEvent
}

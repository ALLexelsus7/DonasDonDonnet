package com.example.donasdondonnet.ui.screens.staff.orders

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.FulfillmentType
import com.example.donasdondonnet.domain.model.Order
import com.example.donasdondonnet.domain.model.OrderItem
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.StaffShift
import com.example.donasdondonnet.domain.model.isFinal
import com.example.donasdondonnet.domain.model.nextStaffStatus
import com.example.donasdondonnet.ui.components.CameraCaptureDialog
import com.example.donasdondonnet.ui.screens.staff.ProductThumbnail
import com.example.donasdondonnet.ui.screens.staff.StaffCard
import com.example.donasdondonnet.ui.screens.staff.StaffEmptyState
import com.example.donasdondonnet.ui.screens.staff.StaffScreenHeader
import com.example.donasdondonnet.ui.screens.staff.StaffStatusBadge
import com.example.donasdondonnet.ui.screens.staff.formatPrice
import com.example.donasdondonnet.ui.screens.staff.formatTime
import com.example.donasdondonnet.ui.screens.staff.resolve
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun StaffOrdersRoute(
    onOpenPromotions: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StaffOrdersViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is StaffOrdersEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message.resolve(context))
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenResumed() }

    Box(modifier = modifier.fillMaxSize()) {
        StaffOrdersScreen(
            uiState = uiState,
            onOpenPromotions = onOpenPromotions,
            onShiftSelected = viewModel::onShiftSelected,
            onFilterSelected = viewModel::onFilterSelected,
            onAdvance = viewModel::onAdvanceClicked,
            onCancel = viewModel::onCancelClicked,
            onConfirmCancel = viewModel::onConfirmCancel,
            onDismissCancel = viewModel::onDismissCancel,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    uiState.orderAwaitingEvidence?.let { order ->
        CameraCaptureDialog(
            title = stringResource(R.string.staff_evidence_camera_title, order.orderNumber),
            onPhotoTaken = viewModel::onEvidencePhotoTaken,
            onDismiss = viewModel::onDismissEvidenceCamera,
        )
    }
}

@Composable
fun StaffOrdersScreen(
    uiState: StaffOrdersUiState,
    onOpenPromotions: () -> Unit,
    onShiftSelected: (StaffShift) -> Unit,
    onFilterSelected: (StaffOrderFilter) -> Unit,
    onAdvance: (Order) -> Unit,
    onCancel: (Order) -> Unit,
    onConfirmCancel: () -> Unit,
    onDismissCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    uiState.orderPendingCancel?.let { order ->
        AlertDialog(
            onDismissRequest = onDismissCancel,
            title = { Text(text = stringResource(R.string.staff_cancel_dialog_title, order.orderNumber)) },
            text = { Text(text = stringResource(R.string.staff_cancel_dialog_body)) },
            confirmButton = {
                TextButton(onClick = onConfirmCancel) {
                    Text(
                        text = stringResource(R.string.staff_cancel_dialog_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissCancel) {
                    Text(text = stringResource(R.string.staff_cancel_dialog_dismiss))
                }
            },
        )
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                StaffScreenHeader(
                    title = stringResource(R.string.screen_staff_orders_title),
                    subtitle = stringResource(R.string.staff_orders_subtitle, uiState.dayLabel),
                    actions = {
                        FilledTonalButton(onClick = onOpenPromotions) {
                            Icon(
                                imageVector = Icons.Outlined.Campaign,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.staff_orders_promotions_action))
                        }
                    },
                )
            }

            item {
                ShiftSelector(
                    selected = uiState.selectedShift,
                    onSelected = onShiftSelected,
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricTile(
                        label = stringResource(R.string.staff_metric_pending),
                        value = uiState.countOf(StaffOrderFilter.PENDING),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = stringResource(R.string.staff_metric_baking),
                        value = uiState.countOf(StaffOrderFilter.BAKING),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = stringResource(R.string.staff_metric_ready),
                        value = uiState.countOf(StaffOrderFilter.READY),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = stringResource(R.string.staff_metric_delivered),
                        value = uiState.countOf(StaffOrderFilter.DELIVERED),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StaffOrderFilter.entries, key = { it.name }) { filter ->
                        FilterChip(
                            selected = uiState.selectedFilter == filter,
                            onClick = { onFilterSelected(filter) },
                            label = {
                                Text(
                                    text = stringResource(
                                        R.string.staff_filter_label,
                                        stringResource(filter.labelRes()),
                                        uiState.countOf(filter),
                                    ),
                                )
                            },
                        )
                    }
                }
            }

            when {
                uiState.isLoading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.orders.isEmpty() -> item {
                    StaffEmptyState(
                        text = stringResource(
                            if (uiState.selectedFilter == StaffOrderFilter.ALL) {
                                R.string.staff_orders_empty
                            } else {
                                R.string.staff_orders_empty_filter
                            },
                        ),
                    )
                }

                else -> items(uiState.orders, key = { it.id }) { order ->
                    StaffOrderCard(
                        order = order,
                        isProcessing = order.id in uiState.processingOrderIds,
                        onAdvance = { onAdvance(order) },
                        onCancel = { onCancel(order) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShiftSelector(
    selected: StaffShift,
    onSelected: (StaffShift) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        StaffShift.MORNING to stringResource(R.string.staff_shift_morning),
        StaffShift.AFTERNOON to stringResource(R.string.staff_shift_afternoon),
    )
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (shift, label) ->
            SegmentedButton(
                selected = selected == shift,
                onClick = { onSelected(shift) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(text = label)
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: Int,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StaffOrderCard(
    order: Order,
    isProcessing: Boolean,
    onAdvance: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StaffCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = order.orderNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        R.string.staff_order_meta,
                        formatTime(order.createdAt),
                        stringResource(
                            if (order.fulfillmentType == FulfillmentType.DELIVERY) {
                                R.string.staff_order_delivery
                            } else {
                                R.string.staff_order_pickup
                            },
                        ),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StaffStatusBadge(status = order.status)
        }

        if (order.fulfillmentType == FulfillmentType.DELIVERY && !order.deliveryAddress.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.DeliveryDining,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = order.deliveryAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // En pedidos para recoger no repetimos "Recoger en sucursal": ya aparece junto a la hora.

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(10.dp))

        order.items.forEach { item ->
            Text(
                text = stringResource(
                    R.string.staff_order_item_line,
                    item.quantity,
                    item.productTitle.ifBlank { stringResource(R.string.staff_unknown_product, item.productId) },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.staff_order_total, formatPrice(order.totalAmount)),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (order.discountAmount > 0.0) {
            Text(
                text = stringResource(R.string.staff_order_discount, formatPrice(order.discountAmount)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!order.deliveryEvidenceUri.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProductThumbnail(
                    imageUrl = order.deliveryEvidenceUri,
                    contentDescription = stringResource(R.string.staff_order_evidence_cd, order.orderNumber),
                    size = 56.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.staff_order_evidence_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val next = order.nextStaffStatus()
        if (!order.status.isFinal && next != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isProcessing,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(text = stringResource(R.string.staff_action_cancel_order))
                }
                val needsPhoto = order.fulfillmentType == FulfillmentType.DELIVERY &&
                    next == OrderStatus.DELIVERED &&
                    order.deliveryEvidenceUri.isNullOrBlank()
                Button(
                    onClick = onAdvance,
                    enabled = !isProcessing,
                    modifier = Modifier.weight(1f),
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        if (needsPhoto) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = stringResource(advanceLabel(next, needsPhoto)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun advanceLabel(next: OrderStatus, needsPhoto: Boolean): Int = when (next) {
    OrderStatus.BAKING -> R.string.staff_action_start_baking
    OrderStatus.READY -> R.string.staff_action_mark_ready
    OrderStatus.ON_THE_WAY -> R.string.staff_action_send_delivery
    OrderStatus.DELIVERED -> if (needsPhoto) R.string.staff_action_photo_and_deliver else R.string.staff_action_mark_delivered
    OrderStatus.PENDING, OrderStatus.CANCELLED -> R.string.staff_action_mark_delivered
}

private fun StaffOrderFilter.labelRes(): Int = when (this) {
    StaffOrderFilter.ALL -> R.string.staff_filter_all
    StaffOrderFilter.PENDING -> R.string.staff_filter_pending
    StaffOrderFilter.BAKING -> R.string.staff_filter_baking
    StaffOrderFilter.READY -> R.string.staff_filter_ready
    StaffOrderFilter.DELIVERED -> R.string.staff_filter_delivered
    StaffOrderFilter.CANCELLED -> R.string.staff_filter_cancelled
}

// ---------------------------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------------------------

private fun previewOrders(): List<Order> {
    val now = System.currentTimeMillis()
    return listOf(
        Order(
            id = "1", userId = "local-1", fulfillmentType = FulfillmentType.PICKUP, businessDate = "2026-12-07",
            orderNumber = "#DD-284", createdAt = now - 25 * 60_000, status = OrderStatus.BAKING,
            subtotal = 104.0, totalAmount = 104.0,
            items = listOf(
                OrderItem("1", "1", "1", "Glaseada clásica", 2, 32.0),
                OrderItem("2", "1", "5", "Latte de vainilla", 1, 40.0),
            ),
        ),
        Order(
            id = "2", userId = "local-1", fulfillmentType = FulfillmentType.DELIVERY, businessDate = "2026-12-07",
            orderNumber = "#DD-285", createdAt = now - 10 * 60_000, status = OrderStatus.ON_THE_WAY,
            subtotal = 150.0, discountAmount = 15.0, totalAmount = 135.0,
            deliveryAddress = "Av. Patria 1201, Zapopan",
            items = listOf(OrderItem("3", "2", "2", "Rellena de fresa", 3, 50.0)),
        ),
        Order(
            id = "3", userId = "local-1", fulfillmentType = FulfillmentType.PICKUP, businessDate = "2026-12-07",
            orderNumber = "#DD-286", createdAt = now - 5 * 60_000, status = OrderStatus.PENDING,
            subtotal = 32.0, totalAmount = 32.0,
            items = listOf(OrderItem("4", "3", "1", "Glaseada clásica", 1, 32.0)),
        ),
    )
}

private fun previewState() = StaffOrdersUiState(
    isLoading = false,
    dayLabel = "lunes 7 de diciembre",
    counts = mapOf(
        StaffOrderFilter.ALL to 3,
        StaffOrderFilter.PENDING to 1,
        StaffOrderFilter.BAKING to 1,
        StaffOrderFilter.READY to 1,
    ),
    orders = previewOrders(),
)

@Preview(name = "Light", showBackground = true)
@Composable
private fun StaffOrdersScreenLightPreview() {
    DonasDonDonnetTheme(darkTheme = false) {
        StaffOrdersScreen(
            uiState = previewState(),
            onOpenPromotions = {}, onShiftSelected = {}, onFilterSelected = {},
            onAdvance = {}, onCancel = {}, onConfirmCancel = {}, onDismissCancel = {},
        )
    }
}

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun StaffOrdersScreenDarkPreview() {
    DonasDonDonnetTheme(darkTheme = true) {
        StaffOrdersScreen(
            uiState = previewState(),
            onOpenPromotions = {}, onShiftSelected = {}, onFilterSelected = {},
            onAdvance = {}, onCancel = {}, onConfirmCancel = {}, onDismissCancel = {},
        )
    }
}

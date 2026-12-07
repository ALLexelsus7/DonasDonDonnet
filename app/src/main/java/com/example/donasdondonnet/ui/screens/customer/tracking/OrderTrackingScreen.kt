package com.example.donasdondonnet.ui.screens.customer.tracking

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AlarmAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.FulfillmentType
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun OrderTrackingRoute(
    orderId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OrderTrackingViewModel = koinViewModel(parameters = { parametersOf(orderId) }),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                OrderTrackingEvent.ReminderScheduled -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.tracking_reminder_scheduled),
                    )
                }

                OrderTrackingEvent.StatusNotificationSent -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.tracking_notification_sent),
                    )
                }

                OrderTrackingEvent.NotificationPermissionMissing -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.tracking_notification_permission_denied),
                    )
                }

                OrderTrackingEvent.HelpRequested -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.tracking_help_message),
                    )
                }

                OrderTrackingEvent.ExternalMapsUnavailable -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.tracking_external_maps_unavailable),
                    )
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        OrderTrackingScreen(
            uiState = uiState,
            onBack = onBack,
            onHelpClick = viewModel::onHelpClick,
            onRequestLocationPermission = {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            },
            onToggleRouteSimulation = viewModel::onToggleRouteSimulation,
            onOpenExternalMaps = {
                val isDelivery = uiState.fulfillmentType == FulfillmentType.DELIVERY
                val target = if (isDelivery) {
                    uiState.routeSummary.destinationLocation
                } else {
                    uiState.routeSummary.branchLocation
                }
                val labelText = if (isDelivery && uiState.deliveryAddress.isNotBlank()) {
                    uiState.deliveryAddress
                } else {
                    context.getString(R.string.tracking_map_branch_title)
                }
                val label = Uri.encode(labelText)
                val geoUri = "geo:${target.latitude},${target.longitude}?q=${target.latitude},${target.longitude}($label)".toUri()
                val intent = Intent(Intent.ACTION_VIEW, geoUri)
                runCatching {
                    context.startActivity(intent)
                }.onFailure {
                    viewModel.onExternalMapsUnavailable()
                }
            },
            onScheduleReminder = viewModel::onSchedulePickupReminder,
            onAdvanceAndNotifyStatus = viewModel::onAdvanceAndNotifyStatus,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}

@Composable
fun OrderTrackingScreen(
    uiState: OrderTrackingUiState,
    onBack: () -> Unit,
    onHelpClick: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onToggleRouteSimulation: () -> Unit,
    onOpenExternalMaps: () -> Unit,
    onScheduleReminder: () -> Unit,
    onAdvanceAndNotifyStatus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDelivery = uiState.fulfillmentType == FulfillmentType.DELIVERY
    var isMapFullScreen by rememberSaveable { mutableStateOf(false) }

    if (isDelivery && isMapFullScreen) {
        FullScreenTrackingMapDialog(
            uiState = uiState,
            onDismiss = { isMapFullScreen = false },
            onToggleRouteSimulation = onToggleRouteSimulation,
            onOpenExternalMaps = onOpenExternalMaps,
        )
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                TrackingTopBar(
                    orderNumber = uiState.orderNumber,
                    onBack = onBack,
                    onHelpClick = onHelpClick,
                )
            }

            item {
                EtaHighlightCard(
                    fulfillmentType = uiState.fulfillmentType,
                    status = uiState.status,
                    estimatedMinutes = uiState.routeSummary.estimatedMinutes,
                    distanceKm = uiState.routeSummary.distanceKm,
                )
            }

            if (isDelivery) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(276.dp),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        if (!isMapFullScreen) {
                            OrderTrackingMapView(
                                routeSummary = uiState.routeSummary,
                                userLocation = uiState.userLocation,
                                deliveryAddress = uiState.deliveryAddress,
                                isFullScreen = false,
                                onToggleFullScreen = { isMapFullScreen = true },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onToggleRouteSimulation,
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Icon(
                                imageVector = if (uiState.isSimulatingRoute) {
                                    Icons.Outlined.Pause
                                } else {
                                    Icons.Outlined.PlayArrow
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (uiState.isSimulatingRoute) {
                                        R.string.tracking_simulate_route_stop
                                    } else {
                                        R.string.tracking_simulate_route_start
                                    },
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenExternalMaps,
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Directions,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.tracking_open_external_maps),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (!uiState.hasLocationPermission) {
                    item {
                        LocationPermissionCard(onGrantClick = onRequestLocationPermission)
                    }
                }

                if (uiState.isCourierNearby && uiState.status == OrderStatus.ON_THE_WAY) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.tracking_geofence_near),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }

                item {
                    CourierInfoCard(deliveryAddress = uiState.deliveryAddress)
                }
            } else {
                item {
                    PickupBranchCard(
                        orderNumber = uiState.orderNumber,
                        onOpenBranchMaps = onOpenExternalMaps,
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onScheduleReminder,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AlarmAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tracking_reminder_button),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    Button(
                        onClick = onAdvanceAndNotifyStatus,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tracking_notify_status_button),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            item {
                OrderStatusTimelineCard(
                    steps = uiState.timelineSteps,
                    fulfillmentType = uiState.fulfillmentType,
                )
            }
        }
    }
}

@Composable
private fun FullScreenTrackingMapDialog(
    uiState: OrderTrackingUiState,
    onDismiss: () -> Unit,
    onToggleRouteSimulation: () -> Unit,
    onOpenExternalMaps: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                OrderTrackingMapView(
                    routeSummary = uiState.routeSummary,
                    userLocation = uiState.userLocation,
                    deliveryAddress = uiState.deliveryAddress,
                    isFullScreen = true,
                    onToggleFullScreen = null,
                    modifier = Modifier.fillMaxSize(),
                )

                // Top floating status header pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.tracking_order_title, uiState.orderNumber),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val etaLabel = if (uiState.status == OrderStatus.DELIVERED) {
                                stringResource(R.string.tracking_eta_arrived)
                            } else {
                                stringResource(
                                    R.string.tracking_map_courier_subtitle,
                                    uiState.routeSummary.estimatedMinutes,
                                    uiState.routeSummary.distanceKm,
                                )
                            }
                            Text(
                                text = etaLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Outlined.CloseFullscreen,
                                contentDescription = stringResource(R.string.tracking_map_collapse_cd),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Bottom floating actions pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onToggleRouteSimulation,
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Icon(
                                imageVector = if (uiState.isSimulatingRoute) {
                                    Icons.Outlined.Pause
                                } else {
                                    Icons.Outlined.PlayArrow
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (uiState.isSimulatingRoute) {
                                        R.string.tracking_simulate_route_stop
                                    } else {
                                        R.string.tracking_simulate_route_start
                                    },
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenExternalMaps,
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Directions,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.tracking_open_external_maps),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackingTopBar(
    orderNumber: String,
    onBack: () -> Unit,
    onHelpClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Text(
            text = stringResource(R.string.tracking_order_title, orderNumber),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        TextButton(onClick = onHelpClick) {
            Text(text = stringResource(R.string.tracking_help_action))
        }
    }
}

@Composable
private fun EtaHighlightCard(
    fulfillmentType: FulfillmentType,
    status: OrderStatus,
    estimatedMinutes: Int,
    distanceKm: Double,
) {
    val isPickup = fulfillmentType == FulfillmentType.PICKUP
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPickup) Icons.Outlined.Storefront else Icons.Outlined.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (isPickup) R.string.tracking_pickup_eta_label else R.string.tracking_eta_label,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = when {
                        status == OrderStatus.DELIVERED -> stringResource(R.string.tracking_eta_arrived)
                        isPickup && status == OrderStatus.READY -> stringResource(R.string.tracking_pickup_eta_ready)
                        isPickup -> stringResource(R.string.tracking_eta_minutes, 12)
                        else -> stringResource(R.string.tracking_eta_minutes, estimatedMinutes)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (isPickup) {
                        stringResource(R.string.tracking_pickup_branch_hint)
                    } else {
                        stringResource(R.string.tracking_distance_format, distanceKm)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun PickupBranchCard(
    orderNumber: String,
    onOpenBranchMaps: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.tracking_pickup_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.tracking_pickup_card_address),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = stringResource(R.string.tracking_pickup_card_instruction, orderNumber),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedButton(
                onClick = onOpenBranchMaps,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Directions,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.tracking_open_external_maps),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun LocationPermissionCard(
    onGrantClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.tracking_location_permission_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = onGrantClick) {
                Text(text = stringResource(R.string.tracking_grant_location))
            }
        }
    }
}

@Composable
private fun CourierInfoCard(
    deliveryAddress: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeliveryDining,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.tracking_courier_role),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.tracking_courier_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (deliveryAddress.isNotBlank()) {
                        deliveryAddress
                    } else {
                        stringResource(R.string.tracking_courier_rating)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun OrderStatusTimelineCard(
    steps: List<OrderTimelineStepUi>,
    fulfillmentType: FulfillmentType,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Text(
                text = stringResource(R.string.tracking_timeline_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(14.dp))

            steps.forEachIndexed { index, step ->
                TimelineRow(
                    step = step,
                    fulfillmentType = fulfillmentType,
                    isLast = index == steps.lastIndex,
                )
            }
        }
    }
}

@Composable
private fun TimelineRow(
    step: OrderTimelineStepUi,
    fulfillmentType: FulfillmentType,
    isLast: Boolean,
) {
    val labelRes = when (step.type) {
        TimelineStepType.PENDING -> R.string.tracking_step_pending
        TimelineStepType.BAKING -> R.string.tracking_step_baking
        TimelineStepType.ON_THE_WAY -> if (fulfillmentType == FulfillmentType.PICKUP) {
            R.string.tracking_step_ready_for_pickup
        } else {
            R.string.tracking_step_on_the_way
        }
        TimelineStepType.DELIVERED -> R.string.tracking_step_delivered
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (step.isCompleted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (step.isCompleted) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(30.dp)
                        .background(
                            if (step.isCompleted) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.padding(bottom = if (isLast) 0.dp else 12.dp),
        ) {
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.titleMedium,
                color = if (step.isCompleted) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = if (step.isCurrent) FontWeight.Bold else FontWeight.Medium,
            )
            Text(
                text = when {
                    step.formattedTime != null ->
                        stringResource(R.string.tracking_step_completed_at, step.formattedTime)

                    step.isCompleted -> stringResource(R.string.tracking_step_pending_hint)
                    else -> stringResource(R.string.tracking_step_upcoming)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val previewTrackingUiState = OrderTrackingUiState(
    orderId = "DD-284",
    orderNumber = "#DD-284",
    status = OrderStatus.ON_THE_WAY,
    deliveryAddress = "Av. Providencia 2450, Guadalajara",
    hasLocationPermission = false,
    timelineSteps = defaultTimeline(
        status = OrderStatus.ON_THE_WAY,
        timeByStatus = mapOf(
            OrderStatus.PENDING to "12:20",
            OrderStatus.BAKING to "12:28",
            OrderStatus.ON_THE_WAY to "12:38",
        ),
    ),
)

@Preview(name = "Order Tracking - Light")
@Composable
private fun OrderTrackingLightPreview() {
    DonasDonDonnetTheme(darkTheme = false) {
        OrderTrackingScreen(
            uiState = previewTrackingUiState,
            onBack = {},
            onHelpClick = {},
            onRequestLocationPermission = {},
            onToggleRouteSimulation = {},
            onOpenExternalMaps = {},
            onScheduleReminder = {},
            onAdvanceAndNotifyStatus = {},
        )
    }
}

@Preview(name = "Order Tracking - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OrderTrackingDarkPreview() {
    DonasDonDonnetTheme(darkTheme = true) {
        OrderTrackingScreen(
            uiState = previewTrackingUiState.copy(isCourierNearby = true),
            onBack = {},
            onHelpClick = {},
            onRequestLocationPermission = {},
            onToggleRouteSimulation = {},
            onOpenExternalMaps = {},
            onScheduleReminder = {},
            onAdvanceAndNotifyStatus = {},
        )
    }
}

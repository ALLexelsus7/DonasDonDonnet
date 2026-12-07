package com.example.donasdondonnet.ui.screens.customer.tracking

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.donasdondonnet.R
import com.example.donasdondonnet.core.location.LatLngPoint
import com.example.donasdondonnet.core.location.RouteSummary
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.ScaleBarOverlay

private val OpenStreetMapTileSource: OnlineTileSourceBase = XYTileSource(
    "OpenStreetMapStandard",
    0,
    19,
    256,
    ".png",
    arrayOf("https://tile.openstreetmap.org/"),
    "© OpenStreetMap contributors",
)

private val DarkMapColorFilter: ColorMatrixColorFilter by lazy {
    val invert = ColorMatrix(
        floatArrayOf(
            -0.88f, 0f, 0f, 0f, 232f,
            0f, -0.90f, 0f, 0f, 224f,
            0f, 0f, -0.92f, 0f, 220f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    ColorMatrixColorFilter(invert)
}

private enum class MapPinType {
    BRANCH,
    COURIER,
    DESTINATION,
    USER,
}

@SuppressLint("ClickableViewAccessibility")
@Composable
fun OrderTrackingMapView(
    routeSummary: RouteSummary,
    userLocation: LatLngPoint?,
    deliveryAddress: String,
    modifier: Modifier = Modifier,
    isFullScreen: Boolean = false,
    onToggleFullScreen: (() -> Unit)? = null,
) {
    if (LocalInspectionMode.current) {
        MapPreviewPlaceholder(modifier = modifier)
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDarkMap = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val primaryArgb = primaryColor.toArgb()
    val secondaryArgb = secondaryColor.toArgb()
    val onSecondaryArgb = MaterialTheme.colorScheme.onSecondary.toArgb()
    val tertiaryArgb = tertiaryColor.toArgb()
    val onTertiaryArgb = MaterialTheme.colorScheme.onTertiary.toArgb()
    val surfaceArgb = MaterialTheme.colorScheme.surface.toArgb()
    val onSurfaceArgb = MaterialTheme.colorScheme.onSurface.toArgb()

    val branchTitle = stringResource(R.string.tracking_map_branch_title)
    val destinationTitle = stringResource(R.string.tracking_map_destination_title)
    val courierTitle = stringResource(R.string.tracking_map_courier_title)
    val userTitle = stringResource(R.string.tracking_map_user_title)

    val branchSubtitle = stringResource(R.string.tracking_map_branch_subtitle)
    val courierSubtitle = stringResource(
        R.string.tracking_map_courier_subtitle,
        routeSummary.estimatedMinutes,
        routeSummary.distanceKm,
    )
    val destinationSubtitle = deliveryAddress.ifBlank {
        stringResource(R.string.tracking_map_destination_subtitle)
    }
    val userSubtitle = stringResource(R.string.tracking_map_user_subtitle)

    val branchPin = remember(primaryArgb, surfaceArgb) {
        createLogoPinDrawable(
            context = context,
            logoRes = R.drawable.logo,
            ringColor = primaryArgb,
            backgroundColor = surfaceArgb,
        )
    }
    val courierPin = remember(secondaryArgb, onSecondaryArgb, surfaceArgb) {
        createPinDrawable(
            context = context,
            fillColor = secondaryArgb,
            borderColor = surfaceArgb,
            textColor = onSecondaryArgb,
            label = "R",
        )
    }
    val destinationPin = remember(tertiaryArgb, onTertiaryArgb, surfaceArgb) {
        createPinDrawable(
            context = context,
            fillColor = tertiaryArgb,
            borderColor = surfaceArgb,
            textColor = onTertiaryArgb,
            label = "★",
        )
    }
    val userPin = remember(primaryArgb, surfaceArgb) {
        createDotDrawable(context, fillColor = primaryArgb, borderColor = surfaceArgb)
    }

    var recenterTrigger by remember { mutableIntStateOf(0) }
    var lastHandledRecenter by remember { mutableIntStateOf(-1) }
    var hasFittedRealRoute by remember { mutableStateOf(false) }
    var currentTileDark by remember { mutableStateOf<Boolean?>(null) }
    var selectedPin by remember { mutableStateOf<MapPinType?>(null) }

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(OpenStreetMapTileSource)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 11.0
            maxZoomLevel = 19.0
            controller.setZoom(14.5)
            controller.setCenter(routeSummary.courierLocation.toGeoPoint())
            setOnTouchListener { view, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                    }

                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        view.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                false
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    val topInsetModifier = if (isFullScreen) {
        Modifier
            .statusBarsPadding()
            .padding(top = 82.dp, end = 10.dp)
    } else {
        Modifier.padding(top = 10.dp, end = 10.dp)
    }
    val bottomEndInsetModifier = if (isFullScreen) {
        Modifier
            .navigationBarsPadding()
            .padding(end = 12.dp, bottom = 102.dp)
    } else {
        Modifier.padding(end = 10.dp, bottom = 10.dp)
    }
    val bottomStartInsetModifier = if (isFullScreen) {
        Modifier
            .navigationBarsPadding()
            .padding(start = 12.dp, bottom = 102.dp, end = 72.dp)
    } else {
        Modifier.padding(start = 10.dp, bottom = 10.dp, end = 66.dp)
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { mapView },
            update = { view ->
                if (currentTileDark != isDarkMap) {
                    currentTileDark = isDarkMap
                    view.overlayManager.tilesOverlay.setColorFilter(
                        if (isDarkMap) DarkMapColorFilter else null,
                    )
                }

                view.overlays.clear()

                view.overlays.add(
                    MapEventsOverlay(
                        object : MapEventsReceiver {
                            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                selectedPin = null
                                return false
                            }

                            override fun longPressHelper(p: GeoPoint?): Boolean = false
                        },
                    ),
                )

                val geoPoints = routeSummary.polylinePoints.map { it.toGeoPoint() }
                val routeCasing = Polyline(view).apply {
                    setPoints(geoPoints)
                    outlinePaint.color = surfaceArgb
                    outlinePaint.strokeWidth = 15f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                }
                view.overlays.add(routeCasing)

                val routeLine = Polyline(view).apply {
                    setPoints(geoPoints)
                    outlinePaint.color = primaryArgb
                    outlinePaint.strokeWidth = 9.5f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                }
                view.overlays.add(routeLine)

                view.overlays.add(
                    Marker(view).apply {
                        position = routeSummary.branchLocation.toGeoPoint()
                        title = branchTitle
                        icon = branchPin
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        setOnMarkerClickListener { _, _ ->
                            selectedPin = MapPinType.BRANCH
                            true
                        }
                    },
                )

                view.overlays.add(
                    Marker(view).apply {
                        position = routeSummary.destinationLocation.toGeoPoint()
                        title = destinationTitle
                        icon = destinationPin
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        setOnMarkerClickListener { _, _ ->
                            selectedPin = MapPinType.DESTINATION
                            true
                        }
                    },
                )

                view.overlays.add(
                    Marker(view).apply {
                        position = routeSummary.courierLocation.toGeoPoint()
                        title = courierTitle
                        icon = courierPin
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        setOnMarkerClickListener { _, _ ->
                            selectedPin = MapPinType.COURIER
                            true
                        }
                    },
                )

                if (userLocation != null) {
                    view.overlays.add(
                        Marker(view).apply {
                            position = userLocation.toGeoPoint()
                            title = userTitle
                            icon = userPin
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            setOnMarkerClickListener { _, _ ->
                                selectedPin = MapPinType.USER
                                true
                            }
                        },
                    )
                }

                val density = context.resources.displayMetrics.density
                val scaleBarOverlay = ScaleBarOverlay(view).apply {
                    setCentred(false)
                    setAlignBottom(false)
                    setScaleBarOffset(
                        (14f * density).toInt(),
                        ((if (isFullScreen) 132f else 12f) * density).toInt(),
                    )
                    barPaint.color = onSurfaceArgb
                    textPaint.color = onSurfaceArgb
                    textPaint.textSize = 11f * density
                }
                view.overlays.add(scaleBarOverlay)

                val shouldAutoFitStreetRoute = routeSummary.isRealStreetRoute && !hasFittedRealRoute
                if ((lastHandledRecenter != recenterTrigger || shouldAutoFitStreetRoute) && geoPoints.size >= 2) {
                    lastHandledRecenter = recenterTrigger
                    if (routeSummary.isRealStreetRoute) {
                        hasFittedRealRoute = true
                    }
                    val allPoints = buildList {
                        addAll(geoPoints)
                        if (userLocation != null) add(userLocation.toGeoPoint())
                    }
                    val bounds = BoundingBox.fromGeoPointsSafe(allPoints)
                    view.post {
                        runCatching {
                            view.zoomToBoundingBox(bounds, true, if (isFullScreen) 140 else 96)
                        }.onFailure {
                            view.controller.setCenter(routeSummary.courierLocation.toGeoPoint())
                        }
                    }
                }

                view.invalidate()
            },
        )

        // Top-right fullscreen toggle button
        if (onToggleFullScreen != null) {
            SmallFloatingActionButton(
                onClick = onToggleFullScreen,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .then(topInsetModifier),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Icon(
                    imageVector = if (isFullScreen) {
                        Icons.Outlined.CloseFullscreen
                    } else {
                        Icons.Outlined.OpenInFull
                    },
                    contentDescription = stringResource(
                        if (isFullScreen) {
                            R.string.tracking_map_collapse_cd
                        } else {
                            R.string.tracking_map_expand_cd
                        },
                    ),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Right-bottom Material 3 zoom (+ / -) and recenter controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .then(bottomEndInsetModifier),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { mapView.controller.zoomIn() },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.tracking_map_zoom_in_cd),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.width(24.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    IconButton(
                        onClick = { mapView.controller.zoomOut() },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Remove,
                            contentDescription = stringResource(R.string.tracking_map_zoom_out_cd),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            SmallFloatingActionButton(
                onClick = { recenterTrigger++ },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(
                    imageVector = Icons.Outlined.MyLocation,
                    contentDescription = stringResource(R.string.tracking_map_recenter_cd),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Bottom-left compact legend & OSM attribution pill
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(bottomStartInsetModifier),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val activePin = selectedPin
            if (activePin != null) {
                val pinTitle = when (activePin) {
                    MapPinType.BRANCH -> branchTitle
                    MapPinType.COURIER -> courierTitle
                    MapPinType.DESTINATION -> destinationTitle
                    MapPinType.USER -> userTitle
                }
                val pinSubtitle = when (activePin) {
                    MapPinType.BRANCH -> branchSubtitle
                    MapPinType.COURIER -> courierSubtitle
                    MapPinType.DESTINATION -> destinationSubtitle
                    MapPinType.USER -> userSubtitle
                }
                val accentColor = when (activePin) {
                    MapPinType.BRANCH -> primaryColor
                    MapPinType.COURIER -> secondaryColor
                    MapPinType.DESTINATION -> tertiaryColor
                    MapPinType.USER -> primaryColor
                }
                MapPinInfoCard(
                    title = pinTitle,
                    subtitle = pinSubtitle,
                    accentColor = accentColor,
                    onDismiss = { selectedPin = null },
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LegendDotItem(
                            color = primaryColor,
                            label = stringResource(R.string.tracking_map_legend_branch),
                        )
                        LegendDotItem(
                            color = secondaryColor,
                            label = stringResource(R.string.tracking_map_legend_courier),
                        )
                        LegendDotItem(
                            color = tertiaryColor,
                            label = stringResource(R.string.tracking_map_legend_destination),
                        )
                    }
                    Text(
                        text = stringResource(R.string.tracking_map_attribution),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDotItem(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun MapPinInfoCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, accentColor),
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private fun createLogoPinDrawable(
    context: Context,
    @DrawableRes logoRes: Int,
    ringColor: Int,
    backgroundColor: Int,
): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (40f * density).toInt().coerceAtLeast(64)
    val bitmap = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val outerRadius = sizePx * 0.44f
    val innerRadius = sizePx * 0.37f

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x40000000
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy + 2f * density, outerRadius, shadowPaint)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ringColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, outerRadius, ringPaint)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = backgroundColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, innerRadius, bgPaint)

    val rawLogo = BitmapFactory.decodeResource(context.resources, logoRes)
    if (rawLogo != null) {
        val clipPath = Path().apply {
            addCircle(cx, cy, innerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        val destRect = RectF(
            cx - innerRadius,
            cy - innerRadius,
            cx + innerRadius,
            cy + innerRadius,
        )
        canvas.drawBitmap(rawLogo, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
    }

    return bitmap.toDrawable(context.resources)
}

private fun createPinDrawable(
    context: Context,
    fillColor: Int,
    borderColor: Int,
    textColor: Int,
    label: String,
): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (36f * density).toInt().coerceAtLeast(54)
    val bitmap = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.42f

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x38000000
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy + 2f * density, radius, shadowPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, radius + 2.5f * density, borderPaint)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, radius, fillPaint)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textAlign = Paint.Align.CENTER
        textSize = 14f * density
        typeface = Typeface.DEFAULT_BOLD
    }
    val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(label, cx, textY, textPaint)

    return bitmap.toDrawable(context.resources)
}

private fun createDotDrawable(
    context: Context,
    fillColor: Int,
    borderColor: Int,
): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (22f * density).toInt().coerceAtLeast(32)
    val bitmap = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        alpha = 65
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.48f, haloPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.30f, borderPaint)

    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.21f, corePaint)

    return bitmap.toDrawable(context.resources)
}

@Composable
private fun MapPreviewPlaceholder(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Route,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = stringResource(R.string.tracking_map_courier_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun LatLngPoint.toGeoPoint(): GeoPoint = GeoPoint(latitude, longitude)

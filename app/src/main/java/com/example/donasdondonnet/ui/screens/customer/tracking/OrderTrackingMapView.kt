package com.example.donasdondonnet.ui.screens.customer.tracking

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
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
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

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

@SuppressLint("ClickableViewAccessibility")
@Composable
fun OrderTrackingMapView(
    routeSummary: RouteSummary,
    userLocation: LatLngPoint?,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current) {
        MapPreviewPlaceholder(modifier = modifier)
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDarkMap = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val primaryArgb = MaterialTheme.colorScheme.primary.toArgb()
    val onPrimaryArgb = MaterialTheme.colorScheme.onPrimary.toArgb()
    val secondaryArgb = MaterialTheme.colorScheme.secondary.toArgb()
    val onSecondaryArgb = MaterialTheme.colorScheme.onSecondary.toArgb()
    val tertiaryArgb = MaterialTheme.colorScheme.tertiary.toArgb()
    val onTertiaryArgb = MaterialTheme.colorScheme.onTertiary.toArgb()
    val surfaceArgb = MaterialTheme.colorScheme.surface.toArgb()

    val branchTitle = stringResource(R.string.tracking_map_branch_title)
    val destinationTitle = stringResource(R.string.tracking_map_destination_title)
    val courierTitle = stringResource(R.string.tracking_map_courier_title)
    val userTitle = stringResource(R.string.tracking_map_user_title)

    val branchPin = remember(primaryArgb, onPrimaryArgb, surfaceArgb) {
        createPinDrawable(context, fillColor = primaryArgb, borderColor = surfaceArgb, textColor = onPrimaryArgb, label = "D")
    }
    val courierPin = remember(secondaryArgb, onSecondaryArgb, surfaceArgb) {
        createPinDrawable(context, fillColor = secondaryArgb, borderColor = surfaceArgb, textColor = onSecondaryArgb, label = "R")
    }
    val destinationPin = remember(tertiaryArgb, onTertiaryArgb, surfaceArgb) {
        createPinDrawable(context, fillColor = tertiaryArgb, borderColor = surfaceArgb, textColor = onTertiaryArgb, label = "★")
    }
    val userPin = remember(primaryArgb, surfaceArgb) {
        createDotDrawable(context, fillColor = primaryArgb, borderColor = surfaceArgb)
    }

    var recenterTrigger by remember { mutableIntStateOf(0) }
    var lastHandledRecenter by remember { mutableIntStateOf(-1) }
    var currentTileDark by remember { mutableStateOf<Boolean?>(null) }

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

                val geoPoints = routeSummary.polylinePoints.map { it.toGeoPoint() }
                val routeLine = Polyline(view).apply {
                    setPoints(geoPoints)
                    outlinePaint.color = primaryArgb
                    outlinePaint.strokeWidth = 10f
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
                    },
                )

                view.overlays.add(
                    Marker(view).apply {
                        position = routeSummary.destinationLocation.toGeoPoint()
                        title = destinationTitle
                        icon = destinationPin
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    },
                )

                view.overlays.add(
                    Marker(view).apply {
                        position = routeSummary.courierLocation.toGeoPoint()
                        title = courierTitle
                        icon = courierPin
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    },
                )

                if (userLocation != null) {
                    view.overlays.add(
                        Marker(view).apply {
                            position = userLocation.toGeoPoint()
                            title = userTitle
                            icon = userPin
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        },
                    )
                }

                if (lastHandledRecenter != recenterTrigger && geoPoints.size >= 2) {
                    lastHandledRecenter = recenterTrigger
                    val allPoints = buildList {
                        addAll(geoPoints)
                        if (userLocation != null) add(userLocation.toGeoPoint())
                    }
                    val bounds = BoundingBox.fromGeoPointsSafe(allPoints)
                    view.post {
                        runCatching {
                            view.zoomToBoundingBox(bounds, true, 96)
                        }.onFailure {
                            view.controller.setCenter(routeSummary.courierLocation.toGeoPoint())
                        }
                    }
                }

                view.invalidate()
            },
        )

        SmallFloatingActionButton(
            onClick = { recenterTrigger++ },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            Icon(
                imageVector = Icons.Outlined.MyLocation,
                contentDescription = stringResource(R.string.tracking_map_user_title),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun createPinDrawable(
    context: Context,
    fillColor: Int,
    borderColor: Int,
    textColor: Int,
    label: String,
): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (34f * density).toInt().coerceAtLeast(48)
    val bitmap = createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.42f

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, radius + (2.5f * density), borderPaint)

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
                modifier = Modifier.size(40.dp),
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

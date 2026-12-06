package com.example.donasdondonnet.core.location

import com.example.donasdondonnet.domain.model.OrderStatus
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Provides Donas Don Donnet branch coordinates, route polyline interpolation,
 * distance calculation (Haversine), and estimated delivery time.
 */
object RoutePolylineHelper {
    // Sucursal Donas Don Donnet — Zona Colomos / Providencia, Guadalajara
    val DEFAULT_BRANCH_LOCATION = LatLngPoint(
        latitude = 20.7024,
        longitude = -103.3894,
    )

    val DEFAULT_CUSTOMER_DESTINATION = LatLngPoint(
        latitude = 20.6938,
        longitude = -103.3776,
    )

    fun buildRouteSummary(
        destination: LatLngPoint,
        status: OrderStatus,
        branch: LatLngPoint = DEFAULT_BRANCH_LOCATION,
        progressOverride: Double? = null,
    ): RouteSummary {
        val polyline = buildPolylinePoints(branch, destination)
        val progress = progressOverride?.coerceIn(0.0, 1.0) ?: when (status) {
            OrderStatus.PENDING -> 0.0
            OrderStatus.BAKING -> 0.08
            OrderStatus.READY -> 0.25
            OrderStatus.ON_THE_WAY -> 0.62
            OrderStatus.DELIVERED -> 1.0
            OrderStatus.CANCELLED -> 0.0
        }
        val courier = pointAlongPolyline(polyline, progress)
        val totalDistanceKm = calculateDistanceKm(branch, destination)
        val remainingKm = calculateDistanceKm(courier, destination).coerceAtLeast(0.0)
        // Average urban courier speed ~18 km/h
        val etaMinutes = when {
            status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED -> 0
            progressOverride != null && progress >= 0.98 -> 0
            progressOverride != null -> ((remainingKm / 18.0) * 60.0).roundToInt().coerceAtLeast(1)
            else -> ((totalDistanceKm * (1.0 - progress) / 18.0) * 60.0).roundToInt().coerceAtLeast(3)
        }

        return RouteSummary(
            branchLocation = branch,
            destinationLocation = destination,
            courierLocation = courier,
            polylinePoints = polyline,
            distanceKm = if (progressOverride != null) remainingKm else totalDistanceKm,
            estimatedMinutes = etaMinutes,
        )
    }

    /**
     * Generates a smooth multi-waypoint urban route between origin and destination
     * without requiring a paid Directions API key.
     */
    fun buildPolylinePoints(
        origin: LatLngPoint,
        destination: LatLngPoint,
    ): List<LatLngPoint> {
        val latDiff = destination.latitude - origin.latitude
        val lngDiff = destination.longitude - origin.longitude

        val wp1 = LatLngPoint(
            latitude = origin.latitude + latDiff * 0.28,
            longitude = origin.longitude + lngDiff * 0.14,
        )
        val wp2 = LatLngPoint(
            latitude = origin.latitude + latDiff * 0.56,
            longitude = origin.longitude + lngDiff * 0.52,
        )
        val wp3 = LatLngPoint(
            latitude = origin.latitude + latDiff * 0.84,
            longitude = origin.longitude + lngDiff * 0.78,
        )
        return listOf(origin, wp1, wp2, wp3, destination)
    }

    fun calculateDistanceMeters(a: LatLngPoint, b: LatLngPoint): Double {
        return calculateDistanceKm(a, b) * 1000.0
    }

    fun calculateDistanceKm(a: LatLngPoint, b: LatLngPoint): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLng = Math.toRadians(b.longitude - a.longitude)
        val sinLat = sin(dLat / 2).pow(2)
        val sinLng = sin(dLng / 2).pow(2)
        val h = sinLat + cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sinLng
        return 2 * earthRadiusKm * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    private fun pointAlongPolyline(points: List<LatLngPoint>, progress: Double): LatLngPoint {
        if (points.size <= 1) return points.first()
        val clamped = progress.coerceIn(0.0, 1.0)
        val scaled = clamped * (points.size - 1)
        val index = scaled.toInt().coerceAtMost(points.size - 2)
        val localT = scaled - index
        val start = points[index]
        val end = points[index + 1]
        return LatLngPoint(
            latitude = start.latitude + (end.latitude - start.latitude) * localT,
            longitude = start.longitude + (end.longitude - start.longitude) * localT,
        )
    }
}

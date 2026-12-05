package com.example.donasdondonnet.core.location

data class LatLngPoint(
    val latitude: Double,
    val longitude: Double,
)

data class RouteSummary(
    val branchLocation: LatLngPoint,
    val destinationLocation: LatLngPoint,
    val courierLocation: LatLngPoint,
    val polylinePoints: List<LatLngPoint>,
    val distanceKm: Double,
    val estimatedMinutes: Int,
)

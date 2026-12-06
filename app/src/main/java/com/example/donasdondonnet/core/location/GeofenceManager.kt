package com.example.donasdondonnet.core.location

/**
 * Evaluates proximity geofences around the branch or delivery destination
 * without requiring paid APIs or Google Play Services restrictions.
 */
class GeofenceManager(
    private val defaultRadiusMeters: Double = DEFAULT_GEOFENCE_RADIUS_METERS,
) {
    fun isWithinGeofence(
        currentLocation: LatLngPoint,
        targetCenter: LatLngPoint,
        radiusMeters: Double = defaultRadiusMeters,
    ): Boolean {
        val distanceMeters = RoutePolylineHelper.calculateDistanceMeters(currentLocation, targetCenter)
        return distanceMeters <= radiusMeters
    }

    companion object {
        const val DEFAULT_GEOFENCE_RADIUS_METERS = 200.0
    }
}

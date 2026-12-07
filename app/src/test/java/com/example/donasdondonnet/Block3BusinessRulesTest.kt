package com.example.donasdondonnet

import com.example.donasdondonnet.core.location.GeofenceManager
import com.example.donasdondonnet.core.location.LatLngPoint
import com.example.donasdondonnet.core.location.OsrmRouteProvider
import com.example.donasdondonnet.core.location.RoutePolylineHelper
import com.example.donasdondonnet.core.location.StreetRouteResult
import com.example.donasdondonnet.data.repository.fake.InMemoryLoyaltyRepository
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.usecase.RedeemRewardUseCase
import com.example.donasdondonnet.domain.usecase.TriggerShakeSurpriseUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block3BusinessRulesTest {

    @Test
    fun shakeSurpriseSucceedsAtOrAbove5000PointsAndFailsBelow() = runBlocking {
        val repo = InMemoryLoyaltyRepository()
        val useCase = TriggerShakeSurpriseUseCase(repo)
        val customerId = InMemoryLoyaltyRepository.DEFAULT_DEMO_CUSTOMER_ID

        // Starts at 5,200 points -> first shake succeeds and deducts 5,000 points
        val firstResult = useCase(customerId)
        assertTrue(firstResult.isSuccess)
        assertEquals(200, repo.observeCustomerProfile(customerId).first()?.loyaltyPoints)

        // Now at 200 points -> second shake must fail
        val secondResult = useCase(customerId)
        assertTrue(secondResult.isFailure)
    }

    @Test
    fun redeemRewardChecksEligibilityAndBalance() = runBlocking {
        val repo = InMemoryLoyaltyRepository()
        val useCase = RedeemRewardUseCase(repo)
        val customerId = InMemoryLoyaltyRepository.DEFAULT_DEMO_CUSTOMER_ID

        val eligibleDonut = Product(
            id = "prod-fresa",
            categoryId = "cat-season",
            title = "Fresa Feliz",
            description = "Fresa natural",
            price = 48.0,
            stock = 5,
            isActive = true,
            isRewardEligible = true,
        )

        val ineligibleItem = eligibleDonut.copy(id = "prod-coffee", isRewardEligible = false)

        assertTrue(useCase(customerId, ineligibleItem, 1_500).isFailure)
        assertTrue(useCase(customerId, eligibleDonut, 10_000).isFailure)

        val redeemed = useCase(customerId, eligibleDonut, 1_500)
        assertTrue(redeemed.isSuccess)
        assertEquals(3_700, repo.observeCustomerProfile(customerId).first()?.loyaltyPoints)
    }

    @Test
    fun routePolylineAndGeofenceCalculateDistancesAccurately() {
        val summary = RoutePolylineHelper.buildRouteSummary(
            destination = RoutePolylineHelper.DEFAULT_CUSTOMER_DESTINATION,
            status = OrderStatus.ON_THE_WAY,
        )
        assertEquals(5, summary.polylinePoints.size)
        assertFalse(summary.isRealStreetRoute)
        assertTrue(summary.distanceKm > 0.5)
        assertTrue(summary.estimatedMinutes >= 3)

        val geofence = GeofenceManager(defaultRadiusMeters = 200.0)
        val origin = LatLngPoint(20.7024, -103.3894)
        val nearby = LatLngPoint(20.7030, -103.3890)
        val farAway = LatLngPoint(20.6900, -103.3700)

        assertTrue(geofence.isWithinGeofence(nearby, origin))
        assertFalse(geofence.isWithinGeofence(farAway, origin))
    }

    @Test
    fun routeSimulationReducesDistanceAndTriggersGeofenceNearDestination() {
        val destination = RoutePolylineHelper.DEFAULT_CUSTOMER_DESTINATION
        val startSummary = RoutePolylineHelper.buildRouteSummary(
            destination = destination,
            status = OrderStatus.ON_THE_WAY,
            progressOverride = 0.15,
        )
        val nearEndSummary = RoutePolylineHelper.buildRouteSummary(
            destination = destination,
            status = OrderStatus.ON_THE_WAY,
            progressOverride = 0.95,
        )
        val arrivedSummary = RoutePolylineHelper.buildRouteSummary(
            destination = destination,
            status = OrderStatus.ON_THE_WAY,
            progressOverride = 1.0,
        )

        assertTrue(nearEndSummary.distanceKm < startSummary.distanceKm)
        assertEquals(0, arrivedSummary.estimatedMinutes)

        val geofence = GeofenceManager(defaultRadiusMeters = 200.0)
        assertFalse(geofence.isWithinGeofence(startSummary.courierLocation, destination))
        assertTrue(geofence.isWithinGeofence(nearEndSummary.courierLocation, destination))
    }

    @Test
    fun osrmResponseParsesStreetGeometryAndBuildsRealStreetSummary() {
        val sampleJson = """
            {
              "code": "Ok",
              "routes": [
                {
                  "distance": 6420.0,
                  "duration": 960.0,
                  "geometry": {
                    "type": "LineString",
                    "coordinates": [
                      [-103.3894, 20.7024],
                      [-103.3890, 20.7010],
                      [-103.3850, 20.6980],
                      [-103.3776, 20.6938]
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = OsrmRouteProvider.parseOsrmResponse(sampleJson)
        assertNotNull(parsed)
        val streetRoute = parsed!!
        assertEquals(4, streetRoute.polylinePoints.size)
        assertEquals(20.7024, streetRoute.polylinePoints.first().latitude, 0.0001)
        assertEquals(-103.3894, streetRoute.polylinePoints.first().longitude, 0.0001)
        assertEquals(6420.0, streetRoute.distanceMeters, 0.1)
        assertEquals(960.0, streetRoute.durationSeconds, 0.1)

        val summary = RoutePolylineHelper.buildRouteSummary(
            destination = RoutePolylineHelper.DEFAULT_CUSTOMER_DESTINATION,
            status = OrderStatus.ON_THE_WAY,
            streetRoute = streetRoute,
        )
        assertTrue(summary.isRealStreetRoute)
        assertEquals(4, summary.polylinePoints.size)
        assertEquals(6.42, summary.distanceKm, 0.01)
        assertTrue(summary.estimatedMinutes in 5..7)
    }

    @Test
    fun arcLengthInterpolationMovesEvenlyAcrossUnevenStreetSegments() {
        // Short 100 m corner + long ~1.1 km avenue
        val streetPoints = listOf(
            LatLngPoint(20.7000, -103.3800),
            LatLngPoint(20.7009, -103.3800),
            LatLngPoint(20.7009, -103.3700),
        )
        val midpoint = RoutePolylineHelper.pointAlongPolyline(streetPoints, 0.5)
        // At 50% distance, courier should already be well into the long eastbound avenue (lat == 20.7009)
        assertEquals(20.7009, midpoint.latitude, 0.0001)
        assertTrue(midpoint.longitude > -103.3765 && midpoint.longitude < -103.3740)

        val summary = RoutePolylineHelper.buildRouteSummary(
            destination = streetPoints.last(),
            branch = streetPoints.first(),
            status = OrderStatus.ON_THE_WAY,
            progressOverride = 0.5,
            streetRoute = StreetRouteResult(
                polylinePoints = streetPoints,
                distanceMeters = 1200.0,
                durationSeconds = 300.0,
            ),
        )
        assertEquals(0.6, summary.distanceKm, 0.01)
        assertEquals(3, summary.estimatedMinutes)
    }

    @Test
    fun nominatimResponseParsesAndDeduplicatesGuadalajaraLandmarks() {
        val sampleJson = """
            [
              {
                "name": "Plaza Patria",
                "display_name": "Plaza Patria, Avenida Manuel Ávila Camacho, Zapopan, Jalisco, México",
                "lat": "20.7124186",
                "lon": "-103.3752835"
              },
              {
                "name": "Plaza Patria",
                "display_name": "Plaza Patria, Avenida de la Patria, Zapopan, Jalisco, México",
                "lat": "20.7122730",
                "lon": "-103.3750850"
              },
              {
                "name": "Plaza Patria",
                "display_name": "Plaza Patria, Jacarandas, Zapopan, Jalisco, México",
                "lat": "20.7124122",
                "lon": "-103.3784505"
              }
            ]
        """.trimIndent()

        val results = com.example.donasdondonnet.core.location.NominatimAddressGeocoder.parseNominatimResponse(sampleJson)
        // First two are within ~25 m of each other -> deduplicated into 1; third is ~330 m away -> kept
        assertEquals(2, results.size)
        assertEquals("Plaza Patria", results.first().shortTitle)
        assertEquals(20.7124186, results.first().location.latitude, 0.0001)
        assertEquals(-103.3752835, results.first().location.longitude, 0.0001)
    }
}

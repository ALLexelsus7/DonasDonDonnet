package com.example.donasdondonnet

import com.example.donasdondonnet.core.location.GeofenceManager
import com.example.donasdondonnet.core.location.LatLngPoint
import com.example.donasdondonnet.core.location.RoutePolylineHelper
import com.example.donasdondonnet.data.repository.fake.InMemoryLoyaltyRepository
import com.example.donasdondonnet.domain.model.OrderStatus
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.usecase.RedeemRewardUseCase
import com.example.donasdondonnet.domain.usecase.TriggerShakeSurpriseUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}

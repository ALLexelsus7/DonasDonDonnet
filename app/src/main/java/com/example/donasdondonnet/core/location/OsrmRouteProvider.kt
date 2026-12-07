package com.example.donasdondonnet.core.location

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Resolves real road-following routes between two geographic coordinates.
 */
interface StreetRouteProvider {
    fun getCachedRoute(origin: LatLngPoint, destination: LatLngPoint): StreetRouteResult?
    suspend fun getDrivingRoute(origin: LatLngPoint, destination: LatLngPoint): StreetRouteResult?
}

@Serializable
private data class OsrmRouteResponse(
    val code: String = "",
    val routes: List<OsrmRouteDto> = emptyList(),
)

@Serializable
private data class OsrmRouteDto(
    val distance: Double = 0.0,
    val duration: Double = 0.0,
    val geometry: OsrmGeometryDto? = null,
)

@Serializable
private data class OsrmGeometryDto(
    val coordinates: List<List<Double>> = emptyList(),
)

/**
 * Fetches real street-following driving routes from OpenStreetMap's public OSRM server
 * without requiring a paid API key. Results are cached in memory by rounded coordinates
 * (~11 m precision) to avoid redundant network requests from GPS jitter.
 */
class OsrmRouteProvider(
    private val baseUrl: String = DEFAULT_OSRM_BASE_URL,
) : StreetRouteProvider {

    private val cache = ConcurrentHashMap<String, StreetRouteResult>()

    override fun getCachedRoute(
        origin: LatLngPoint,
        destination: LatLngPoint,
    ): StreetRouteResult? = cache[cacheKey(origin, destination)]

    override suspend fun getDrivingRoute(
        origin: LatLngPoint,
        destination: LatLngPoint,
    ): StreetRouteResult? {
        val key = cacheKey(origin, destination)
        cache[key]?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val requestUrl = buildRequestUrl(origin, destination)
                val connection = (URL(requestUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "application/json")
                }

                try {
                    if (connection.responseCode !in 200..299) {
                        return@withContext null
                    }
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val parsed = parseOsrmResponse(body)
                    if (parsed != null) {
                        cache[key] = parsed
                    }
                    parsed
                } finally {
                    connection.disconnect()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun buildRequestUrl(origin: LatLngPoint, destination: LatLngPoint): String {
        val coordinates = String.format(
            Locale.US,
            "%.5f,%.5f;%.5f,%.5f",
            origin.longitude,
            origin.latitude,
            destination.longitude,
            destination.latitude,
        )
        return "$baseUrl/route/v1/driving/$coordinates?overview=full&geometries=geojson"
    }

    companion object {
        private const val DEFAULT_OSRM_BASE_URL = "https://router.project-osrm.org"
        private const val USER_AGENT =
            "DonasDonDonnet/1.0 (Android; +https://github.com/ALLexelsus7/DonasDonDonnet)"
        private const val CONNECT_TIMEOUT_MS = 6_000
        private const val READ_TIMEOUT_MS = 8_000

        private val json = Json {
            ignoreUnknownKeys = true
        }

        internal fun cacheKey(origin: LatLngPoint, destination: LatLngPoint): String {
            return "${origin.roundedCacheKey()}->${destination.roundedCacheKey()}"
        }

        internal fun LatLngPoint.roundedCacheKey(): String {
            val latBucket = (latitude * 10_000.0).roundToInt()
            val lngBucket = (longitude * 10_000.0).roundToInt()
            return "$latBucket,$lngBucket"
        }

        internal fun parseOsrmResponse(jsonBody: String): StreetRouteResult? {
            val response = runCatching {
                json.decodeFromString<OsrmRouteResponse>(jsonBody)
            }.getOrNull() ?: return null

            if (!response.code.equals("Ok", ignoreCase = true)) return null
            val firstRoute = response.routes.firstOrNull() ?: return null
            val coords = firstRoute.geometry?.coordinates.orEmpty()
            val points = coords.mapNotNull { pair ->
                if (pair.size >= 2) {
                    LatLngPoint(latitude = pair[1], longitude = pair[0])
                } else {
                    null
                }
            }
            if (points.size < 2) return null

            return StreetRouteResult(
                polylinePoints = points,
                distanceMeters = firstRoute.distance.coerceAtLeast(0.0),
                durationSeconds = firstRoute.duration.coerceAtLeast(0.0),
            )
        }
    }
}

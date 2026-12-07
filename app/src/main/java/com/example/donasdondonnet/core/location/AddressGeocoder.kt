package com.example.donasdondonnet.core.location

import android.content.Context
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class AddressSuggestion(
    val shortTitle: String,
    val displayName: String,
    val location: LatLngPoint,
)

/**
 * Resolves free-text addresses and landmarks into geographic coordinates.
 */
interface AddressGeocoder {
    suspend fun searchPlaces(query: String, limit: Int = 5): List<AddressSuggestion>
    suspend fun geocodeFirst(query: String): AddressSuggestion?
}

@Serializable
private data class NominatimPlaceDto(
    val name: String = "",
    @SerialName("display_name") val displayName: String = "",
    val lat: String = "",
    val lon: String = "",
)

/**
 * Open-source geocoder backed by OpenStreetMap Nominatim (no API key required),
 * biased toward Zona Metropolitana de Guadalajara with automatic fallback to
 * Android's built-in [Geocoder].
 */
class NominatimAddressGeocoder(
    private val context: Context,
    private val baseUrl: String = DEFAULT_NOMINATIM_BASE_URL,
) : AddressGeocoder {

    private val searchCache = ConcurrentHashMap<String, List<AddressSuggestion>>()

    override suspend fun searchPlaces(query: String, limit: Int): List<AddressSuggestion> {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) return emptyList()

        val cacheKey = "${cleanQuery.lowercase(Locale.ROOT)}|$limit"
        searchCache[cacheKey]?.let { return it }

        val nominatimResults = queryNominatim(cleanQuery, limit)
        val resolved = if (nominatimResults.isNotEmpty()) {
            nominatimResults
        } else {
            queryAndroidGeocoder(cleanQuery, limit)
        }

        if (resolved.isNotEmpty()) {
            searchCache[cacheKey] = resolved
        }
        return resolved
    }

    override suspend fun geocodeFirst(query: String): AddressSuggestion? {
        return searchPlaces(query = query, limit = 1).firstOrNull()
    }

    private suspend fun queryNominatim(query: String, limit: Int): List<AddressSuggestion> {
        return withContext(Dispatchers.IO) {
            try {
                val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
                val requestLimit = (limit * 2).coerceIn(4, 10)
                val url = "$baseUrl/search?format=jsonv2&limit=$requestLimit" +
                    "&countrycodes=mx&viewbox=$GUADALAJARA_VIEWBOX&bounded=0&q=$encoded"

                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Accept-Language", "es")
                }

                try {
                    if (connection.responseCode !in 200..299) return@withContext emptyList()
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    parseNominatimResponse(body).take(limit)
                } finally {
                    connection.disconnect()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun queryAndroidGeocoder(query: String, limit: Int): List<AddressSuggestion> {
        if (!Geocoder.isPresent()) return emptyList()
        val biasedQuery = if (query.contains("guadalajara", ignoreCase = true) ||
            query.contains("zapopan", ignoreCase = true) ||
            query.contains("jalisco", ignoreCase = true)
        ) {
            query
        } else {
            "$query, Guadalajara, Jalisco, México"
        }

        return withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.forLanguageTag("es-MX"))
                val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { continuation ->
                        geocoder.getFromLocationName(biasedQuery, limit) { list ->
                            if (continuation.isActive) {
                                continuation.resume(list)
                            }
                        }
                    }
                } else {
                    geocoder.getFromLocationName(biasedQuery, limit).orEmpty()
                }

                addresses.mapNotNull { address ->
                    if (!address.hasLatitude() || !address.hasLongitude()) return@mapNotNull null
                    val fullLine = address.getAddressLine(0)
                        ?: listOfNotNull(address.featureName, address.locality, address.adminArea)
                            .joinToString(", ")
                    if (fullLine.isBlank()) return@mapNotNull null
                    val title = address.featureName?.takeIf { it.isNotBlank() }
                        ?: fullLine.substringBefore(",").trim()
                    AddressSuggestion(
                        shortTitle = title,
                        displayName = fullLine,
                        location = LatLngPoint(address.latitude, address.longitude),
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    companion object {
        private const val DEFAULT_NOMINATIM_BASE_URL = "https://nominatim.openstreetmap.org"
        // Bounding box covering Zona Metropolitana de Guadalajara (lonW, latN, lonE, latS)
        private const val GUADALAJARA_VIEWBOX = "-103.52,20.82,-103.20,20.52"
        private const val USER_AGENT =
            "DonasDonDonnet/1.0 (Android; +https://github.com/ALLexelsus7/DonasDonDonnet)"
        private const val CONNECT_TIMEOUT_MS = 6_000
        private const val READ_TIMEOUT_MS = 8_000

        private val json = Json {
            ignoreUnknownKeys = true
        }

        internal fun parseNominatimResponse(jsonBody: String): List<AddressSuggestion> {
            val rawPlaces = runCatching {
                json.decodeFromString<List<NominatimPlaceDto>>(jsonBody)
            }.getOrNull() ?: return emptyList()

            val seen = HashSet<String>()
            val suggestions = ArrayList<AddressSuggestion>()
            for (place in rawPlaces) {
                val lat = place.lat.toDoubleOrNull() ?: continue
                val lon = place.lon.toDoubleOrNull() ?: continue
                val display = place.displayName.trim()
                if (display.isBlank()) continue

                val shortTitle = place.name.trim().ifBlank {
                    display.substringBefore(",").trim()
                }
                // Deduplicate pins within ~110 m sharing the same title
                val dedupeKey = "${shortTitle.lowercase(Locale.ROOT)}|" +
                    "${(lat * 1_000.0).roundToInt()},${(lon * 1_000.0).roundToInt()}"
                if (seen.add(dedupeKey)) {
                    suggestions.add(
                        AddressSuggestion(
                            shortTitle = shortTitle,
                            displayName = display,
                            location = LatLngPoint(latitude = lat, longitude = lon),
                        ),
                    )
                }
            }
            return suggestions
        }
    }
}

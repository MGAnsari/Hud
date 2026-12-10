package com.example.data

import android.content.Context
import android.location.Geocoder
import com.example.model.ActiveRoute
import com.example.model.ManeuverType
import com.example.model.RouteStep
import com.example.model.SearchPlaceResult
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class NavigationRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun searchPlaces(
        query: String,
        biasLat: Double?,
        biasLon: Double?,
    ): List<SearchPlaceResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        // Support direct "lat, lon" coordinate input offline or online
        parseCoordinates(trimmed)?.let { coords ->
            return@withContext listOf(
                SearchPlaceResult(
                    name = "Pinned Coordinates",
                    displayName = String.format(Locale.US, "%.5f, %.5f", coords.first, coords.second),
                    lat = coords.first,
                    lon = coords.second,
                )
            )
        }

        // 1. Try OpenStreetMap Nominatim search
        val nominatimResults = queryNominatim(trimmed, biasLat, biasLon)
        if (nominatimResults.isNotEmpty()) return@withContext nominatimResults

        // 2. Fallback to Android built-in Geocoder
        queryAndroidGeocoder(trimmed)
    }

    suspend fun fetchRoute(
        fromLat: Double,
        fromLon: Double,
        destinationName: String,
        toLat: Double,
        toLon: Double,
    ): ActiveRoute = withContext(Dispatchers.IO) {
        val osrmRoute = runCatching {
            queryOsrmRoute(fromLat, fromLon, destinationName, toLat, toLon)
        }.getOrNull()

        if (osrmRoute != null && osrmRoute.steps.isNotEmpty()) {
            return@withContext osrmRoute
        }

        // Offline / unreachable fallback: Direct GPS Waypoint Bearing Route
        val straightMeters = GeoMath.distanceMeters(fromLat, fromLon, toLat, toLon)
        val estimatedSeconds = (straightMeters / 13.8).coerceAtLeast(30.0)
        val directStep = RouteStep(
            maneuverType = ManeuverType.WAYPOINT_BEARING,
            streetName = destinationName,
            instruction = "Follow bearing toward $destinationName",
            distanceMeters = straightMeters,
            durationSeconds = estimatedSeconds,
            maneuverLat = toLat,
            maneuverLon = toLon,
        )
        ActiveRoute(
            destinationName = destinationName,
            destinationLat = toLat,
            destinationLon = toLon,
            totalDistanceMeters = straightMeters,
            totalDurationSeconds = estimatedSeconds,
            steps = listOf(directStep),
            currentStepIndex = 0,
            distanceToNextTurnMeters = straightMeters,
            remainingDistanceMeters = straightMeters,
            remainingDurationSeconds = estimatedSeconds,
            isDirectBearingFallback = true,
        )
    }

    private fun queryNominatim(
        query: String,
        biasLat: Double?,
        biasLon: Double?,
    ): List<SearchPlaceResult> {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val viewboxParam = if (biasLat != null && biasLon != null) {
                val d = 0.6
                "&viewbox=${biasLon - d},${biasLat + d},${biasLon + d},${biasLat - d}"
            } else {
                ""
            }
            val url =
                "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=6&addressdetails=0$viewboxParam&q=$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "ApexHUD-Android/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string() ?: return emptyList()
                val array = JSONArray(body)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val display = obj.optString("display_name", "")
                        val shortName = obj.optString("name", "").ifBlank {
                            display.substringBefore(",").trim()
                        }
                        val lat = obj.getString("lat").toDouble()
                        val lon = obj.getString("lon").toDouble()
                        add(
                            SearchPlaceResult(
                                name = shortName.ifBlank { query },
                                displayName = display.ifBlank { shortName },
                                lat = lat,
                                lon = lon,
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    @Suppress("DEPRECATION")
    private fun queryAndroidGeocoder(query: String): List<SearchPlaceResult> {
        if (!Geocoder.isPresent()) return emptyList()
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocationName(query, 5).orEmpty()
            addresses.mapNotNull { addr ->
                if (!addr.hasLatitude() || !addr.hasLongitude()) return@mapNotNull null
                val title = addr.featureName ?: addr.thoroughfare ?: query
                val line = (0..addr.maxAddressLineIndex).joinToString(", ") {
                    addr.getAddressLine(it) ?: ""
                }.trim(',', ' ')
                SearchPlaceResult(
                    name = title,
                    displayName = line.ifBlank { title },
                    lat = addr.latitude,
                    lon = addr.longitude,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun queryOsrmRoute(
        fromLat: Double,
        fromLon: Double,
        destinationName: String,
        toLat: Double,
        toLon: Double,
    ): ActiveRoute? {
        val url = String.format(
            Locale.US,
            "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?steps=true&overview=false&annotations=false",
            fromLon,
            fromLat,
            toLon,
            toLat,
        )
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ApexHUD-Android/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            val root = JSONObject(body)
            if (root.optString("code") != "Ok") return null
            val routes = root.optJSONArray("routes") ?: return null
            if (routes.length() == 0) return null

            val route = routes.getJSONObject(0)
            val totalDist = route.optDouble("distance", 0.0)
            val totalDur = route.optDouble("duration", 0.0)
            val legs = route.optJSONArray("legs") ?: return null
            if (legs.length() == 0) return null

            val rawSteps = legs.getJSONObject(0).optJSONArray("steps") ?: return null
            val steps = buildList {
                for (i in 0 until rawSteps.length()) {
                    val stepObj = rawSteps.getJSONObject(i)
                    val maneuver = stepObj.getJSONObject("maneuver")
                    val type = maneuver.optString("type", "continue")
                    val modifier = maneuver.optString("modifier", "straight")
                    val exitNum = if (maneuver.has("exit")) maneuver.optInt("exit") else null
                    val locArr = maneuver.getJSONArray("location")
                    val lon = locArr.getDouble(0)
                    val lat = locArr.getDouble(1)

                    val roadName = stepObj.optString("name", "").trim()
                        .ifBlank { stepObj.optString("ref", "").trim() }
                        .ifBlank {
                            if (type == "arrive") destinationName else "Road Ahead"
                        }

                    val mappedType = mapOsrmManeuver(type, modifier)
                    val dist = stepObj.optDouble("distance", 0.0)
                    val dur = stepObj.optDouble("duration", 0.0)

                    add(
                        RouteStep(
                            maneuverType = mappedType,
                            streetName = roadName,
                            instruction = formatInstruction(mappedType, roadName, exitNum),
                            distanceMeters = dist,
                            durationSeconds = dur,
                            maneuverLat = lat,
                            maneuverLon = lon,
                            exitNumber = exitNum,
                        )
                    )
                }
            }

            val firstTurnDist = steps.firstOrNull()?.distanceMeters ?: totalDist
            return ActiveRoute(
                destinationName = destinationName,
                destinationLat = toLat,
                destinationLon = toLon,
                totalDistanceMeters = totalDist,
                totalDurationSeconds = totalDur,
                steps = steps,
                currentStepIndex = 0,
                distanceToNextTurnMeters = firstTurnDist,
                remainingDistanceMeters = totalDist,
                remainingDurationSeconds = totalDur,
                isDirectBearingFallback = false,
            )
        }
    }

    private fun parseCoordinates(input: String): Pair<Double, Double>? {
        val parts = input.split(",", " ").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size != 2) return null
        val lat = parts[0].toDoubleOrNull() ?: return null
        val lon = parts[1].toDoubleOrNull() ?: return null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return lat to lon
    }

    companion object {
        fun mapOsrmManeuver(type: String, modifier: String): ManeuverType {
            return when (type) {
                "arrive" -> ManeuverType.ARRIVE
                "roundabout", "rotary", "exit roundabout", "exit rotary" -> ManeuverType.ROUNDABOUT
                "merge" -> ManeuverType.MERGE
                "fork" -> when {
                    modifier.contains("left") -> ManeuverType.FORK_LEFT
                    modifier.contains("right") -> ManeuverType.FORK_RIGHT
                    else -> ManeuverType.STRAIGHT
                }
                else -> when (modifier) {
                    "left" -> ManeuverType.TURN_LEFT
                    "slight left" -> ManeuverType.SLIGHT_LEFT
                    "sharp left" -> ManeuverType.SHARP_LEFT
                    "right" -> ManeuverType.TURN_RIGHT
                    "slight right" -> ManeuverType.SLIGHT_RIGHT
                    "sharp right" -> ManeuverType.SHARP_RIGHT
                    "uturn" -> ManeuverType.UTURN
                    else -> ManeuverType.STRAIGHT
                }
            }
        }

        fun formatInstruction(type: ManeuverType, street: String, exitNumber: Int?): String {
            return when (type) {
                ManeuverType.STRAIGHT -> "Continue onto $street"
                ManeuverType.TURN_LEFT -> "Turn left onto $street"
                ManeuverType.SLIGHT_LEFT -> "Keep slight left onto $street"
                ManeuverType.SHARP_LEFT -> "Sharp left onto $street"
                ManeuverType.TURN_RIGHT -> "Turn right onto $street"
                ManeuverType.SLIGHT_RIGHT -> "Keep slight right onto $street"
                ManeuverType.SHARP_RIGHT -> "Sharp right onto $street"
                ManeuverType.UTURN -> "Make a U-turn onto $street"
                ManeuverType.ROUNDABOUT -> if (exitNumber != null) {
                    "Take exit $exitNumber onto $street"
                } else {
                    "Enter roundabout toward $street"
                }
                ManeuverType.MERGE -> "Merge onto $street"
                ManeuverType.FORK_LEFT -> "Keep left at fork onto $street"
                ManeuverType.FORK_RIGHT -> "Keep right at fork onto $street"
                ManeuverType.ARRIVE -> "Arrive at $street"
                ManeuverType.WAYPOINT_BEARING -> "Head toward $street"
            }
        }
    }
}

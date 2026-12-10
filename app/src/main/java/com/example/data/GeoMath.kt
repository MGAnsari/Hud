package com.example.data

import com.example.model.SpeedUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object GeoMath {
    private const val EARTH_RADIUS_METERS = 6371000.0

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val dLon = Math.toRadians(lon2 - lon1)

        val y = sin(dLon) * cos(rLat2)
        val x = cos(rLat1) * sin(rLat2) - sin(rLat1) * cos(rLat2) * cos(dLon)
        val brng = Math.toDegrees(atan2(y, x))
        return ((brng + 360.0) % 360.0).toFloat()
    }

    fun normalizeAngleDelta(targetDeg: Float, currentHeadingDeg: Float): Float {
        var diff = (targetDeg - currentHeadingDeg) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    fun cardinalDirection(bearingDeg: Float): String {
        val norm = ((bearingDeg % 360f) + 360f) % 360f
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = ((norm + 22.5f) / 45f).toInt() % 8
        return dirs[index]
    }

    fun formatDistance(meters: Double, unit: SpeedUnit): String {
        val safe = meters.coerceAtLeast(0.0)
        return when (unit) {
            SpeedUnit.KMH -> {
                if (safe < 1000.0) {
                    val rounded = (safe / 10.0).roundToInt() * 10
                    "${rounded.coerceAtLeast(0)} m"
                } else {
                    val km = safe / 1000.0
                    if (km < 10.0) String.format("%.1f km", km) else "${km.roundToInt()} km"
                }
            }
            SpeedUnit.MPH -> {
                val feet = safe * 3.28084
                if (feet < 1000.0) {
                    val rounded = (feet / 50.0).roundToInt() * 50
                    "${rounded.coerceAtLeast(0)} ft"
                } else {
                    val miles = safe / 1609.344
                    if (miles < 10.0) String.format("%.1f mi", miles) else "${miles.roundToInt()} mi"
                }
            }
        }
    }

    fun formatDuration(seconds: Double): String {
        val totalMin = (seconds / 60.0).roundToInt().coerceAtLeast(1)
        val hours = totalMin / 60
        val mins = totalMin % 60
        return if (hours > 0) "${hours}h ${mins}m" else "$mins min"
    }

    fun formatTripDistance(meters: Double, unit: SpeedUnit): String {
        return when (unit) {
            SpeedUnit.KMH -> String.format("%.1f km", meters / 1000.0)
            SpeedUnit.MPH -> String.format("%.1f mi", meters / 1609.344)
        }
    }
}

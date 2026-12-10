package com.example.model

import androidx.compose.ui.graphics.ImageBitmap
import com.example.ui.theme.HudAccentTheme
import kotlin.math.roundToInt

enum class SpeedUnit(val label: String, val distanceShort: String, val distanceLong: String) {
    KMH("KM/H", "m", "km"),
    MPH("MPH", "ft", "mi");

    fun convertSpeed(speedMps: Float): Int {
        val raw = when (this) {
            KMH -> speedMps * 3.6f
            MPH -> speedMps * 2.23694f
        }
        return raw.roundToInt().coerceAtLeast(0)
    }

    fun maxGaugeSpeed(): Int = when (this) {
        KMH -> 200
        MPH -> 140
    }

    fun convertLimitToMps(limitValue: Int): Float = when (this) {
        KMH -> limitValue / 3.6f
        MPH -> limitValue / 2.23694f
    }
}

enum class GpsFixStatus {
    PERMISSION_NEEDED,
    PROVIDER_DISABLED,
    SEARCHING,
    LOCKED,
}

data class GpsTelemetry(
    val status: GpsFixStatus = GpsFixStatus.SEARCHING,
    val speedMps: Float = 0f,
    val bearingDeg: Float = 0f,
    val hasBearing: Boolean = false,
    val altitudeMeters: Double = 0.0,
    val accuracyMeters: Float = 0f,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val hasLocation: Boolean = false,
    val satellitesUsed: Int = 0,
    val satellitesVisible: Int = 0,
    val maxSpeedMps: Float = 0f,
    val tripDistanceMeters: Double = 0.0,
    val tripElapsedSeconds: Long = 0L,
    val lastUpdatedMs: Long = 0L,
) {
    val avgSpeedMps: Float
        get() = if (tripElapsedSeconds > 2L && tripDistanceMeters > 5.0) {
            (tripDistanceMeters / tripElapsedSeconds.toDouble()).toFloat()
        } else {
            0f
        }
}

enum class ManeuverType {
    STRAIGHT,
    TURN_LEFT,
    SLIGHT_LEFT,
    SHARP_LEFT,
    TURN_RIGHT,
    SLIGHT_RIGHT,
    SHARP_RIGHT,
    UTURN,
    ROUNDABOUT,
    MERGE,
    FORK_LEFT,
    FORK_RIGHT,
    ARRIVE,
    WAYPOINT_BEARING,
}

data class RouteStep(
    val maneuverType: ManeuverType,
    val streetName: String,
    val instruction: String,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val maneuverLat: Double,
    val maneuverLon: Double,
    val exitNumber: Int? = null,
)

data class ActiveRoute(
    val destinationName: String,
    val destinationLat: Double,
    val destinationLon: Double,
    val totalDistanceMeters: Double,
    val totalDurationSeconds: Double,
    val steps: List<RouteStep>,
    val currentStepIndex: Int = 0,
    val distanceToNextTurnMeters: Double = 0.0,
    val remainingDistanceMeters: Double = totalDistanceMeters,
    val remainingDurationSeconds: Double = totalDurationSeconds,
    val isDirectBearingFallback: Boolean = false,
    val arrived: Boolean = false,
) {
    val currentStep: RouteStep?
        get() = steps.getOrNull(currentStepIndex)

    val nextStep: RouteStep?
        get() = steps.getOrNull(currentStepIndex + 1)
}

enum class DestinationCategory {
    HOME,
    WORK,
    FAVORITE,
}

data class SavedDestination(
    val id: String,
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double,
    val category: DestinationCategory = DestinationCategory.FAVORITE,
)

data class SearchPlaceResult(
    val name: String,
    val displayName: String,
    val lat: Double,
    val lon: Double,
)

data class MirroredNavAlert(
    val sourceApp: String,
    val title: String,
    val text: String,
    val maneuverType: ManeuverType,
    val timestampMs: Long,
)

enum class AppCategoryHint {
    NAV,
    MEDIA,
    COMM,
    SYSTEM,
    OTHER,
}

data class LauncherAppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap?,
    val categoryHint: AppCategoryHint = AppCategoryHint.OTHER,
)

data class HudSettings(
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val speedLimitAlert: Int = 100,
    val isSpeedAlertEnabled: Boolean = true,
    val isHudMirrored: Boolean = false,
    val isNightDimmed: Boolean = false,
    val accentTheme: HudAccentTheme = HudAccentTheme.ELECTRIC_CYAN,
    val mirrorExternalNav: Boolean = true,
    val reducedAnimations: Boolean = false,
)

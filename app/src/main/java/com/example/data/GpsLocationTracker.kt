package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.GpsFixStatus
import com.example.model.GpsTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GpsLocationTracker(private val context: Context) {

    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val mainHandler = Handler(Looper.getMainLooper())

    private val _telemetry = MutableStateFlow(GpsTelemetry())
    val telemetry: StateFlow<GpsTelemetry> = _telemetry.asStateFlow()

    private var isStarted = false
    private var previousLocation: Location? = null
    private var tripStartTimestampMs: Long = 0L

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleNewLocation(location)
        }

        override fun onProviderEnabled(provider: String) {
            refreshStatus()
        }

        override fun onProviderDisabled(provider: String) {
            refreshStatus()
        }

        @Deprecated("Required for API 24-28 compatibility")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
            // No-op for legacy Android 8.1 LocationListener callback
        }
    }

    private val gnssCallback: GnssStatus.Callback? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            object : GnssStatus.Callback() {
                override fun onSatelliteStatusChanged(status: GnssStatus) {
                    var used = 0
                    val total = status.satelliteCount
                    for (i in 0 until total) {
                        if (status.usedInFix(i)) used++
                    }
                    _telemetry.update { current ->
                        current.copy(
                            satellitesUsed = used,
                            satellitesVisible = total,
                        )
                    }
                }
            }
        } else {
            null
        }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationProviderEnabled(): Boolean {
        return runCatching {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (!hasLocationPermission()) {
            _telemetry.update { it.copy(status = GpsFixStatus.PERMISSION_NEEDED) }
            return
        }

        if (!isLocationProviderEnabled()) {
            _telemetry.update { it.copy(status = GpsFixStatus.PROVIDER_DISABLED) }
        } else if (_telemetry.value.status == GpsFixStatus.PERMISSION_NEEDED ||
            _telemetry.value.status == GpsFixStatus.PROVIDER_DISABLED
        ) {
            _telemetry.update { it.copy(status = GpsFixStatus.SEARCHING) }
        }

        if (isStarted) return
        isStarted = true

        // Seed with last known fix so coordinates/heading appear immediately on cold start
        val lastGps = runCatching {
            locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        }.getOrNull()
        val lastNet = runCatching {
            locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }.getOrNull()
        val bestLast = when {
            lastGps != null && lastNet != null -> if (lastGps.time >= lastNet.time) lastGps else lastNet
            else -> lastGps ?: lastNet
        }
        bestLast?.let { seed ->
            _telemetry.update { current ->
                current.copy(
                    latitude = seed.latitude,
                    longitude = seed.longitude,
                    altitudeMeters = seed.altitude,
                    accuracyMeters = seed.accuracy,
                    bearingDeg = if (seed.hasBearing()) seed.bearing else current.bearingDeg,
                    hasBearing = seed.hasBearing(),
                    hasLocation = true,
                    status = if (isLocationProviderEnabled()) GpsFixStatus.SEARCHING else GpsFixStatus.PROVIDER_DISABLED,
                )
            }
        }

        runCatching {
            if (locationManager.allProviders.contains(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    500L,
                    0f,
                    locationListener,
                    Looper.getMainLooper(),
                )
            }
        }
        runCatching {
            if (locationManager.allProviders.contains(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2500L,
                    5f,
                    locationListener,
                    Looper.getMainLooper(),
                )
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            gnssCallback?.let { cb ->
                runCatching {
                    locationManager.registerGnssStatusCallback(cb, mainHandler)
                }
            }
        }
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        runCatching { locationManager.removeUpdates(locationListener) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            gnssCallback?.let { cb ->
                runCatching { locationManager.unregisterGnssStatusCallback(cb) }
            }
        }
    }

    fun refreshStatus() {
        if (!hasLocationPermission()) {
            stop()
            _telemetry.update { it.copy(status = GpsFixStatus.PERMISSION_NEEDED) }
            return
        }
        if (!isLocationProviderEnabled()) {
            _telemetry.update { it.copy(status = GpsFixStatus.PROVIDER_DISABLED) }
        } else {
            if (!isStarted) {
                start()
            } else if (_telemetry.value.status == GpsFixStatus.PROVIDER_DISABLED ||
                _telemetry.value.status == GpsFixStatus.PERMISSION_NEEDED
            ) {
                _telemetry.update { it.copy(status = GpsFixStatus.SEARCHING) }
            }
        }
    }

    fun resetTrip() {
        tripStartTimestampMs = System.currentTimeMillis()
        previousLocation = null
        _telemetry.update {
            it.copy(
                maxSpeedMps = 0f,
                tripDistanceMeters = 0.0,
                tripElapsedSeconds = 0L,
            )
        }
    }

    private fun handleNewLocation(location: Location) {
        val nowMs = System.currentTimeMillis()
        // Ignore stale network fixes when we recently received a real GPS fix
        val prev = previousLocation
        if (location.provider == LocationManager.NETWORK_PROVIDER &&
            prev != null &&
            prev.provider == LocationManager.GPS_PROVIDER &&
            (nowMs - prev.time) < 8000L
        ) {
            return
        }

        val rawSpeed = if (location.hasSpeed()) {
            location.speed
        } else if (prev != null && location.accuracy <= 25f) {
            val dtSec = (location.time - prev.time) / 1000f
            if (dtSec in 0.4f..10f) {
                location.distanceTo(prev) / dtSec
            } else {
                0f
            }
        } else {
            0f
        }

        // Low-speed GPS drift suppression (< ~1.6 km/h snaps cleanly to 0)
        val cleanSpeed = if (rawSpeed >= 0.45f && rawSpeed <= 95f) rawSpeed else 0f

        var addedDistance = 0.0
        if (prev != null && location.accuracy <= 35f && prev.accuracy <= 40f) {
            val delta = prev.distanceTo(location).toDouble()
            val dtSec = ((location.time - prev.time) / 1000.0).coerceAtLeast(0.1)
            val impliedSpeed = delta / dtSec
            if (cleanSpeed > 0.5f && delta in 0.8..250.0 && impliedSpeed <= 95.0) {
                addedDistance = delta
                if (tripStartTimestampMs == 0L) {
                    tripStartTimestampMs = nowMs
                }
            }
        } else if (cleanSpeed > 0.5f && tripStartTimestampMs == 0L) {
            tripStartTimestampMs = nowMs
        }

        val bearing = when {
            location.hasBearing() && cleanSpeed > 0.8f -> location.bearing
            prev != null && prev.distanceTo(location) > 4f -> prev.bearingTo(location).let {
                if (it < 0f) it + 360f else it
            }
            else -> _telemetry.value.bearingDeg
        }
        val hasBearing = location.hasBearing() || _telemetry.value.hasBearing || bearing != 0f

        previousLocation = location
        val elapsedSec = if (tripStartTimestampMs > 0L) {
            ((nowMs - tripStartTimestampMs) / 1000L).coerceAtLeast(0L)
        } else {
            0L
        }

        _telemetry.update { current ->
            current.copy(
                status = GpsFixStatus.LOCKED,
                speedMps = cleanSpeed,
                bearingDeg = ((bearing % 360f) + 360f) % 360f,
                hasBearing = hasBearing,
                altitudeMeters = if (location.hasAltitude()) location.altitude else current.altitudeMeters,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else current.accuracyMeters,
                latitude = location.latitude,
                longitude = location.longitude,
                hasLocation = true,
                maxSpeedMps = maxOf(current.maxSpeedMps, cleanSpeed),
                tripDistanceMeters = current.tripDistanceMeters + addedDistance,
                tripElapsedSeconds = elapsedSec,
                lastUpdatedMs = nowMs,
            )
        }
    }
}

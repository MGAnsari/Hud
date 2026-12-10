package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GeoMath
import com.example.model.ActiveRoute
import com.example.model.DestinationCategory
import com.example.model.GpsFixStatus
import com.example.model.GpsTelemetry
import com.example.model.HudSettings
import com.example.model.ManeuverType
import com.example.model.MirroredNavAlert
import com.example.model.SavedDestination
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.HudPanel
import com.example.ui.theme.HudPanelElevated
import com.example.ui.theme.HudTextMuted
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.HudVoid
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily
import java.util.Locale

@Composable
fun NavigationHudPanel(
    telemetry: GpsTelemetry,
    settings: HudSettings,
    activeRoute: ActiveRoute?,
    mirroredAlert: MirroredNavAlert?,
    savedDestinations: List<SavedDestination>,
    onOpenDestinationPicker: () -> Unit,
    onStartSavedDestination: (SavedDestination) -> Unit,
    onClearRoute: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = settings.accentTheme.primary

    Box(
        modifier = modifier
            .background(HudPanel.copy(alpha = 0.72f), RoundedCornerShape(24.dp))
            .border(1.dp, HudBorder, RoundedCornerShape(24.dp))
            .padding(18.dp),
    ) {
        when {
            activeRoute != null -> {
                ActiveRouteHudContent(
                    route = activeRoute,
                    telemetry = telemetry,
                    settings = settings,
                    accent = accent,
                    onClearRoute = onClearRoute,
                    onChangeDestination = onOpenDestinationPicker,
                )
            }
            mirroredAlert != null -> {
                MirroredNavContent(
                    alert = mirroredAlert,
                    accent = accent,
                    reducedAnimations = settings.reducedAnimations,
                    onOpenDestinationPicker = onOpenDestinationPicker,
                )
            }
            else -> {
                StandbyCompassNavContent(
                    telemetry = telemetry,
                    accent = accent,
                    reducedAnimations = settings.reducedAnimations,
                    savedDestinations = savedDestinations,
                    onOpenDestinationPicker = onOpenDestinationPicker,
                    onStartSavedDestination = onStartSavedDestination,
                    onRequestLocationPermission = onRequestLocationPermission,
                )
            }
        }
    }
}

@Composable
private fun ActiveRouteHudContent(
    route: ActiveRoute,
    telemetry: GpsTelemetry,
    settings: HudSettings,
    accent: Color,
    onClearRoute: () -> Unit,
    onChangeDestination: () -> Unit,
) {
    val upcomingStep = route.nextStep ?: route.currentStep
    val maneuverType = if (route.arrived) {
        ManeuverType.ARRIVE
    } else {
        upcomingStep?.maneuverType ?: ManeuverType.STRAIGHT
    }

    val relativeBearingDeg = if (route.isDirectBearingFallback && telemetry.hasLocation) {
        val targetBearing = GeoMath.bearingDegrees(
            telemetry.latitude,
            telemetry.longitude,
            route.destinationLat,
            route.destinationLon,
        )
        if (telemetry.hasBearing) {
            GeoMath.normalizeAngleDelta(targetBearing, telemetry.bearingDeg)
        } else {
            targetBearing
        }
    } else {
        0f
    }

    val stepProgress = if (upcomingStep != null && upcomingStep.distanceMeters > 10.0) {
        (1f - (route.distanceToNextTurnMeters / upcomingStep.distanceMeters).toFloat()).coerceIn(0.05f, 1f)
    } else {
        0.5f
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Header: Destination + Close Route
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onChangeDestination)
                    .padding(vertical = 2.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = "Active destination",
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (route.isDirectBearingFallback) {
                        "DIRECT GPS · ${route.destinationName}"
                    } else {
                        route.destinationName
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = HudTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onClearRoute,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("end_route_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "End route",
                    tint = HudCrimson,
                )
            }
        }

        // Main Turn Hero Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .background(
                        if (route.arrived) HudEmerald.copy(alpha = 0.14f) else accent.copy(alpha = 0.12f),
                        RoundedCornerShape(22.dp),
                    )
                    .border(
                        1.5.dp,
                        if (route.arrived) HudEmerald.copy(alpha = 0.7f) else accent.copy(alpha = 0.55f),
                        RoundedCornerShape(22.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = maneuverType,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "maneuver_icon",
                ) { targetManeuver ->
                    ManeuverArrowCanvas(
                        maneuverType = targetManeuver,
                        relativeBearingDeg = relativeBearingDeg,
                        color = if (route.arrived) HudEmerald else accent,
                        reducedAnimations = settings.reducedAnimations,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(18.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (route.arrived) {
                        "ARRIVED"
                    } else {
                        GeoMath.formatDistance(route.distanceToNextTurnMeters, settings.speedUnit)
                    },
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    color = if (route.arrived) HudEmerald else HudTextPrimary,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = upcomingStep?.instruction ?: route.destinationName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = HudTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!route.arrived && route.steps.getOrNull(route.currentStepIndex + 2) != null) {
                    val thenStep = route.steps[route.currentStepIndex + 2]
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "THEN · ${thenStep.instruction}",
                        style = MaterialTheme.typography.labelMedium,
                        color = HudTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Bottom Countdown Progress + ETA / Total Distance
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { if (route.arrived) 1f else stepProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (route.arrived) HudEmerald else accent,
                trackColor = HudBorder.copy(alpha = 0.5f),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ETA ${GeoMath.formatDuration(route.remainingDurationSeconds)}",
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = accent,
                )
                Text(
                    text = "REMAINING ${GeoMath.formatDistance(route.remainingDistanceMeters, settings.speedUnit)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = HudTextSecondary,
                )
            }
        }
    }
}

@Composable
private fun MirroredNavContent(
    alert: MirroredNavAlert,
    accent: Color,
    reducedAnimations: Boolean,
    onOpenDestinationPicker: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "MIRRORED · ${alert.sourceApp.uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = HudEmerald,
                modifier = Modifier
                    .background(HudEmerald.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Button(
                onClick = onOpenDestinationPicker,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HudPanelElevated,
                    contentColor = accent,
                ),
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Built-in Route")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .background(accent.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                    .border(1.5.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center,
            ) {
                ManeuverArrowCanvas(
                    maneuverType = alert.maneuverType,
                    relativeBearingDeg = 0f,
                    color = accent,
                    reducedAnimations = reducedAnimations,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = alert.title,
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = HudTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (alert.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = alert.text,
                        style = MaterialTheme.typography.titleMedium,
                        color = HudTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StandbyCompassNavContent(
    telemetry: GpsTelemetry,
    accent: Color,
    reducedAnimations: Boolean,
    savedDestinations: List<SavedDestination>,
    onOpenDestinationPicker: () -> Unit,
    onStartSavedDestination: (SavedDestination) -> Unit,
    onRequestLocationPermission: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Status / Quick Heading Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Explore,
                    contentDescription = "Compass heading",
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (telemetry.hasLocation) {
                        "HEADING ${telemetry.bearingDeg.toInt()}° ${GeoMath.cardinalDirection(telemetry.bearingDeg)}"
                    } else {
                        "NAVIGATION STANDBY"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = HudTextSecondary,
                )
            }
            if (telemetry.hasLocation) {
                Text(
                    text = "ALT ${telemetry.altitudeMeters.toInt()}m · ±${telemetry.accuracyMeters.toInt()}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = HudTextMuted,
                )
            }
        }

        // Center: Animated Compass Radar + GPS Coordinates / Permission CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(128.dp)
                    .background(Color(0xFF0A101B), CircleShape)
                    .border(1.5.dp, HudBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                CompassRadarCanvas(
                    bearingDeg = telemetry.bearingDeg,
                    isGpsLocked = telemetry.status == GpsFixStatus.LOCKED,
                    accent = accent,
                    reducedAnimations = reducedAnimations,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                )
            }

            Spacer(modifier = Modifier.width(18.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                when (telemetry.status) {
                    GpsFixStatus.PERMISSION_NEEDED -> {
                        Text(
                            text = "Location Permission Needed",
                            style = MaterialTheme.typography.titleLarge,
                            color = HudAmber,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Grant GPS access for live speed, compass heading, and turn-by-turn routing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HudTextSecondary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onRequestLocationPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HudAmber,
                                contentColor = HudVoid,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("grant_gps_button"),
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enable GPS", fontWeight = FontWeight.Bold)
                        }
                    }
                    GpsFixStatus.PROVIDER_DISABLED -> {
                        Text(
                            text = "GPS Receiver Turned Off",
                            style = MaterialTheme.typography.titleLarge,
                            color = HudCrimson,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Enable Location in head unit settings to acquire satellite lock.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HudTextSecondary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onRequestLocationPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HudCrimson,
                                contentColor = HudTextPrimary,
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text("Open GPS Settings", fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Text(
                            text = if (telemetry.hasLocation) "Ready for Guidance" else "Acquiring Satellites...",
                            style = MaterialTheme.typography.headlineMedium,
                            color = HudTextPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (telemetry.hasLocation) {
                                String.format(
                                    Locale.US,
                                    "%.5f°, %.5f°",
                                    telemetry.latitude,
                                    telemetry.longitude,
                                )
                            } else {
                                "Ensure clear sky view for head unit GPS antenna (${telemetry.satellitesVisible} visible)"
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            color = if (telemetry.hasLocation) accent else HudTextSecondary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onOpenDestinationPicker,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = HudVoid,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("set_destination_button"),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Set Destination",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                        }
                    }
                }
            }
        }

        // Quick Saved Destinations Row (Home / Work / Favorites)
        if (savedDestinations.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                savedDestinations.take(3).forEach { dest ->
                    val icon = when (dest.category) {
                        DestinationCategory.HOME -> Icons.Rounded.Home
                        DestinationCategory.WORK -> Icons.Rounded.Work
                        DestinationCategory.FAVORITE -> Icons.Rounded.Bookmark
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(HudPanelElevated)
                            .border(1.dp, HudBorder, RoundedCornerShape(12.dp))
                            .clickable { onStartSavedDestination(dest) }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = dest.name,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = dest.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = HudTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ManeuverArrowCanvas(
    maneuverType: ManeuverType,
    relativeBearingDeg: Float,
    color: Color,
    reducedAnimations: Boolean,
    modifier: Modifier = Modifier,
) {
    val pulse = if (!reducedAnimations) {
        val transition = rememberInfiniteTransition(label = "chevron_pulse")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "chevron_shift",
        )
        progress
    } else {
        0.5f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = size.minDimension * 0.13f

        if (maneuverType == ManeuverType.WAYPOINT_BEARING) {
            rotate(degrees = relativeBearingDeg, pivot = Offset(w / 2f, h / 2f)) {
                val arrow = Path().apply {
                    moveTo(w * 0.5f, h * 0.08f)
                    lineTo(w * 0.82f, h * 0.84f)
                    lineTo(w * 0.5f, h * 0.68f)
                    lineTo(w * 0.18f, h * 0.84f)
                    close()
                }
                drawPath(arrow, color = color.copy(alpha = 0.25f))
                drawPath(
                    arrow,
                    color = color,
                    style = Stroke(width = strokeW * 0.6f, join = StrokeJoin.Round),
                )
            }
            return@Canvas
        }

        if (maneuverType == ManeuverType.ARRIVE) {
            drawCircle(
                color = color.copy(alpha = 0.22f + 0.18f * pulse),
                radius = size.minDimension * 0.42f,
                center = Offset(w / 2f, h / 2f),
            )
            drawCircle(
                color = color,
                radius = size.minDimension * 0.24f,
                center = Offset(w / 2f, h / 2f),
                style = Stroke(width = strokeW),
            )
            drawCircle(
                color = Color.White,
                radius = size.minDimension * 0.09f,
                center = Offset(w / 2f, h / 2f),
            )
            return@Canvas
        }

        val shiftY = (0.5f - pulse) * h * 0.08f
        val path = Path()
        val head = Path()

        when (maneuverType) {
            ManeuverType.STRAIGHT, ManeuverType.MERGE -> {
                path.moveTo(w * 0.5f, h * 0.88f)
                path.lineTo(w * 0.5f, h * 0.22f + shiftY)
                head.moveTo(w * 0.24f, h * 0.44f + shiftY)
                head.lineTo(w * 0.5f, h * 0.14f + shiftY)
                head.lineTo(w * 0.76f, h * 0.44f + shiftY)
            }
            ManeuverType.TURN_LEFT, ManeuverType.SHARP_LEFT, ManeuverType.FORK_LEFT -> {
                path.moveTo(w * 0.68f, h * 0.88f)
                path.lineTo(w * 0.68f, h * 0.42f)
                path.lineTo(w * 0.22f, h * 0.42f)
                head.moveTo(w * 0.40f, h * 0.20f)
                head.lineTo(w * 0.16f, h * 0.42f)
                head.lineTo(w * 0.40f, h * 0.64f)
            }
            ManeuverType.SLIGHT_LEFT -> {
                path.moveTo(w * 0.66f, h * 0.88f)
                path.lineTo(w * 0.66f, h * 0.56f)
                path.lineTo(w * 0.28f, h * 0.22f)
                head.moveTo(w * 0.24f, h * 0.46f)
                head.lineTo(w * 0.24f, h * 0.18f)
                head.lineTo(w * 0.54f, h * 0.20f)
            }
            ManeuverType.TURN_RIGHT, ManeuverType.SHARP_RIGHT, ManeuverType.FORK_RIGHT -> {
                path.moveTo(w * 0.32f, h * 0.88f)
                path.lineTo(w * 0.32f, h * 0.42f)
                path.lineTo(w * 0.78f, h * 0.42f)
                head.moveTo(w * 0.60f, h * 0.20f)
                head.lineTo(w * 0.84f, h * 0.42f)
                head.lineTo(w * 0.60f, h * 0.64f)
            }
            ManeuverType.SLIGHT_RIGHT -> {
                path.moveTo(w * 0.34f, h * 0.88f)
                path.lineTo(w * 0.34f, h * 0.56f)
                path.lineTo(w * 0.72f, h * 0.22f)
                head.moveTo(w * 0.46f, h * 0.20f)
                head.lineTo(w * 0.76f, h * 0.18f)
                head.lineTo(w * 0.76f, h * 0.46f)
            }
            ManeuverType.UTURN -> {
                path.moveTo(w * 0.72f, h * 0.86f)
                path.lineTo(w * 0.72f, h * 0.38f)
                path.cubicTo(w * 0.72f, h * 0.14f, w * 0.28f, h * 0.14f, w * 0.28f, h * 0.38f)
                path.lineTo(w * 0.28f, h * 0.74f)
                head.moveTo(w * 0.12f, h * 0.56f)
                head.lineTo(w * 0.28f, h * 0.78f)
                head.lineTo(w * 0.44f, h * 0.56f)
            }
            ManeuverType.ROUNDABOUT -> {
                drawCircle(
                    color = color,
                    radius = size.minDimension * 0.22f,
                    center = Offset(w * 0.5f, h * 0.48f),
                    style = Stroke(width = strokeW),
                )
                path.moveTo(w * 0.5f, h * 0.90f)
                path.lineTo(w * 0.5f, h * 0.70f)
                head.moveTo(w * 0.66f, h * 0.26f)
                head.lineTo(w * 0.86f, h * 0.26f)
                head.lineTo(w * 0.78f, h * 0.44f)
            }
            else -> Unit
        }

        drawPath(
            path = path,
            color = color.copy(alpha = 0.25f),
            style = Stroke(width = strokeW * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = head,
            color = Color.White,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun CompassRadarCanvas(
    bearingDeg: Float,
    isGpsLocked: Boolean,
    accent: Color,
    reducedAnimations: Boolean,
    modifier: Modifier = Modifier,
) {
    val sweepAngle = if (!reducedAnimations) {
        val transition = rememberInfiniteTransition(label = "radar_sweep")
        val deg by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "radar_deg",
        )
        deg
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        drawCircle(
            color = HudBorder.copy(alpha = 0.6f),
            radius = radius,
            center = center,
            style = Stroke(width = 2f),
        )
        drawCircle(
            color = HudBorder.copy(alpha = 0.35f),
            radius = radius * 0.58f,
            center = center,
            style = Stroke(width = 1.5f),
        )

        if (!isGpsLocked && !reducedAnimations) {
            rotate(degrees = sweepAngle, pivot = center) {
                drawLine(
                    color = accent.copy(alpha = 0.75f),
                    start = center,
                    end = Offset(center.x, center.y - radius),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Rotate compass needle to live GPS bearing
        rotate(degrees = if (isGpsLocked) bearingDeg else 0f, pivot = center) {
            val northPointer = Path().apply {
                moveTo(center.x, center.y - radius * 0.78f)
                lineTo(center.x + radius * 0.22f, center.y + radius * 0.1f)
                lineTo(center.x, center.y - radius * 0.06f)
                lineTo(center.x - radius * 0.22f, center.y + radius * 0.1f)
                close()
            }
            drawPath(northPointer, color = accent)
            val southTail = Path().apply {
                moveTo(center.x, center.y + radius * 0.68f)
                lineTo(center.x + radius * 0.18f, center.y + radius * 0.1f)
                lineTo(center.x - radius * 0.18f, center.y + radius * 0.1f)
                close()
            }
            drawPath(southTail, color = HudTextMuted.copy(alpha = 0.65f))
        }

        drawCircle(
            color = Color.White,
            radius = 5f,
            center = center,
        )
    }
}

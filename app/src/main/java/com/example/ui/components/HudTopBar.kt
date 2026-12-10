package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Brightness7
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GeoMath
import com.example.model.GpsFixStatus
import com.example.model.GpsTelemetry
import com.example.model.HudSettings
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.HudPanel
import com.example.ui.theme.HudTextMuted
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun HudTopBar(
    telemetry: GpsTelemetry,
    settings: HudSettings,
    onGpsBadgeClick: () -> Unit,
    onToggleMirror: () -> Unit,
    onToggleNightDim: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormatter = remember { SimpleDateFormat("EEE, dd MMM", Locale.getDefault()) }
    val dateObj = remember(nowMs / 60_000L) { Date(nowMs) }

    val (gpsLabel, gpsColor, gpsIcon) = when (telemetry.status) {
        GpsFixStatus.LOCKED -> Triple(
            "GPS LOCK · ${telemetry.satellitesUsed}/${telemetry.satellitesVisible}",
            HudEmerald,
            Icons.Rounded.GpsFixed,
        )
        GpsFixStatus.SEARCHING -> Triple(
            "SEARCHING · ${telemetry.satellitesVisible} SAT",
            HudAmber,
            Icons.Rounded.GpsNotFixed,
        )
        GpsFixStatus.PROVIDER_DISABLED -> Triple(
            "GPS OFF",
            HudCrimson,
            Icons.Rounded.GpsOff,
        )
        GpsFixStatus.PERMISSION_NEEDED -> Triple(
            "ALLOW GPS",
            HudAmber,
            Icons.Rounded.GpsOff,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(HudPanel.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
            .border(1.dp, HudBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left: Digital Clock & Date
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = timeFormatter.format(dateObj),
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = HudTextPrimary,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = dateFormatter.format(dateObj).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = HudTextSecondary,
            )
        }

        // Center: Live Compass Strip + GPS Lock Badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CompassStripPill(
                bearingDeg = telemetry.bearingDeg,
                hasLocation = telemetry.hasLocation,
                accent = settings.accentTheme.primary,
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(gpsColor.copy(alpha = 0.14f))
                    .border(1.dp, gpsColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onGpsBadgeClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("gps_status_badge"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = gpsIcon,
                    contentDescription = gpsLabel,
                    tint = gpsColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = gpsLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = gpsColor,
                )
            }
        }

        // Right: Mirror HUD, Night Dim, Settings
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = onToggleMirror,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .background(
                        if (settings.isHudMirrored) settings.accentTheme.primary.copy(alpha = 0.2f) else Color.Transparent,
                        CircleShape,
                    )
                    .testTag("mirror_hud_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flip,
                    contentDescription = "Mirror HUD for windshield reflection",
                    tint = if (settings.isHudMirrored) settings.accentTheme.primary else HudTextSecondary,
                )
            }
            IconButton(
                onClick = onToggleNightDim,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("night_dim_button"),
            ) {
                Icon(
                    imageVector = if (settings.isNightDimmed) Icons.Rounded.Brightness4 else Icons.Rounded.Brightness7,
                    contentDescription = "Toggle night dimmer",
                    tint = if (settings.isNightDimmed) HudAmber else HudTextSecondary,
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("open_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "HUD Settings",
                    tint = HudTextPrimary,
                )
            }
        }
    }
}

@Composable
private fun CompassStripPill(
    bearingDeg: Float,
    hasLocation: Boolean,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .background(Color(0xFF0A101B), RoundedCornerShape(12.dp))
            .border(1.dp, HudBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(
            modifier = Modifier
                .width(44.dp)
                .height(14.dp),
        ) {
            val step = size.width / 8f
            val shift = ((bearingDeg % 45f) / 45f) * step
            for (i in 0..8) {
                val x = (i * step - shift + size.width) % size.width
                val h = if (i % 2 == 0) size.height * 0.7f else size.height * 0.38f
                drawLine(
                    color = HudTextMuted.copy(alpha = 0.7f),
                    start = Offset(x, size.height),
                    end = Offset(x, size.height - h),
                    strokeWidth = 2f,
                )
            }
            // Center marker
            drawLine(
                color = accent,
                start = Offset(size.width / 2f, 0f),
                end = Offset(size.width / 2f, size.height),
                strokeWidth = 2.5f,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (hasLocation) {
                "${bearingDeg.toInt()}° ${GeoMath.cardinalDirection(bearingDeg)}"
            } else {
                "---°"
            },
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = accent,
        )
    }
}

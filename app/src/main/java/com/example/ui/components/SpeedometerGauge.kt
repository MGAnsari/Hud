package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GeoMath
import com.example.model.GpsTelemetry
import com.example.model.HudSettings
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.HudPanel
import com.example.ui.theme.HudTextMuted
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpeedometerGauge(
    telemetry: GpsTelemetry,
    settings: HudSettings,
    modifier: Modifier = Modifier,
) {
    val speedValue = settings.speedUnit.convertSpeed(telemetry.speedMps)
    val maxGauge = settings.speedUnit.maxGaugeSpeed()
    val targetProgress = (speedValue.toFloat() / maxGauge.toFloat()).coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = if (settings.reducedAnimations) {
            tween(durationMillis = 120)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "speed_progress",
    )

    val isOverLimit = settings.isSpeedAlertEnabled && speedValue >= settings.speedLimitAlert
    val isApproachingLimit =
        settings.isSpeedAlertEnabled && !isOverLimit && speedValue >= (settings.speedLimitAlert - 10)

    val activeArcColor by animateColorAsState(
        targetValue = when {
            isOverLimit -> HudCrimson
            isApproachingLimit -> HudAmber
            else -> settings.accentTheme.primary
        },
        animationSpec = tween(durationMillis = 250),
        label = "arc_color",
    )

    val pulseAlpha = if (isOverLimit && !settings.reducedAnimations) {
        val infiniteTransition = rememberInfiniteTransition(label = "overspeed_pulse")
        val alpha by infiniteTransition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse_alpha",
        )
        alpha
    } else {
        0.22f
    }

    Column(
        modifier = modifier
            .background(HudPanel.copy(alpha = 0.72f), RoundedCornerShape(24.dp))
            .border(
                width = 1.dp,
                color = if (isOverLimit) HudCrimson.copy(alpha = 0.75f) else HudBorder,
                shape = RoundedCornerShape(24.dp),
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 310.dp)
                .aspectRatio(1f, matchHeightConstraintsFirst = true),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
            ) {
                val strokeWidth = size.minDimension * 0.085f
                val arcInset = strokeWidth / 2f + 8f
                val arcSize = Size(size.width - arcInset * 2f, size.height - arcInset * 2f)
                val topLeft = Offset(arcInset, arcInset)
                val startAngle = 150f
                val totalSweep = 240f
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = arcSize.width / 2f

                // Outer faint cockpit track
                drawArc(
                    color = HudBorder.copy(alpha = 0.45f),
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                // Speed limit marker tick on the rim
                if (settings.isSpeedAlertEnabled) {
                    val limitRatio =
                        (settings.speedLimitAlert.toFloat() / maxGauge.toFloat()).coerceIn(0f, 1f)
                    val limitRad = Math.toRadians((startAngle + totalSweep * limitRatio).toDouble())
                    val innerR = radius - strokeWidth * 0.75f
                    val outerR = radius + strokeWidth * 0.75f
                    drawLine(
                        color = HudCrimson,
                        start = Offset(
                            center.x + (innerR * cos(limitRad)).toFloat(),
                            center.y + (innerR * sin(limitRad)).toFloat(),
                        ),
                        end = Offset(
                            center.x + (outerR * cos(limitRad)).toFloat(),
                            center.y + (outerR * sin(limitRad)).toFloat(),
                        ),
                        strokeWidth = 3.5f,
                        cap = StrokeCap.Round,
                    )
                }

                // Segmented scale tick marks (24 ticks, lightweight loop)
                val tickCount = 24
                val tickOuter = radius - strokeWidth * 0.95f
                val tickInnerMajor = tickOuter - strokeWidth * 0.65f
                val tickInnerMinor = tickOuter - strokeWidth * 0.35f
                for (i in 0..tickCount) {
                    val fraction = i.toFloat() / tickCount
                    val angleRad = Math.toRadians((startAngle + totalSweep * fraction).toDouble())
                    val isMajor = i % 4 == 0
                    val isLit = fraction <= animatedProgress && animatedProgress > 0.01f
                    val rStart = if (isMajor) tickInnerMajor else tickInnerMinor
                    drawLine(
                        color = if (isLit) activeArcColor else HudTextMuted.copy(alpha = 0.45f),
                        start = Offset(
                            center.x + (rStart * cos(angleRad)).toFloat(),
                            center.y + (rStart * sin(angleRad)).toFloat(),
                        ),
                        end = Offset(
                            center.x + (tickOuter * cos(angleRad)).toFloat(),
                            center.y + (tickOuter * sin(angleRad)).toFloat(),
                        ),
                        strokeWidth = if (isMajor) 3f else 1.5f,
                        cap = StrokeCap.Round,
                    )
                }

                // Soft hardware-friendly glow ring behind active sweep
                val activeSweep = totalSweep * animatedProgress
                if (activeSweep > 0.5f) {
                    drawArc(
                        color = activeArcColor.copy(alpha = pulseAlpha),
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth * 1.65f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = activeArcColor,
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                // Glowing tip dot at current speed angle
                val tipRad = Math.toRadians((startAngle + activeSweep).toDouble())
                val tipOffset = Offset(
                    center.x + (radius * cos(tipRad)).toFloat(),
                    center.y + (radius * sin(tipRad)).toFloat(),
                )
                drawCircle(
                    color = Color.White,
                    radius = strokeWidth * 0.36f,
                    center = tipOffset,
                )
            }

            // Center Speed Readout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Text(
                    text = speedValue.toString(),
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 68.sp,
                    lineHeight = 70.sp,
                    color = if (isOverLimit) HudCrimson else HudTextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("speed_value_text"),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = settings.speedUnit.label,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    letterSpacing = 2.sp,
                    color = activeArcColor,
                )
                if (isOverLimit) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "LIMIT ${settings.speedLimitAlert}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = HudCrimson,
                        modifier = Modifier
                            .background(HudCrimson.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }

        // Bottom Trip & Telemetry Pill Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TelemetryStatChip(
                label = "TRIP",
                value = GeoMath.formatTripDistance(telemetry.tripDistanceMeters, settings.speedUnit),
                modifier = Modifier.weight(1f),
            )
            TelemetryStatChip(
                label = "MAX",
                value = "${settings.speedUnit.convertSpeed(telemetry.maxSpeedMps)}",
                modifier = Modifier.weight(1f),
            )
            TelemetryStatChip(
                label = "AVG",
                value = "${settings.speedUnit.convertSpeed(telemetry.avgSpeedMps)}",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TelemetryStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(Color(0xFF0A101B), RoundedCornerShape(12.dp))
            .border(1.dp, HudBorder.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HudTextMuted,
        )
        Text(
            text = value,
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = HudTextSecondary,
            maxLines = 1,
        )
    }
}

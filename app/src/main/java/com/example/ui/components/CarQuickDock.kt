package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LauncherAppInfo
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudPanel
import com.example.ui.theme.HudPanelElevated
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.HudVoid

@Composable
fun CarQuickDock(
    accent: Color,
    dockApps: List<LauncherAppInfo>,
    onOpenAllApps: () -> Unit,
    onOpenDestinationPicker: () -> Unit,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onResetTrip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 640.dp
        val maxDockApps = if (isWide) 4 else 2

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HudPanel.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                .border(1.dp, HudBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Primary Launcher Button: All Apps
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent)
                    .clickable(onClick = onOpenAllApps)
                    .padding(horizontal = 14.dp)
                    .testTag("all_apps_button"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = "Open All Apps",
                    tint = HudVoid,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Apps",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HudVoid,
                )
            }

            // Route Search Shortcut
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(HudPanelElevated)
                    .border(1.dp, HudBorder, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenDestinationPicker)
                    .padding(horizontal = 12.dp)
                    .testTag("dock_route_button"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.NearMe,
                    contentDescription = "Navigate",
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
                if (isWide) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Route",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = HudTextPrimary,
                    )
                }
            }

            // Smart-discovered installed car apps
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                dockApps.take(maxDockApps).forEach { app ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0A101B))
                            .border(1.dp, HudBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .clickable { onLaunchApp(app) }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        if (isWide) {
                            if (app.icon != null) Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = HudTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Trip Odometer Reset
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(HudPanelElevated)
                    .border(1.dp, HudBorder, RoundedCornerShape(14.dp))
                    .clickable(onClick = onResetTrip)
                    .padding(horizontal = 12.dp)
                    .testTag("reset_trip_button"),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset trip",
                        tint = HudTextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    if (isWide) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Trip 0",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HudTextSecondary,
                        )
                    }
                }
            }
        }
    }
}

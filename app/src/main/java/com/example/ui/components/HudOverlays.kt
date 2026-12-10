package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DestinationCategory
import com.example.model.HudSettings
import com.example.model.LauncherAppInfo
import com.example.model.SavedDestination
import com.example.model.SearchPlaceResult
import com.example.model.SpeedUnit
import com.example.ui.theme.HudAccentTheme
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
import com.example.ui.theme.OrbitronFontFamily

@Composable
fun AppDrawerOverlay(
    apps: List<LauncherAppInfo>,
    appsLoaded: Boolean,
    searchQuery: String,
    isDefaultLauncher: Boolean,
    accent: Color,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onOpenHomeChooser: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filteredApps = if (searchQuery.isBlank()) {
        apps
    } else {
        val q = searchQuery.trim().lowercase()
        apps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HudVoid.copy(alpha = 0.96f))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Applications",
                style = MaterialTheme.typography.headlineMedium,
                color = HudTextPrimary,
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Filter installed apps...", color = HudTextMuted) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = accent)
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = HudBorder,
                    focusedTextColor = HudTextPrimary,
                    unfocusedTextColor = HudTextPrimary,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("app_search_input"),
            )

            if (!isDefaultLauncher) {
                Button(
                    onClick = onOpenHomeChooser,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HudPanelElevated,
                        contentColor = accent,
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Set Default Home")
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .background(HudPanelElevated, CircleShape)
                    .testTag("close_app_drawer_button"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close apps", tint = HudTextPrimary)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!appsLoaded) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = accent)
            }
        } else if (filteredApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No matching apps found on device",
                    style = MaterialTheme.typography.titleMedium,
                    color = HudTextSecondary,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    items = filteredApps,
                    key = { "${it.packageName}/${it.activityName}" },
                ) { app ->
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(HudPanel)
                            .border(1.dp, HudBorder, RoundedCornerShape(18.dp))
                            .clickable { onLaunchApp(app) }
                            .padding(horizontal = 10.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (app.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier.size(46.dp),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .background(accent.copy(alpha = 0.2f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = app.label.take(1).uppercase(),
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = HudTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DestinationPickerOverlay(
    query: String,
    searchResults: List<SearchPlaceResult>,
    savedDestinations: List<SavedDestination>,
    isSearching: Boolean,
    isRouting: Boolean,
    errorMessage: String?,
    hasGpsLocation: Boolean,
    accent: Color,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelectRoute: (name: String, lat: Double, lon: Double) -> Unit,
    onSavePlace: (SearchPlaceResult, DestinationCategory) -> Unit,
    onSaveCurrentSpot: (String, DestinationCategory) -> Unit,
    onDeleteSaved: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HudVoid.copy(alpha = 0.96f))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        "Search street, city, landmark, or lat,lon",
                        color = HudTextMuted,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = accent)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = HudBorder,
                    focusedTextColor = HudTextPrimary,
                    unfocusedTextColor = HudTextPrimary,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("destination_search_input"),
            )

            Button(
                onClick = onSearch,
                enabled = !isSearching && query.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = HudVoid,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(54.dp)
                    .testTag("search_destination_submit"),
            ) {
                if (isSearching) {
                    CircularProgressIndicator(
                        color = HudVoid,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("Find", fontWeight = FontWeight.Bold)
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .background(HudPanelElevated, CircleShape)
                    .testTag("close_destination_picker"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = HudTextPrimary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Offline GPS Spot Savers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { onSaveCurrentSpot("Home", DestinationCategory.HOME) },
                enabled = hasGpsLocation,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HudPanelElevated,
                    contentColor = HudTextPrimary,
                ),
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Rounded.Home, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Set Current as Home")
            }
            Button(
                onClick = { onSaveCurrentSpot("Work", DestinationCategory.WORK) },
                enabled = hasGpsLocation,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HudPanelElevated,
                    contentColor = HudTextPrimary,
                ),
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Rounded.Work, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Set Current as Work")
            }
            Button(
                onClick = { onSaveCurrentSpot("Parked Spot", DestinationCategory.FAVORITE) },
                enabled = hasGpsLocation,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HudPanelElevated,
                    contentColor = HudTextPrimary,
                ),
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = HudEmerald, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save GPS Pin")
            }
        }

        if (isRouting) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = accent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Calculating driving route...", color = accent)
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = errorMessage,
                color = HudAmber,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (searchResults.isNotEmpty()) {
                item {
                    Text(
                        text = "SEARCH RESULTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                    )
                }
                items(searchResults) { place ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(HudPanel)
                            .border(1.dp, HudBorder, RoundedCornerShape(16.dp))
                            .clickable { onSelectRoute(place.name, place.lat, place.lon) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = "Navigate to ${place.name}",
                            tint = accent,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = place.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = HudTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = place.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = HudTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { onSavePlace(place, DestinationCategory.FAVORITE) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = "Save favorite",
                                tint = HudTextSecondary,
                            )
                        }
                    }
                }
            }

            if (savedDestinations.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "SAVED DESTINATIONS",
                        style = MaterialTheme.typography.labelMedium,
                        color = HudTextSecondary,
                    )
                }
                items(savedDestinations, key = { it.id }) { dest ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(HudPanel)
                            .border(1.dp, HudBorder, RoundedCornerShape(16.dp))
                            .clickable { onSelectRoute(dest.name, dest.lat, dest.lon) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val icon = when (dest.category) {
                            DestinationCategory.HOME -> Icons.Rounded.Home
                            DestinationCategory.WORK -> Icons.Rounded.Work
                            DestinationCategory.FAVORITE -> Icons.Rounded.MyLocation
                        }
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dest.name, style = MaterialTheme.typography.titleMedium, color = HudTextPrimary)
                            Text(
                                dest.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = HudTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { onDeleteSaved(dest.id) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove saved destination",
                                tint = HudCrimson,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HudSettingsOverlay(
    settings: HudSettings,
    isDefaultLauncher: Boolean,
    isNavMirrorPermissionGranted: Boolean,
    onSetSpeedUnit: (SpeedUnit) -> Unit,
    onUpdateSpeedLimit: (Int, Boolean) -> Unit,
    onSelectAccent: (HudAccentTheme) -> Unit,
    onToggleMirror: () -> Unit,
    onToggleNightDim: () -> Unit,
    onSetMirrorExternalNav: (Boolean) -> Unit,
    onSetReducedAnimations: (Boolean) -> Unit,
    onOpenHomeChooser: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = settings.accentTheme.primary

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HudVoid.copy(alpha = 0.96f))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "HUD Cockpit Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = HudTextPrimary,
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .background(HudPanelElevated, CircleShape)
                    .testTag("close_settings_button"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close settings", tint = HudTextPrimary)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Default Car Launcher Card
            SettingCard(title = "Default Car Launcher") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDefaultLauncher) "ApexHUD is your Default Home" else "Set ApexHUD as Default Home App",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isDefaultLauncher) HudEmerald else HudTextPrimary,
                        )
                        Text(
                            text = "Opens automatically when pressing the Home button or booting the head unit.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HudTextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = onOpenHomeChooser,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = HudVoid,
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(if (isDefaultLauncher) "Change" else "Set Default", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Speed Units & Overspeed Alert
            SettingCard(title = "Speedometer & Speed Alert") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Speed Unit", style = MaterialTheme.typography.titleMedium, color = HudTextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpeedUnit.entries.forEach { unit ->
                            val selected = settings.speedUnit == unit
                            Button(
                                onClick = { onSetSpeedUnit(unit) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) accent else HudPanelElevated,
                                    contentColor = if (selected) HudVoid else HudTextPrimary,
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text(unit.label, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("Speed Limit Alert", style = MaterialTheme.typography.titleMedium, color = HudTextPrimary)
                        Text(
                            text = "${settings.speedLimitAlert} ${settings.speedUnit.label}",
                            fontFamily = OrbitronFontFamily,
                            fontSize = 18.sp,
                            color = if (settings.isSpeedAlertEnabled) HudCrimson else HudTextMuted,
                        )
                    }
                    Switch(
                        checked = settings.isSpeedAlertEnabled,
                        onCheckedChange = { onUpdateSpeedLimit(settings.speedLimitAlert, it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = HudVoid, checkedTrackColor = accent),
                    )
                }

                Slider(
                    value = settings.speedLimitAlert.toFloat(),
                    onValueChange = { onUpdateSpeedLimit(it.toInt(), settings.isSpeedAlertEnabled) },
                    valueRange = 30f..180f,
                    steps = 14,
                    enabled = settings.isSpeedAlertEnabled,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                )
            }

            // Cockpit Appearance & Hardware Optimization
            SettingCard(title = "HUD Visuals & Cortex-A7 Performance") {
                Text("Accent Color", style = MaterialTheme.typography.titleMedium, color = HudTextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HudAccentTheme.entries.forEach { theme ->
                        val selected = settings.accentTheme == theme
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.primary.copy(alpha = if (selected) 0.28f else 0.10f))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) theme.primary else HudBorder,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { onSelectAccent(theme) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = theme.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = theme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                ToggleSettingRow(
                    title = "Windshield Reflection Mirror",
                    subtitle = "Flips HUD vertically when projecting onto windshield glass",
                    checked = settings.isHudMirrored,
                    accent = accent,
                    onCheckedChange = { onToggleMirror() },
                )
                ToggleSettingRow(
                    title = "Night Cockpit Dimmer",
                    subtitle = "Reduces screen glare for night highway driving",
                    checked = settings.isNightDimmed,
                    accent = accent,
                    onCheckedChange = { onToggleNightDim() },
                )
                ToggleSettingRow(
                    title = "Cortex-A7 Eco Motion",
                    subtitle = "Reduces continuous pulse loops for maximum CPU & RAM headroom",
                    checked = settings.reducedAnimations,
                    accent = accent,
                    onCheckedChange = onSetReducedAnimations,
                )
            }

            // External Navigation Mirroring (Google Maps / Waze)
            SettingCard(title = "External Navigation Notification Mirror") {
                ToggleSettingRow(
                    title = "Mirror Google Maps / Waze Turns",
                    subtitle = "Displays active turn notifications on HUD when running Maps in background",
                    checked = settings.mirrorExternalNav,
                    accent = accent,
                    onCheckedChange = onSetMirrorExternalNav,
                )
                if (!isNavMirrorPermissionGranted) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onOpenNotificationAccessSettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HudPanelElevated,
                            contentColor = accent,
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Grant Notification Access")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(HudPanel, RoundedCornerShape(18.dp))
            .border(1.dp, HudBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = HudTextSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = HudTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = HudTextSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = HudVoid, checkedTrackColor = accent),
        )
    }
}

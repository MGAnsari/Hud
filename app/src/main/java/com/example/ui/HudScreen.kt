package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.model.HudSettings
import com.example.model.LauncherAppInfo
import com.example.model.SavedDestination
import com.example.model.SearchPlaceResult
import com.example.model.SpeedUnit
import com.example.ui.components.AppDrawerOverlay
import com.example.ui.components.CarQuickDock
import com.example.ui.components.DestinationPickerOverlay
import com.example.ui.components.HudSettingsOverlay
import com.example.ui.components.HudTopBar
import com.example.ui.components.NavigationHudPanel
import com.example.ui.components.SpeedometerGauge
import com.example.ui.theme.HudAccentTheme
import com.example.ui.theme.HudVoid
import com.example.viewmodel.HudOverlay
import com.example.viewmodel.HudUiState

@Composable
fun HudScreen(
    uiState: HudUiState,
    onRequestGpsOrOpenSettings: () -> Unit,
    onOpenOverlay: (HudOverlay) -> Unit,
    onCloseOverlay: () -> Unit,
    onLaunchApp: (LauncherAppInfo) -> Unit,
    onAppSearchChange: (String) -> Unit,
    onDestinationQueryChange: (String) -> Unit,
    onSearchDestinations: () -> Unit,
    onSelectRoute: (String, Double, Double) -> Unit,
    onStartSavedDestination: (SavedDestination) -> Unit,
    onSavePlace: (SearchPlaceResult, com.example.model.DestinationCategory) -> Unit,
    onSaveCurrentSpot: (String, com.example.model.DestinationCategory) -> Unit,
    onDeleteSaved: (String) -> Unit,
    onClearRoute: () -> Unit,
    onResetTrip: () -> Unit,
    onToggleMirror: () -> Unit,
    onToggleNightDim: () -> Unit,
    onSetSpeedUnit: (SpeedUnit) -> Unit,
    onUpdateSpeedLimit: (Int, Boolean) -> Unit,
    onSelectAccent: (HudAccentTheme) -> Unit,
    onSetMirrorExternalNav: (Boolean) -> Unit,
    onSetReducedAnimations: (Boolean) -> Unit,
    onOpenHomeChooser: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings: HudSettings = uiState.settings
    val accent = settings.accentTheme.primary

    // Intercept Back button cleanly when any overlay is open (crucial for default Home launcher)
    BackHandler(enabled = uiState.overlay != HudOverlay.NONE) {
        onCloseOverlay()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HudVoid)
            .drawBehind {
                // Subtle cockpit radial glow behind dashboard
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            settings.accentTheme.glow.copy(alpha = 0.22f),
                            HudVoid,
                        ),
                        center = Offset(size.width * 0.25f, size.height * 0.5f),
                        radius = size.maxDimension * 0.75f,
                    ),
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Main HUD Dashboard (supports vertical mirror flip for windshield reflection)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleY = if (settings.isHudMirrored) -1f else 1f
                }
                .padding(12.dp),
        ) {
            val isLandscape = maxWidth >= 600.dp && maxWidth > maxHeight

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HudTopBar(
                    telemetry = uiState.telemetry,
                    settings = settings,
                    onGpsBadgeClick = onRequestGpsOrOpenSettings,
                    onToggleMirror = onToggleMirror,
                    onToggleNightDim = onToggleNightDim,
                    onOpenSettings = { onOpenOverlay(HudOverlay.SETTINGS) },
                )

                if (isLandscape) {
                    // Optimized 1280x720 Head Unit Cockpit Split
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SpeedometerGauge(
                            telemetry = uiState.telemetry,
                            settings = settings,
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxHeight(),
                        )
                        NavigationHudPanel(
                            telemetry = uiState.telemetry,
                            settings = settings,
                            activeRoute = uiState.activeRoute,
                            mirroredAlert = uiState.mirroredNavAlert,
                            savedDestinations = uiState.savedDestinations,
                            onOpenDestinationPicker = { onOpenOverlay(HudOverlay.DESTINATION_PICKER) },
                            onStartSavedDestination = onStartSavedDestination,
                            onClearRoute = onClearRoute,
                            onRequestLocationPermission = onRequestGpsOrOpenSettings,
                            modifier = Modifier
                                .weight(0.55f)
                                .fillMaxHeight(),
                        )
                    }
                } else {
                    // Portrait Phone / Narrow Split Layout
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SpeedometerGauge(
                            telemetry = uiState.telemetry,
                            settings = settings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.52f),
                        )
                        NavigationHudPanel(
                            telemetry = uiState.telemetry,
                            settings = settings,
                            activeRoute = uiState.activeRoute,
                            mirroredAlert = uiState.mirroredNavAlert,
                            savedDestinations = uiState.savedDestinations,
                            onOpenDestinationPicker = { onOpenOverlay(HudOverlay.DESTINATION_PICKER) },
                            onStartSavedDestination = onStartSavedDestination,
                            onClearRoute = onClearRoute,
                            onRequestLocationPermission = onRequestGpsOrOpenSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.48f),
                        )
                    }
                }

                CarQuickDock(
                    accent = accent,
                    dockApps = uiState.dockApps,
                    onOpenAllApps = { onOpenOverlay(HudOverlay.APP_DRAWER) },
                    onOpenDestinationPicker = { onOpenOverlay(HudOverlay.DESTINATION_PICKER) },
                    onLaunchApp = onLaunchApp,
                    onResetTrip = onResetTrip,
                )
            }
        }

        // Night Dimmer Overlay (non-blocking light attenuation)
        if (settings.isNightDimmed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f)),
            )
        }

        // Overlays (App Drawer, Destination Picker, HUD Settings)
        AnimatedVisibility(
            visible = uiState.overlay == HudOverlay.APP_DRAWER,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            AppDrawerOverlay(
                apps = uiState.allApps,
                appsLoaded = uiState.appsLoaded,
                searchQuery = uiState.appSearchQuery,
                isDefaultLauncher = uiState.isDefaultLauncher,
                accent = accent,
                onSearchQueryChange = onAppSearchChange,
                onLaunchApp = onLaunchApp,
                onOpenHomeChooser = onOpenHomeChooser,
                onClose = onCloseOverlay,
            )
        }

        AnimatedVisibility(
            visible = uiState.overlay == HudOverlay.DESTINATION_PICKER,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            DestinationPickerOverlay(
                query = uiState.searchQuery,
                searchResults = uiState.searchResults,
                savedDestinations = uiState.savedDestinations,
                isSearching = uiState.isSearching,
                isRouting = uiState.isRouting,
                errorMessage = uiState.routeError,
                hasGpsLocation = uiState.telemetry.hasLocation,
                accent = accent,
                onQueryChange = onDestinationQueryChange,
                onSearch = onSearchDestinations,
                onSelectRoute = onSelectRoute,
                onSavePlace = onSavePlace,
                onSaveCurrentSpot = onSaveCurrentSpot,
                onDeleteSaved = onDeleteSaved,
                onClose = onCloseOverlay,
            )
        }

        AnimatedVisibility(
            visible = uiState.overlay == HudOverlay.SETTINGS,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            HudSettingsOverlay(
                settings = settings,
                isDefaultLauncher = uiState.isDefaultLauncher,
                isNavMirrorPermissionGranted = uiState.isNavMirrorPermissionGranted,
                onSetSpeedUnit = onSetSpeedUnit,
                onUpdateSpeedLimit = onUpdateSpeedLimit,
                onSelectAccent = onSelectAccent,
                onToggleMirror = onToggleMirror,
                onToggleNightDim = onToggleNightDim,
                onSetMirrorExternalNav = onSetMirrorExternalNav,
                onSetReducedAnimations = onSetReducedAnimations,
                onOpenHomeChooser = onOpenHomeChooser,
                onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                onClose = onCloseOverlay,
            )
        }
    }
}

package com.example

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.GpsFixStatus
import com.example.ui.HudScreen
import com.example.ui.theme.ApexHudTheme
import com.example.viewmodel.HudViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: HudViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Keep car HUD screen awake while driving
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            val locationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions(),
            ) {
                viewModel.refreshGpsStatus()
            }

            // Start GPS and request runtime permission on launch if needed
            LaunchedEffect(Unit) {
                viewModel.startGps()
                if (uiState.telemetry.status == GpsFixStatus.PERMISSION_NEEDED) {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                }
            }

            // Refresh GPS & system launcher flags whenever returning from Android Settings
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> viewModel.startGps()
                        Lifecycle.Event.ON_RESUME -> viewModel.refreshGpsStatus()
                        Lifecycle.Event.ON_STOP -> viewModel.stopGps()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            ApexHudTheme(accentTheme = uiState.settings.accentTheme) {
                HudScreen(
                    uiState = uiState,
                    onRequestGpsOrOpenSettings = {
                        when (uiState.telemetry.status) {
                            GpsFixStatus.PERMISSION_NEEDED -> {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            }
                            GpsFixStatus.PROVIDER_DISABLED -> {
                                runCatching {
                                    startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                }
                            }
                            else -> {
                                viewModel.refreshGpsStatus()
                            }
                        }
                    },
                    onOpenOverlay = viewModel::openOverlay,
                    onCloseOverlay = viewModel::closeOverlay,
                    onLaunchApp = viewModel::launchApp,
                    onAppSearchChange = viewModel::onAppSearchChange,
                    onDestinationQueryChange = viewModel::onDestinationQueryChange,
                    onSearchDestinations = viewModel::searchDestinations,
                    onSelectRoute = viewModel::startRouteTo,
                    onStartSavedDestination = { dest ->
                        viewModel.startRouteTo(dest.name, dest.lat, dest.lon)
                    },
                    onSavePlace = viewModel::savePlaceAsFavorite,
                    onSaveCurrentSpot = viewModel::saveCurrentLocationAs,
                    onDeleteSaved = viewModel::deleteSavedDestination,
                    onClearRoute = viewModel::clearRoute,
                    onResetTrip = viewModel::resetTrip,
                    onToggleMirror = viewModel::toggleHudMirrored,
                    onToggleNightDim = viewModel::toggleNightDimmed,
                    onSetSpeedUnit = viewModel::setSpeedUnit,
                    onUpdateSpeedLimit = viewModel::updateSpeedLimit,
                    onSelectAccent = viewModel::updateAccentTheme,
                    onSetMirrorExternalNav = viewModel::setMirrorExternalNav,
                    onSetReducedAnimations = viewModel::setReducedAnimations,
                    onOpenHomeChooser = {
                        runCatching {
                            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                        }
                    },
                    onOpenNotificationAccessSettings = {
                        runCatching {
                            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    },
                )
            }
        }
    }
}

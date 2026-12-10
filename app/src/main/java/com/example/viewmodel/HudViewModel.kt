package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GeoMath
import com.example.data.GpsLocationTracker
import com.example.data.HudPreferencesRepository
import com.example.data.LauncherAppsRepository
import com.example.data.NavigationRepository
import com.example.model.ActiveRoute
import com.example.model.AppCategoryHint
import com.example.model.DestinationCategory
import com.example.model.GpsTelemetry
import com.example.model.HudSettings
import com.example.model.LauncherAppInfo
import com.example.model.MirroredNavAlert
import com.example.model.SavedDestination
import com.example.model.SearchPlaceResult
import com.example.model.SpeedUnit
import com.example.service.HudNavNotificationService
import com.example.ui.theme.HudAccentTheme
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HudOverlay {
    NONE,
    APP_DRAWER,
    DESTINATION_PICKER,
    SETTINGS,
}

data class HudUiState(
    val telemetry: GpsTelemetry = GpsTelemetry(),
    val settings: HudSettings = HudSettings(),
    val activeRoute: ActiveRoute? = null,
    val mirroredNavAlert: MirroredNavAlert? = null,
    val savedDestinations: List<SavedDestination> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<SearchPlaceResult> = emptyList(),
    val isSearching: Boolean = false,
    val isRouting: Boolean = false,
    val routeError: String? = null,
    val overlay: HudOverlay = HudOverlay.NONE,
    val allApps: List<LauncherAppInfo> = emptyList(),
    val dockApps: List<LauncherAppInfo> = emptyList(),
    val appsLoaded: Boolean = false,
    val appSearchQuery: String = "",
    val isDefaultLauncher: Boolean = false,
    val isNavMirrorPermissionGranted: Boolean = false,
)

class HudViewModel(application: Application) : AndroidViewModel(application) {

    private val gpsTracker = GpsLocationTracker(application)
    private val prefsRepo = HudPreferencesRepository(application)
    private val navRepo = NavigationRepository(application)
    private val appsRepo = LauncherAppsRepository(application)

    private val _activeRoute = MutableStateFlow<ActiveRoute?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _searchResults = MutableStateFlow<List<SearchPlaceResult>>(emptyList())
    private val _isSearching = MutableStateFlow(false)
    private val _isRouting = MutableStateFlow(false)
    private val _routeError = MutableStateFlow<String?>(null)
    private val _overlay = MutableStateFlow(HudOverlay.NONE)
    private val _allApps = MutableStateFlow<List<LauncherAppInfo>>(emptyList())
    private val _dockApps = MutableStateFlow<List<LauncherAppInfo>>(emptyList())
    private val _appsLoaded = MutableStateFlow(false)
    private val _appSearchQuery = MutableStateFlow("")
    private val _isDefaultLauncher = MutableStateFlow(false)
    private val _isNavMirrorPermission = MutableStateFlow(false)

    private var searchJob: Job? = null

    private val navStateFlow = combine(
        _activeRoute,
        _searchQuery,
        _searchResults,
        _isSearching,
        _isRouting,
    ) { route, query, results, searching, routing ->
        NavSubState(route, query, results, searching, routing)
    }

    private val launcherStateFlow = combine(
        _overlay,
        _allApps,
        _dockApps,
        _appsLoaded,
        _appSearchQuery,
    ) { overlay, apps, dock, loaded, appQuery ->
        LauncherSubState(overlay, apps, dock, loaded, appQuery)
    }

    val uiState: StateFlow<HudUiState> = combine(
        gpsTracker.telemetry,
        prefsRepo.settingsFlow,
        prefsRepo.savedDestinationsFlow,
        navStateFlow,
        launcherStateFlow,
        HudNavNotificationService.activeExternalAlert,
        _routeError,
        _isDefaultLauncher,
        _isNavMirrorPermission,
    ) { values ->
        val telemetry = values[0] as GpsTelemetry
        val settings = values[1] as HudSettings
        @Suppress("UNCHECKED_CAST")
        val saved = values[2] as List<SavedDestination>
        val navSub = values[3] as NavSubState
        val launcherSub = values[4] as LauncherSubState
        val externalAlert = values[5] as MirroredNavAlert?
        val routeError = values[6] as String?
        val isDefaultHome = values[7] as Boolean
        val isNavListener = values[8] as Boolean

        HudUiState(
            telemetry = telemetry,
            settings = settings,
            activeRoute = navSub.route,
            mirroredNavAlert = if (settings.mirrorExternalNav) externalAlert else null,
            savedDestinations = saved,
            searchQuery = navSub.searchQuery,
            searchResults = navSub.searchResults,
            isSearching = navSub.isSearching,
            isRouting = navSub.isRouting,
            routeError = routeError,
            overlay = launcherSub.overlay,
            allApps = launcherSub.allApps,
            dockApps = launcherSub.dockApps,
            appsLoaded = launcherSub.appsLoaded,
            appSearchQuery = launcherSub.appSearchQuery,
            isDefaultLauncher = isDefaultHome,
            isNavMirrorPermissionGranted = isNavListener,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HudUiState(),
    )

    init {
        refreshSystemFlags()
        loadAppsIfNeeded()
        // Update active route progress whenever GPS location changes
        viewModelScope.launch {
            gpsTracker.telemetry.collect { telemetry ->
                if (telemetry.hasLocation) {
                    updateRouteProgress(telemetry)
                }
            }
        }
    }

    fun startGps() {
        gpsTracker.start()
        refreshSystemFlags()
    }

    fun stopGps() {
        gpsTracker.stop()
    }

    fun refreshGpsStatus() {
        gpsTracker.refreshStatus()
        refreshSystemFlags()
    }

    fun refreshSystemFlags() {
        _isDefaultLauncher.value = appsRepo.isDefaultHomeLauncher()
        _isNavMirrorPermission.value = HudNavNotificationService.isNotificationAccessEnabled(getApplication())
    }

    fun resetTrip() {
        gpsTracker.resetTrip()
    }

    fun openOverlay(overlay: HudOverlay) {
        _overlay.value = overlay
        if (overlay == HudOverlay.APP_DRAWER) {
            loadAppsIfNeeded()
        }
        if (overlay == HudOverlay.SETTINGS) {
            refreshSystemFlags()
        }
    }

    fun closeOverlay() {
        _overlay.value = HudOverlay.NONE
        _appSearchQuery.value = ""
        _routeError.value = null
    }

    fun onAppSearchChange(query: String) {
        _appSearchQuery.value = query
    }

    fun launchApp(app: LauncherAppInfo) {
        appsRepo.launchApp(app)
        _overlay.value = HudOverlay.NONE
    }

    fun onDestinationQueryChange(query: String) {
        _searchQuery.value = query
        _routeError.value = null
    }

    fun searchDestinations() {
        val query = _searchQuery.value.trim()
        if (query.isEmpty()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _isSearching.value = true
            _routeError.value = null
            val tel = gpsTracker.telemetry.value
            val results = navRepo.searchPlaces(
                query = query,
                biasLat = if (tel.hasLocation) tel.latitude else null,
                biasLon = if (tel.hasLocation) tel.longitude else null,
            )
            _searchResults.value = results
            if (results.isEmpty()) {
                _routeError.value = "No places found. Try a street, city, or lat,lon coordinates."
            }
            _isSearching.value = false
        }
    }

    fun startRouteTo(name: String, lat: Double, lon: Double) {
        val tel = gpsTracker.telemetry.value
        if (!tel.hasLocation) {
            _routeError.value = "Waiting for initial GPS fix before starting guidance."
            return
        }
        viewModelScope.launch {
            _isRouting.value = true
            _routeError.value = null
            val route = navRepo.fetchRoute(
                fromLat = tel.latitude,
                fromLon = tel.longitude,
                destinationName = name,
                toLat = lat,
                toLon = lon,
            )
            _activeRoute.value = route
            _isRouting.value = false
            _overlay.value = HudOverlay.NONE
            _searchResults.value = emptyList()
            _searchQuery.value = ""
        }
    }

    fun clearRoute() {
        _activeRoute.value = null
    }

    fun saveCurrentLocationAs(name: String, category: DestinationCategory) {
        val tel = gpsTracker.telemetry.value
        if (!tel.hasLocation) {
            _routeError.value = "Waiting for GPS lock to save current coordinates."
            return
        }
        viewModelScope.launch {
            prefsRepo.saveDestination(
                SavedDestination(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    subtitle = String.format("%.4f, %.4f", tel.latitude, tel.longitude),
                    lat = tel.latitude,
                    lon = tel.longitude,
                    category = category,
                )
            )
        }
    }

    fun savePlaceAsFavorite(place: SearchPlaceResult, category: DestinationCategory) {
        viewModelScope.launch {
            prefsRepo.saveDestination(
                SavedDestination(
                    id = UUID.randomUUID().toString(),
                    name = when (category) {
                        DestinationCategory.HOME -> "Home"
                        DestinationCategory.WORK -> "Work"
                        DestinationCategory.FAVORITE -> place.name
                    },
                    subtitle = place.displayName,
                    lat = place.lat,
                    lon = place.lon,
                    category = category,
                )
            )
        }
    }

    fun deleteSavedDestination(id: String) {
        viewModelScope.launch {
            prefsRepo.removeSavedDestination(id)
        }
    }

    fun setSpeedUnit(unit: SpeedUnit) {
        viewModelScope.launch { prefsRepo.updateSpeedUnit(unit) }
    }

    fun updateSpeedLimit(limit: Int, enabled: Boolean) {
        viewModelScope.launch { prefsRepo.updateSpeedLimit(limit, enabled) }
    }

    fun toggleHudMirrored() {
        viewModelScope.launch { prefsRepo.toggleHudMirrored() }
    }

    fun toggleNightDimmed() {
        viewModelScope.launch { prefsRepo.toggleNightDimmed() }
    }

    fun updateAccentTheme(theme: HudAccentTheme) {
        viewModelScope.launch { prefsRepo.updateAccentTheme(theme) }
    }

    fun setMirrorExternalNav(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setMirrorExternalNav(enabled) }
    }

    fun setReducedAnimations(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setReducedAnimations(enabled) }
    }

    private fun loadAppsIfNeeded() {
        if (_appsLoaded.value) return
        viewModelScope.launch {
            val apps = appsRepo.loadLaunchableApps()
            _allApps.value = apps
            _dockApps.value = selectSmartDockApps(apps)
            _appsLoaded.value = true
        }
    }

    private fun selectSmartDockApps(apps: List<LauncherAppInfo>): List<LauncherAppInfo> {
        val picked = mutableListOf<LauncherAppInfo>()
        val categories = listOf(
            AppCategoryHint.NAV,
            AppCategoryHint.MEDIA,
            AppCategoryHint.COMM,
            AppCategoryHint.SYSTEM,
        )
        categories.forEach { cat ->
            apps.firstOrNull { it.categoryHint == cat && it !in picked }?.let { picked.add(it) }
        }
        if (picked.size < 4) {
            apps.filter { it !in picked }.take(4 - picked.size).forEach { picked.add(it) }
        }
        return picked
    }

    private fun updateRouteProgress(telemetry: GpsTelemetry) {
        _activeRoute.update { current ->
            if (current == null || current.arrived) return@update current
            val distToDest = GeoMath.distanceMeters(
                telemetry.latitude,
                telemetry.longitude,
                current.destinationLat,
                current.destinationLon,
            )
            if (distToDest < 35.0) {
                return@update current.copy(
                    distanceToNextTurnMeters = 0.0,
                    remainingDistanceMeters = 0.0,
                    remainingDurationSeconds = 0.0,
                    arrived = true,
                )
            }

            if (current.isDirectBearingFallback) {
                val speedForEta = maxOf(telemetry.speedMps.toDouble(), 11.1)
                return@update current.copy(
                    distanceToNextTurnMeters = distToDest,
                    remainingDistanceMeters = distToDest,
                    remainingDurationSeconds = distToDest / speedForEta,
                )
            }

            // Find closest upcoming step or advance when within 38m of maneuver point
            var idx = current.currentStepIndex.coerceIn(0, current.steps.lastIndex)
            while (idx < current.steps.lastIndex) {
                val step = current.steps[idx]
                val distToManeuver = GeoMath.distanceMeters(
                    telemetry.latitude,
                    telemetry.longitude,
                    step.maneuverLat,
                    step.maneuverLon,
                )
                val nextStep = current.steps[idx + 1]
                val distToNextManeuver = GeoMath.distanceMeters(
                    telemetry.latitude,
                    telemetry.longitude,
                    nextStep.maneuverLat,
                    nextStep.maneuverLon,
                )
                if (distToNextManeuver < 38.0 || (idx == 0 && distToManeuver < 25.0)) {
                    idx++
                } else {
                    break
                }
            }

            val targetStep = current.steps.getOrNull(idx + 1) ?: current.steps[idx]
            val distToTurn = GeoMath.distanceMeters(
                telemetry.latitude,
                telemetry.longitude,
                targetStep.maneuverLat,
                targetStep.maneuverLon,
            )

            var remainingDist = distToTurn
            var remainingDur = (distToTurn / maxOf(telemetry.speedMps.toDouble(), 11.1))
            for (i in (idx + 1) until current.steps.size) {
                remainingDist += current.steps[i].distanceMeters
                remainingDur += current.steps[i].durationSeconds
            }

            current.copy(
                currentStepIndex = idx,
                distanceToNextTurnMeters = distToTurn,
                remainingDistanceMeters = remainingDist,
                remainingDurationSeconds = remainingDur,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        gpsTracker.stop()
    }

    private data class NavSubState(
        val route: ActiveRoute?,
        val searchQuery: String,
        val searchResults: List<SearchPlaceResult>,
        val isSearching: Boolean,
        val isRouting: Boolean,
    )

    private data class LauncherSubState(
        val overlay: HudOverlay,
        val allApps: List<LauncherAppInfo>,
        val dockApps: List<LauncherAppInfo>,
        val appsLoaded: Boolean,
        val appSearchQuery: String,
    )
}

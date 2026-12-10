package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DestinationCategory
import com.example.model.HudSettings
import com.example.model.SavedDestination
import com.example.model.SpeedUnit
import com.example.ui.theme.HudAccentTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.hudDataStore: DataStore<Preferences> by preferencesDataStore(name = "apex_hud_prefs")

class HudPreferencesRepository(private val context: Context) {

    private object Keys {
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
        val SPEED_LIMIT_ALERT = intPreferencesKey("speed_limit_alert")
        val SPEED_ALERT_ENABLED = booleanPreferencesKey("speed_alert_enabled")
        val HUD_MIRRORED = booleanPreferencesKey("hud_mirrored")
        val NIGHT_DIMMED = booleanPreferencesKey("night_dimmed")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val MIRROR_EXTERNAL_NAV = booleanPreferencesKey("mirror_external_nav")
        val REDUCED_ANIMATIONS = booleanPreferencesKey("reduced_animations")
        val SAVED_DESTINATIONS = stringPreferencesKey("saved_destinations_json")
    }

    val settingsFlow: Flow<HudSettings> = context.hudDataStore.data.map { prefs ->
        HudSettings(
            speedUnit = prefs[Keys.SPEED_UNIT]?.let {
                runCatching { SpeedUnit.valueOf(it) }.getOrNull()
            } ?: SpeedUnit.KMH,
            speedLimitAlert = prefs[Keys.SPEED_LIMIT_ALERT] ?: 100,
            isSpeedAlertEnabled = prefs[Keys.SPEED_ALERT_ENABLED] ?: true,
            isHudMirrored = prefs[Keys.HUD_MIRRORED] ?: false,
            isNightDimmed = prefs[Keys.NIGHT_DIMMED] ?: false,
            accentTheme = prefs[Keys.ACCENT_THEME]?.let {
                runCatching { HudAccentTheme.valueOf(it) }.getOrNull()
            } ?: HudAccentTheme.ELECTRIC_CYAN,
            mirrorExternalNav = prefs[Keys.MIRROR_EXTERNAL_NAV] ?: true,
            reducedAnimations = prefs[Keys.REDUCED_ANIMATIONS] ?: false,
        )
    }

    val savedDestinationsFlow: Flow<List<SavedDestination>> = context.hudDataStore.data.map { prefs ->
        parseSavedDestinations(prefs[Keys.SAVED_DESTINATIONS])
    }

    suspend fun updateSpeedUnit(unit: SpeedUnit) {
        context.hudDataStore.edit { prefs ->
            prefs[Keys.SPEED_UNIT] = unit.name
        }
    }

    suspend fun updateSpeedLimit(limit: Int, enabled: Boolean) {
        context.hudDataStore.edit { prefs ->
            prefs[Keys.SPEED_LIMIT_ALERT] = limit.coerceIn(30, 200)
            prefs[Keys.SPEED_ALERT_ENABLED] = enabled
        }
    }

    suspend fun toggleHudMirrored() {
        context.hudDataStore.edit { prefs ->
            prefs[Keys.HUD_MIRRORED] = !(prefs[Keys.HUD_MIRRORED] ?: false)
        }
    }

    suspend fun toggleNightDimmed() {
        context.hudDataStore.edit { prefs ->
            prefs[Keys.NIGHT_DIMMED] = !(prefs[Keys.NIGHT_DIMMED] ?: false)
        }
    }

    suspend fun updateAccentTheme(theme: HudAccentTheme) {
        context.hudDataStore.edit { prefs ->
            prefs[Keys.ACCENT_THEME] = theme.name
        }
    }

    suspend fun setMirrorExternalNav(enabled: Boolean) {
        context.hudDataStore.edit { prefs ->
            prefs[Keys.MIRROR_EXTERNAL_NAV] = enabled
        }
    }

    suspend fun setReducedAnimations(enabled: Boolean) {
        context.hudDataStore.edit { prefs ->
            prefs[Keys.REDUCED_ANIMATIONS] = enabled
        }
    }

    suspend fun saveDestination(destination: SavedDestination) {
        context.hudDataStore.edit { prefs ->
            val current = parseSavedDestinations(prefs[Keys.SAVED_DESTINATIONS]).toMutableList()
            if (destination.category == DestinationCategory.HOME || destination.category == DestinationCategory.WORK) {
                current.removeAll { it.category == destination.category }
            } else {
                current.removeAll { it.id == destination.id }
            }
            current.add(0, destination)
            val trimmed = current.take(10)
            prefs[Keys.SAVED_DESTINATIONS] = encodeSavedDestinations(trimmed)
        }
    }

    suspend fun removeSavedDestination(id: String) {
        context.hudDataStore.edit { prefs ->
            val current = parseSavedDestinations(prefs[Keys.SAVED_DESTINATIONS])
                .filterNot { it.id == id }
            prefs[Keys.SAVED_DESTINATIONS] = encodeSavedDestinations(current)
        }
    }

    private fun parseSavedDestinations(raw: String?): List<SavedDestination> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        SavedDestination(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            subtitle = obj.optString("subtitle", ""),
                            lat = obj.getDouble("lat"),
                            lon = obj.getDouble("lon"),
                            category = runCatching {
                                DestinationCategory.valueOf(obj.optString("category", "FAVORITE"))
                            }.getOrDefault(DestinationCategory.FAVORITE),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeSavedDestinations(items: List<SavedDestination>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("subtitle", item.subtitle)
                    put("lat", item.lat)
                    put("lon", item.lon)
                    put("category", item.category.name)
                }
            )
        }
        return array.toString()
    }
}

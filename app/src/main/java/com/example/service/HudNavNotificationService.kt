package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.model.ManeuverType
import com.example.model.MirroredNavAlert
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HudNavNotificationService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (pkg !in SUPPORTED_NAV_PACKAGES) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

        val combined = "$title $text $subText".trim()
        if (combined.isBlank()) return

        val sourceLabel = when (pkg) {
            "com.google.android.apps.maps" -> "Google Maps"
            "com.waze" -> "Waze"
            else -> "Navigation"
        }

        _activeExternalAlert.value = MirroredNavAlert(
            sourceApp = sourceLabel,
            title = title.ifBlank { subText.ifBlank { sourceLabel } },
            text = text.ifBlank { subText },
            maneuverType = inferManeuverFromText(combined),
            timestampMs = System.currentTimeMillis(),
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (pkg in SUPPORTED_NAV_PACKAGES) {
            _activeExternalAlert.value = null
        }
    }

    companion object {
        private val SUPPORTED_NAV_PACKAGES = setOf(
            "com.google.android.apps.maps",
            "com.waze",
            "net.osmand",
            "net.osmand.plus",
        )

        private val _activeExternalAlert = MutableStateFlow<MirroredNavAlert?>(null)
        val activeExternalAlert: StateFlow<MirroredNavAlert?> = _activeExternalAlert.asStateFlow()

        fun isNotificationAccessEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
            val flat = ComponentName(context, HudNavNotificationService::class.java).flattenToString()
            return enabled.contains(flat)
        }

        private fun inferManeuverFromText(raw: String): ManeuverType {
            val lower = raw.lowercase()
            return when {
                lower.contains("u-turn") || lower.contains("uturn") -> ManeuverType.UTURN
                lower.contains("roundabout") || lower.contains("traffic circle") -> ManeuverType.ROUNDABOUT
                lower.contains("sharp left") -> ManeuverType.SHARP_LEFT
                lower.contains("slight left") || lower.contains("keep left") -> ManeuverType.SLIGHT_LEFT
                lower.contains("left") -> ManeuverType.TURN_LEFT
                lower.contains("sharp right") -> ManeuverType.SHARP_RIGHT
                lower.contains("slight right") || lower.contains("keep right") -> ManeuverType.SLIGHT_RIGHT
                lower.contains("right") -> ManeuverType.TURN_RIGHT
                lower.contains("merge") -> ManeuverType.MERGE
                lower.contains("arrive") || lower.contains("destination") -> ManeuverType.ARRIVE
                else -> ManeuverType.STRAIGHT
            }
        }
    }
}

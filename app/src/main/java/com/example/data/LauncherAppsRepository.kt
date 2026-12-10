package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.AppCategoryHint
import com.example.model.LauncherAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LauncherAppsRepository(private val context: Context) {

    // Bounded icon size (96px) keeps memory tiny on 1GB RAM ARM Cortex-A7 head units
    private val maxIconPx = 96

    suspend fun loadLaunchableApps(): List<LauncherAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
        val selfPkg = context.packageName

        resolveInfos
            .asSequence()
            .filter { it.activityInfo?.packageName != null && it.activityInfo.packageName != selfPkg }
            .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val cls = info.activityInfo.name
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                val iconBitmap = runCatching {
                    val drawable = info.loadIcon(pm)
                    drawableToSmallBitmap(drawable)
                }.getOrNull()?.asImageBitmap()

                LauncherAppInfo(
                    packageName = pkg,
                    activityName = cls,
                    label = label,
                    icon = iconBitmap,
                    categoryHint = classifyApp(pkg, label),
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun launchApp(app: LauncherAppInfo): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                val fallback = context.packageManager.getLaunchIntentForPackage(app.packageName)
                if (fallback != null) {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
    }

    fun isDefaultHomeLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    private fun drawableToSmallBitmap(drawable: Drawable): Bitmap {
        val width = drawable.intrinsicWidth.takeIf { it in 1..maxIconPx } ?: maxIconPx
        val height = drawable.intrinsicHeight.takeIf { it in 1..maxIconPx } ?: maxIconPx
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun classifyApp(pkg: String, label: String): AppCategoryHint {
        val lower = "$pkg $label".lowercase()
        return when {
            lower.contains("map") || lower.contains("waze") || lower.contains("navi") ||
                lower.contains("osmand") || lower.contains("sygic") -> AppCategoryHint.NAV
            lower.contains("music") || lower.contains("spotify") || lower.contains("radio") ||
                lower.contains("audio") || lower.contains("player") || lower.contains("vlc") -> AppCategoryHint.MEDIA
            lower.contains("dialer") || lower.contains("phone") || lower.contains("bluetooth") ||
                lower.contains("contacts") || lower.contains("telecom") -> AppCategoryHint.COMM
            lower.contains("settings") || lower.contains("car") -> AppCategoryHint.SYSTEM
            else -> AppCategoryHint.OTHER
        }
    }
}

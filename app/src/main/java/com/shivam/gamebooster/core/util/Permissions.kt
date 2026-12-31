package com.shivam.gamebooster.core.util

import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat

object Permissions {
    fun canOverlay(c: Context) = Settings.canDrawOverlays(c)
    fun canWriteSettings(c: Context) = Settings.System.canWrite(c)
    fun hasDndAccess(c: Context): Boolean =
        (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).isNotificationPolicyAccessGranted
    fun hasUsageAccess(c: Context): Boolean {
        val ops = c.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }
    fun hasNotificationPermission(c: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    fun isIgnoringBatteryOptimizations(c: Context): Boolean =
        (c.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(c.packageName)

    fun overlayIntent(c: Context) = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + c.packageName))
    fun writeSettingsIntent(c: Context) = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + c.packageName))
    fun dndIntent() = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
    fun usageIntent() = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    fun appSettingsIntent(c: Context) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.packageName))
    fun batteryOptIntent(c: Context) = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + c.packageName))
}

object FocusController {
    private var previousFilter: Int? = null
    private var previousBrightness: Int? = null
    private var previousBrightnessMode: Int? = null

    fun applyDnd(c: Context, enable: Boolean): Boolean {
        if (!Permissions.hasDndAccess(c)) return false
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (enable) {
            if (previousFilter == null) previousFilter = nm.currentInterruptionFilter
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        } else restoreDnd(c)
        return true
    }
    fun restoreDnd(c: Context) {
        if (!Permissions.hasDndAccess(c)) return
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.setInterruptionFilter(previousFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL)
        previousFilter = null
    }
    fun applyBrightness(c: Context, percent: Int): Boolean {
        if (!Permissions.canWriteSettings(c)) return false
        val resolver = c.contentResolver
        if (previousBrightness == null) {
            previousBrightness = runCatching { Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS) }.getOrNull()
            previousBrightnessMode = runCatching { Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE) }.getOrNull()
        }
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, (percent.coerceIn(5, 100) * 255 / 100))
        return true
    }
    fun restoreBrightness(c: Context) {
        if (!Permissions.canWriteSettings(c)) return
        val resolver = c.contentResolver
        previousBrightness?.let { Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, it) }
        previousBrightnessMode?.let { Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, it) }
        previousBrightness = null; previousBrightnessMode = null
    }
    fun restoreAll(c: Context) { restoreDnd(c); restoreBrightness(c) }
}

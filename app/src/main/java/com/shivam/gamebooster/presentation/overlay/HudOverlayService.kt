package com.shivam.gamebooster.presentation.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.shivam.gamebooster.core.di.AppContainer
import com.shivam.gamebooster.domain.model.HudSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/**
 * Shared helpers for the two overlay foreground services (HUD + crosshair).
 * Plain Android Views only — no Compose inside services, for reliability.
 */
internal object OverlaySupport {

    fun dp(context: Context, value: Float): Int =
        (value * context.resources.displayMetrics.density).roundToInt()

    fun ensureChannel(context: Context, channelId: String, name: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(channelId) == null) {
            val channel = NotificationChannel(channelId, name, NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shown while an on-screen overlay is running. Tap Stop to turn it off."
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun notification(
        context: Context,
        channelId: String,
        title: String,
        text: String,
        stopAction: String,
        stopRequestCode: Int,
        serviceClass: Class<out Service>
    ): Notification {
        val stopIntent = Intent(context, serviceClass).setAction(stopAction)
        val stopPending = PendingIntent.getService(
            context, stopRequestCode, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentPending = launchIntent?.let {
            PendingIntent.getActivity(
                context, stopRequestCode + 100, it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentPending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPending)
            .build()
    }

    /**
     * API 34+ requires an explicit foreground-service type. We use specialUse
     * (declared in the manifest with PROPERTY_SPECIAL_USE_FGS_SUBTYPE) because
     * a user-started game overlay does not fit the other FGS categories.
     */
    fun startForegroundCompat(service: Service, notificationId: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= 34) {
            service.startForeground(
                notificationId, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            service.startForeground(notificationId, notification)
        }
    }

    fun overlayParams(width: Int, height: Int, gravity: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            width, height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply { this.gravity = gravity }

    /**
     * Starts an overlay service if the "draw over other apps" permission is
     * granted. Returns false (without crashing) when permission is missing or
     * Android refuses the foreground-service start, e.g.
     * ForegroundServiceStartNotAllowedException when started from background
     * on API 31+.
     */
    fun tryStart(context: Context, serviceClass: Class<out Service>): Boolean {
        if (!Settings.canDrawOverlays(context)) return false
        return try {
            ContextCompat.startForegroundService(context, Intent(context, serviceClass))
            true
        } catch (e: Exception) {
            // Includes ForegroundServiceStartNotAllowedException (API 31+) and
            // SecurityException on OEM builds. Caller shows a friendly message.
            false
        }
    }

    fun tryStop(context: Context, serviceClass: Class<out Service>) {
        try {
            context.stopService(Intent(context, serviceClass))
        } catch (e: Exception) {
            // Service was not running; nothing to do.
        }
    }
}

/**
 * Floating HUD pill shown on top of a game: battery, temperature, RAM in use,
 * screen refresh rate, a quick ping check and a session timer.
 *
 * The window is FLAG_NOT_TOUCHABLE, so every game touch passes straight
 * through it. That also means it cannot be dragged — position comes from the
 * X/Y sliders in HudSettingsScreen. Settings are collected live from
 * DataStore, so slider/toggle changes apply to the running overlay without a
 * service restart.
 *
 * START_NOT_STICKY on purpose: if the process dies we do not want a zombie
 * overlay reappearing later without the user asking for it.
 */
class HudOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var container: AppContainer? = null
    private var windowManager: WindowManager? = null
    private var hudView: TextView? = null
    private var settings: HudSettings = HudSettings()
    private var startedAtElapsed: Long = 0L
    private var lastPingMs: Int = -1
    private var pingJob: Job? = null
    private var destroyed = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        startedAtElapsed = SystemClock.elapsedRealtime()
        container = AppContainer(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        // Must call startForeground promptly after startForegroundService(),
        // even if we are about to stop because permission was revoked.
        OverlaySupport.ensureChannel(this, CHANNEL_ID, "HUD overlay")
        val notification = OverlaySupport.notification(
            context = this,
            channelId = CHANNEL_ID,
            title = "HUD is on",
            text = "Showing battery, temperature and more on top of your game.",
            stopAction = ACTION_STOP,
            stopRequestCode = 2001,
            serviceClass = HudOverlayService::class.java
        )
        try {
            OverlaySupport.startForegroundCompat(this, NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            stopSelf()
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        observeSettings()
        startTicker()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        destroyed = true
        isRunning = false
        pingJob?.cancel()
        scope.cancel()
        hudView?.let { view ->
            try {
                windowManager?.removeViewImmediate(view)
            } catch (e: Exception) {
                // View was already detached (e.g. permission revoked).
            }
        }
        hudView = null
        super.onDestroy()
    }

    private fun observeSettings() {
        val prefs = container?.prefs ?: return
        scope.launch {
            // Show the pill quickly even if DataStore is slow; fall back to
            // defaults, then keep applying live updates from the flow.
            val initial = withTimeoutOrNull(1_500) {
                runCatching { prefs.prefs.first() }.getOrNull()
            }
            if (!destroyed) applySettings(initial?.hud ?: HudSettings())
            runCatching {
                prefs.prefs.collect { userPrefs ->
                    if (!destroyed) applySettings(userPrefs.hud)
                }
            }
        }
    }

    private fun applySettings(newSettings: HudSettings) {
        settings = newSettings
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        val wm = windowManager ?: return
        val view = hudView ?: createHudView().also { created ->
            hudView = created
            try {
                wm.addView(created, layoutParamsFor(newSettings))
            } catch (e: Exception) {
                // BadTokenException if permission was revoked in between.
                hudView = null
                stopSelf()
                return
            }
        }
        view.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            (12f * newSettings.sizePercent.coerceIn(50, 200) / 100f)
        )
        val padH = OverlaySupport.dp(this, 12f * newSettings.sizePercent / 100f)
        val padV = OverlaySupport.dp(this, 6f * newSettings.sizePercent / 100f)
        view.setPadding(padH, padV, padH, padV)
        try {
            wm.updateViewLayout(view, layoutParamsFor(newSettings))
        } catch (e: Exception) {
            // View detached underneath us; next tick/permission check stops us.
        }
        updateText()
    }

    private fun layoutParamsFor(s: HudSettings): WindowManager.LayoutParams {
        val metrics = resources.displayMetrics
        // Keep the pill on screen even if sliders were set on a bigger display.
        val maxX = (metrics.widthPixels - OverlaySupport.dp(this, 80f)).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - OverlaySupport.dp(this, 40f)).coerceAtLeast(0)
        return OverlaySupport.overlayParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START
        ).apply {
            x = OverlaySupport.dp(this@HudOverlayService, s.positionX.toFloat()).coerceIn(0, maxX)
            y = OverlaySupport.dp(this@HudOverlayService, s.positionY.toFloat()).coerceIn(0, maxY)
            alpha = (s.opacityPercent.coerceIn(10, 100)) / 100f
        }
    }

    private fun createHudView(): TextView = TextView(this).apply {
        typeface = Typeface.MONOSPACE
        setTextColor(Color.parseColor("#E8FFF0"))
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = OverlaySupport.dp(this@HudOverlayService, 999f).toFloat()
            setColor(Color.parseColor("#D90B0F14"))
            setStroke(
                OverlaySupport.dp(this@HudOverlayService, 1f).coerceAtLeast(1),
                Color.parseColor("#663DFF7A")
            )
        }
        text = "HUD"
    }

    private fun startTicker() {
        scope.launch {
            var tick = 0
            while (isActive && !destroyed) {
                if (!Settings.canDrawOverlays(this@HudOverlayService)) {
                    // User revoked "draw over other apps" while running.
                    stopSelf()
                    break
                }
                updateText()
                if (settings.showPing && tick % 5 == 0) measurePing()
                tick++
                delay(1_000)
            }
        }
    }

    private fun measurePing() {
        if (pingJob?.isActive == true) return
        val ping = container?.ping ?: return
        pingJob = scope.launch {
            // One quick TCP connect check (~every 5s). This measures the
            // connection to a public server, not the game server.
            val result = runCatching { ping.measure(1) }.getOrNull()
            lastPingMs = result?.avgMs ?: -1
            if (!destroyed) updateText()
        }
    }

    private fun updateText() {
        val view = hudView ?: return
        val s = settings
        val parts = mutableListOf<String>()
        val needsSnapshot = s.showBattery || s.showTemp || s.showRam || s.showRefresh
        val snapshot = if (needsSnapshot) {
            runCatching { container?.device?.snapshot() }.getOrNull()
        } else {
            null
        }
        if (s.showBattery) {
            val pct = snapshot?.batteryPercent ?: -1
            parts += if (pct >= 0) "BAT $pct%" else "BAT --%"
        }
        if (s.showTemp) {
            val temp = snapshot?.batteryTempC ?: -1f
            parts += if (temp > 0f) "${temp.roundToInt()}°C" else "--°C"
        }
        if (s.showRam) {
            parts += "RAM ${snapshot?.ramUsedPercent ?: 0}%"
        }
        if (s.showRefresh) {
            // Screen refresh rate, not game FPS — labelled Hz, explained in UI.
            val hz = snapshot?.refreshRateHz ?: 60f
            parts += "${hz.roundToInt()}Hz"
        }
        if (s.showPing) {
            parts += if (lastPingMs > 0) "${lastPingMs}ms" else "--ms"
        }
        if (s.showTimer) {
            parts += formatTimer(SystemClock.elapsedRealtime() - startedAtElapsed)
        }
        view.text = if (parts.isEmpty()) "HUD" else parts.joinToString("  ·  ")
    }

    private fun formatTimer(elapsedMs: Long): String {
        val totalSeconds = (elapsedMs / 1_000).coerceAtLeast(0)
        val hours = totalSeconds / 3_600
        val minutes = (totalSeconds % 3_600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }

    companion object {
        private const val CHANNEL_ID = "hud_overlay"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.shivam.gamebooster.action.STOP_HUD"

        /** True while the service process instance is alive. UI polls this. */
        @Volatile
        var isRunning: Boolean = false

        /** Returns false if overlay permission is missing or start is refused. */
        fun start(context: Context): Boolean =
            OverlaySupport.tryStart(context, HudOverlayService::class.java)

        fun stop(context: Context) =
            OverlaySupport.tryStop(context, HudOverlayService::class.java)
    }
}

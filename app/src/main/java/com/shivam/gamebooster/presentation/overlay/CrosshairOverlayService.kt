package com.shivam.gamebooster.presentation.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.shivam.gamebooster.core.di.AppContainer
import com.shivam.gamebooster.domain.model.CrosshairSettings
import com.shivam.gamebooster.domain.model.CrosshairStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Centred crosshair marker drawn on top of a game.
 *
 * It is only a visual marker: it does not change aim, sensitivity or any game
 * file. The window is FLAG_NOT_TOUCHABLE so game touches pass through.
 * Settings are collected live from DataStore, so style/colour/size changes in
 * CrosshairScreen apply to the running crosshair immediately — no service
 * restart (and no flicker) needed.
 *
 * START_NOT_STICKY on purpose: no zombie overlay after process death.
 */
class CrosshairOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var crosshairView: CrosshairView? = null
    private var destroyed = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        // Must call startForeground promptly after startForegroundService(),
        // even if we are about to stop because permission was revoked.
        OverlaySupport.ensureChannel(this, CHANNEL_ID, "Crosshair overlay")
        val notification = OverlaySupport.notification(
            context = this,
            channelId = CHANNEL_ID,
            title = "Crosshair is on",
            text = "A marker is shown in the centre of your screen.",
            stopAction = ACTION_STOP,
            stopRequestCode = 2002,
            serviceClass = CrosshairOverlayService::class.java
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
        scope.cancel()
        crosshairView?.let { view ->
            try {
                windowManager?.removeViewImmediate(view)
            } catch (e: Exception) {
                // View was already detached (e.g. permission revoked).
            }
        }
        crosshairView = null
        super.onDestroy()
    }

    private fun observeSettings() {
        val prefs = AppContainer(applicationContext).prefs
        scope.launch {
            // Draw quickly even if DataStore is slow; fall back to defaults,
            // then keep applying live updates from the flow.
            val initial = withTimeoutOrNull(1_500) {
                runCatching { prefs.prefs.first() }.getOrNull()
            }
            if (!destroyed) applySettings(initial?.crosshair ?: CrosshairSettings())
            runCatching {
                prefs.prefs.collect { userPrefs ->
                    if (!destroyed) applySettings(userPrefs.crosshair)
                }
            }
        }
    }

    private fun applySettings(settings: CrosshairSettings) {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        val wm = windowManager ?: return
        val sizePx = OverlaySupport.dp(this, settings.sizeDp.coerceIn(12, 160).toFloat())
            .coerceAtLeast(1)
        val params = OverlaySupport.overlayParams(sizePx, sizePx, Gravity.CENTER).apply {
            x = 0
            y = 0
            alpha = settings.opacityPercent.coerceIn(10, 100) / 100f
        }
        val existing = crosshairView
        if (existing == null) {
            val view = CrosshairView(this).apply { update(settings) }
            crosshairView = view
            try {
                wm.addView(view, params)
            } catch (e: Exception) {
                // BadTokenException if permission was revoked in between.
                crosshairView = null
                stopSelf()
            }
        } else {
            existing.update(settings)
            try {
                wm.updateViewLayout(existing, params)
            } catch (e: Exception) {
                // View detached underneath us; permission check stops us.
                if (!Settings.canDrawOverlays(this)) stopSelf()
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "crosshair_overlay"
        private const val NOTIFICATION_ID = 1002
        const val ACTION_STOP = "com.shivam.gamebooster.action.STOP_CROSSHAIR"

        /** True while the service process instance is alive. UI polls this. */
        @Volatile
        var isRunning: Boolean = false

        /** Returns false if overlay permission is missing or start is refused. */
        fun start(context: Context): Boolean =
            OverlaySupport.tryStart(context, CrosshairOverlayService::class.java)

        fun stop(context: Context) =
            OverlaySupport.tryStop(context, CrosshairOverlayService::class.java)
    }
}

/**
 * Draws the crosshair styles. Geometry proportions match the Compose preview
 * in OverlayScreens.kt (drawCrosshairPreview) so preview and overlay agree.
 * A dark outline pass underneath keeps the marker visible on bright scenes.
 */
private class CrosshairView(context: Context) : View(context) {

    private var settings: CrosshairSettings = CrosshairSettings()

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun update(newSettings: CrosshairSettings) {
        settings = newSettings
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val half = minOf(width, height) / 2f
        if (half <= 0f) return
        val thicknessPx = OverlaySupport.dp(context, settings.thicknessDp.coerceIn(1, 10).toFloat())
            .toFloat().coerceAtLeast(1f)
        val color = settings.colorArgb.toInt()

        // Dark outline pass, then the chosen colour on top.
        drawShape(canvas, cx, cy, half, thicknessPx + OverlaySupport.dp(context, 2f), Color.argb(170, 0, 0, 0))
        drawShape(canvas, cx, cy, half, thicknessPx, color)
    }

    private fun drawShape(canvas: Canvas, cx: Float, cy: Float, half: Float, strokePx: Float, color: Int) {
        paint.color = color
        paint.strokeWidth = strokePx
        fillPaint.color = color
        val s = settings
        when (s.style) {
            CrosshairStyle.CLASSIC -> {
                drawFourLines(canvas, cx, cy, gap = half * 0.28f, end = half * 0.92f)
                if (s.centreDot) drawDot(canvas, cx, cy, strokePx)
            }
            CrosshairStyle.DOT -> {
                canvas.drawCircle(cx, cy, maxOf(half * 0.22f, strokePx), fillPaint)
            }
            CrosshairStyle.CIRCLE -> {
                canvas.drawCircle(cx, cy, half * 0.72f, paint)
                if (s.centreDot) drawDot(canvas, cx, cy, strokePx)
            }
            CrosshairStyle.DIAMOND -> {
                val r = half * 0.85f
                val path = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                canvas.drawPath(path, paint)
                if (s.centreDot) drawDot(canvas, cx, cy, strokePx)
            }
            CrosshairStyle.SNIPER -> {
                drawFourLines(canvas, cx, cy, gap = half * 0.18f, end = half * 0.98f)
                canvas.drawCircle(cx, cy, half * 0.45f, paint)
                if (s.centreDot) drawDot(canvas, cx, cy, strokePx)
            }
        }
    }

    private fun drawFourLines(canvas: Canvas, cx: Float, cy: Float, gap: Float, end: Float) {
        canvas.drawLine(cx - end, cy, cx - gap, cy, paint)
        canvas.drawLine(cx + gap, cy, cx + end, cy, paint)
        canvas.drawLine(cx, cy - end, cx, cy - gap, paint)
        canvas.drawLine(cx, cy + gap, cx, cy + end, paint)
    }

    private fun drawDot(canvas: Canvas, cx: Float, cy: Float, strokePx: Float) {
        canvas.drawCircle(cx, cy, maxOf(strokePx * 0.8f, 2f), fillPaint)
    }
}

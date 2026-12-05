package com.sharitabyad.whitebar

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import androidx.annotation.RequiresApi
import java.util.concurrent.Executors

class BarAccessibilityService : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var busy = false
    private var lastShot = 0L
    private var alive = false
    private var nextAt = 0L

    private val sample = Runnable { capture() }

    override fun onServiceConnected() {
        alive = true
        BarHost.accessibility = this
        BarHost.sync(this)
        schedule(300)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = schedule(250)

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        BarHost.sync(this)
        schedule(500)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        shutdown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        shutdown()
        worker.shutdown()
        super.onDestroy()
    }

    private fun shutdown() {
        if (!alive) return
        alive = false
        main.removeCallbacks(sample)
        nextAt = 0L
        BarHost.detach()
        BarHost.accessibility = null
        BarHost.overlay?.let { BarHost.sync(it) }
    }

    /** يجدول القياس مع احترام الحد الأدنى بين لقطتين. */
    fun schedule(delay: Long) {
        if (!alive) return
        val now = SystemClock.uptimeMillis()
        val target = maxOf(now + delay, lastShot + MIN_INTERVAL)
        // الموعد الأقرب يبقى، حتى لا تؤجل الأحداث المتتالية القياس بلا نهاية
        if (nextAt != 0L && nextAt <= target) return
        main.removeCallbacks(sample)
        main.postAtTime(sample, target)
        nextAt = target
    }

    private fun capture() {
        nextAt = 0L
        if (!alive || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val config = Prefs.load(this)
        if (!config.enabled || config.colorMode != "auto") return
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        val bounds = BarHost.bounds()
        if (busy || !power.isInteractive || bounds == null) {
            schedule(IDLE_INTERVAL)
            return
        }
        takeShot(bounds)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun takeShot(b: IntArray) {
        busy = true
        lastShot = SystemClock.uptimeMillis()
        val wasBlack = BarHost.isBlack
        val gap = (4 * resources.displayMetrics.density).toInt()
        takeScreenshot(Display.DEFAULT_DISPLAY, worker, object : AccessibilityService.TakeScreenshotCallback {
            override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                var result: Boolean? = null
                try {
                    screenshot.hardwareBuffer.use { buffer ->
                        val hardware = Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
                        val bitmap = hardware?.copy(Bitmap.Config.ARGB_8888, false)
                        hardware?.recycle()
                        if (bitmap != null) {
                            val colors = ColorLogic.samplePoints(
                                b[0], b[1], b[2], b[3], gap, bitmap.width, bitmap.height,
                            ).map { (x, y) -> bitmap.getPixel(x, y) }
                            result = ColorLogic.shouldBeBlack(colors, wasBlack)
                            bitmap.recycle()
                        }
                    }
                } catch (e: RuntimeException) {
                    Log.w("WhiteBar", "تعذر تحليل اللقطة", e)
                }
                finish(result)
            }

            override fun onFailure(errorCode: Int) = finish(null)
        })
    }

    private fun finish(black: Boolean?) {
        main.post {
            busy = false
            if (!alive) return@post
            val config = Prefs.load(this)
            if (black != null && config.enabled && config.colorMode == "auto") {
                BarHost.setBlack(black)
            }
            schedule(IDLE_INTERVAL)
        }
    }

    companion object {
        private const val MIN_INTERVAL = 600L
        private const val IDLE_INTERVAL = 1500L
    }
}

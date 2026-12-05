package com.sharitabyad.whitebar

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.math.roundToInt

/**
 * المالك الوحيد لنافذة الشريط (يُستدعى من الخيط الرئيسي فقط).
 * الأفضلية لخدمة إمكانية الوصول لأن نافذتها تظهر فوق شريط التنقل.
 */
object BarHost {
    var accessibility: BarAccessibilityService? = null
    var overlay: OverlayService? = null

    private var view: View? = null
    private var owner: Context? = null
    var isBlack = false
        private set

    fun sync(context: Context) {
        val config = Prefs.load(context)
        val target: Context? = accessibility
            ?: overlay?.takeIf { Settings.canDrawOverlays(it) }
        if (!config.enabled || target == null) {
            detach()
            return
        }
        if (owner !== target) detach()

        val params = layoutParams(target, config, target === accessibility)
        val wm = target.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        isBlack = when (config.colorMode) {
            "black" -> true
            "white" -> false
            else -> isBlack && accessibility != null
        }
        try {
            val existing = view
            if (existing == null) {
                val bar = View(target)
                paint(bar)
                wm.addView(bar, params)
                view = bar
                owner = target
            } else {
                paint(existing)
                wm.updateViewLayout(existing, params)
            }
        } catch (e: RuntimeException) {
            Log.e("WhiteBar", "تعذر عرض الشريط", e)
            detach()
        }
    }

    fun setBlack(black: Boolean) {
        if (black == isBlack) return
        isBlack = black
        view?.let { paint(it) }
    }

    /** موضع الشريط الحالي على الشاشة: يسار، أعلى، عرض، ارتفاع. */
    fun bounds(): IntArray? {
        val v = view ?: return null
        if (!v.isAttachedToWindow || v.width == 0) return null
        val location = IntArray(2)
        v.getLocationOnScreen(location)
        return intArrayOf(location[0], location[1], v.width, v.height)
    }

    fun detach() {
        val v = view ?: return
        try {
            (owner?.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)
                ?.removeViewImmediate(v)
        } catch (e: RuntimeException) {
            Log.w("WhiteBar", "النافذة أزيلت مسبقاً", e)
        }
        view = null
        owner = null
    }

    private fun paint(v: View) {
        val density = v.resources.displayMetrics.density
        v.background = GradientDrawable().apply {
            cornerRadius = 100f * density
            setColor(if (isBlack) Color.BLACK else Color.WHITE)
            // حد خفيف يبقي الشريط مرئياً حتى لو تعذر اكتشاف لون الخلفية
            setStroke(
                maxOf(1, (0.5f * density).roundToInt()),
                if (isBlack) 0x66FFFFFF else 0x55000000,
            )
        }
    }

    private fun layoutParams(c: Context, config: BarConfig, trusted: Boolean): WindowManager.LayoutParams {
        val d = c.resources.displayMetrics.density
        val type = if (trusted) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        }
        return WindowManager.LayoutParams(
            (config.width * d).roundToInt(),
            (config.thickness * d).roundToInt(),
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            x = (config.offsetX * d).roundToInt()
            y = (config.bottom * d).roundToInt()
            // أندرويد 12+ يمنع مرور اللمس عبر نوافذ التطبيقات المعتمة
            if (!trusted) alpha = 0.8f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) fitInsetsTypes = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }
}

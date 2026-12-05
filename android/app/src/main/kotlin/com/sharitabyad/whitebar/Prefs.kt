package com.sharitabyad.whitebar

import android.content.Context

data class BarConfig(
    val enabled: Boolean,
    val width: Float,
    val thickness: Float,
    val bottom: Float,
    val offsetX: Float,
    val colorMode: String,
)

object Prefs {
    private fun sp(c: Context) =
        c.applicationContext.getSharedPreferences("white_bar", Context.MODE_PRIVATE)

    fun load(c: Context): BarConfig = sp(c).run {
        BarConfig(
            getBoolean("enabled", false),
            getFloat("width", 138f),
            getFloat("thickness", 7f),
            getFloat("bottom", 12f),
            getFloat("offsetX", 0f),
            getString("colorMode", "auto") ?: "auto",
        )
    }

    fun save(c: Context, m: Map<*, *>) {
        val old = load(c)
        fun num(key: String, fallback: Float, min: Float, max: Float) =
            ((m[key] as? Number)?.toFloat() ?: fallback).coerceIn(min, max)
        sp(c).edit()
            .putFloat("width", num("width", old.width, 60f, 300f))
            .putFloat("thickness", num("thickness", old.thickness, 2f, 16f))
            .putFloat("bottom", num("bottom", old.bottom, 0f, 80f))
            .putFloat("offsetX", num("offsetX", old.offsetX, -150f, 150f))
            .putString("colorMode", m["colorMode"] as? String ?: old.colorMode)
            .apply()
    }

    fun setEnabled(c: Context, value: Boolean) =
        sp(c).edit().putBoolean("enabled", value).apply()
}

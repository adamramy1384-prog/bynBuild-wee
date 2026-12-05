package com.sharitabyad.whitebar

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "com.sharitabyad.whitebar/bar")
            .setMethodCallHandler { call, result ->
                try {
                    when (call.method) {
                        "getState" -> result.success(state())
                        "saveSettings" -> {
                            Prefs.save(this, call.arguments as Map<*, *>)
                            BarHost.sync(this)
                            BarHost.accessibility?.schedule(300)
                            result.success(null)
                        }
                        "setEnabled" -> {
                            setBarEnabled(call.arguments == true)
                            result.success(null)
                        }
                        "openOverlaySettings" -> {
                            open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, true)
                            result.success(null)
                        }
                        "openAccessibilitySettings" -> {
                            open(Settings.ACTION_ACCESSIBILITY_SETTINGS, false)
                            result.success(null)
                        }
                        "openAppSettings" -> {
                            open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, true)
                            result.success(null)
                        }
                        "requestNotifications" -> {
                            requestNotifications()
                            result.success(null)
                        }
                        else -> result.notImplemented()
                    }
                } catch (e: RuntimeException) {
                    result.error("native", e.message, null)
                }
            }
    }

    override fun onResume() {
        super.onResume()
        // استعادة الخدمة إن أوقفها النظام
        if (Prefs.load(this).enabled) OverlayService.start(this)
    }

    private fun setBarEnabled(value: Boolean) {
        Prefs.setEnabled(this, value)
        if (value) {
            OverlayService.start(this)
        } else {
            BarHost.detach()
            OverlayService.stop(this)
        }
    }

    private fun state(): Map<String, Any> {
        val c = Prefs.load(this)
        return mapOf(
            "enabled" to c.enabled,
            "width" to c.width.toDouble(),
            "thickness" to c.thickness.toDouble(),
            "bottom" to c.bottom.toDouble(),
            "offsetX" to c.offsetX.toDouble(),
            "colorMode" to c.colorMode,
            "overlayGranted" to Settings.canDrawOverlays(this),
            "accessibilityEnabled" to accessibilityEnabled(),
            "autoColorSupported" to (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R),
            "notificationsGranted" to notificationsGranted(),
        )
    }

    private fun accessibilityEnabled(): Boolean {
        val me = ComponentName(this, BarAccessibilityService::class.java)
        val list = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        return list.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    private fun notificationsGranted() =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // بعد الرفض المتكرر لا يظهر الطلب، لذا نفتح الإعدادات
            val prefs = getSharedPreferences("ui", MODE_PRIVATE)
            if (prefs.getBoolean("asked", false) &&
                !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
            ) {
                open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, true)
            } else {
                prefs.edit().putBoolean("asked", true).apply()
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7)
            }
        }
    }

    private fun open(action: String, forThisApp: Boolean) {
        val intent = Intent(action)
        if (forThisApp) intent.data = Uri.parse("package:$packageName")
        startActivity(intent)
    }
}

package com.sharitabyad.whitebar

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** يعيد تشغيل الشريط بعد إعادة تشغيل الهاتف أو تحديث التطبيق. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val expected = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (expected && Prefs.load(context).enabled) OverlayService.start(context)
    }
}

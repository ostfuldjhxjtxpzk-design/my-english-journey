package com.mahmoud.englishjourney.models

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager

/**
 * Picks which on-device model to load. The fallback is not a manual setting: it kicks in when
 * the phone is short on memory or running hot, which is exactly when a 1.7B model would stall.
 */
object TierSelector {

    /** Below this much free RAM we do not attempt the larger model. */
    private const val MIN_FREE_FOR_PRIMARY = 2_600L * 1024L * 1024L

    fun choose(context: Context): ModelTier {
        if (!hasMemory(context)) return ModelTier.FALLBACK
        if (isHot(context)) return ModelTier.FALLBACK
        return ModelTier.PRIMARY
    }

    fun hasMemory(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return info.availMem >= MIN_FREE_FOR_PRIMARY && !info.lowMemory
    }

    fun isHot(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE
    }

    fun reason(context: Context): String = when {
        !hasMemory(context) -> "الذاكرة الحرة قليلة"
        isHot(context) -> "الجهاز سخن"
        else -> "الجهاز جاهز للنموذج الكبير"
    }
}

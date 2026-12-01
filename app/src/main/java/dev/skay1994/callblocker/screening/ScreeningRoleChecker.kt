package dev.skay1994.callblocker.screening

import android.content.Intent

interface ScreeningRoleChecker {
    fun isAvailable(): Boolean
    fun isHeld(): Boolean
    fun requestRoleIntent(): Intent?
}

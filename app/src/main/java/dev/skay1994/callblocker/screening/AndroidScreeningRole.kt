package dev.skay1994.callblocker.screening

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent

class AndroidScreeningRole(context: Context) : ScreeningRoleChecker {

    private val appContext = context.applicationContext

    private val roleManager: RoleManager?
        get() = appContext.getSystemService(RoleManager::class.java)

    override fun isHeld(): Boolean {
        val manager = roleManager ?: return false
        return manager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
            manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }

    fun requestRoleIntent(): Intent? = roleManager?.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
}

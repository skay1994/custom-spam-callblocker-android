package dev.skay1994.callblocker.screening

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent

class AndroidScreeningRole(context: Context) : ScreeningRoleChecker {

    private val appContext = context.applicationContext

    private val roleManager: RoleManager?
        get() = appContext.getSystemService(RoleManager::class.java)

    override fun isAvailable(): Boolean =
        roleManager?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) == true

    override fun isHeld(): Boolean =
        roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true

    override fun requestRoleIntent(): Intent? =
        roleManager?.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
}

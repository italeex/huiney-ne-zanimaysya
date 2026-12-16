package com.italeex.huiney.enforcement

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.util.Log
import com.italeex.huiney.admin.HuineyDeviceAdminReceiver
import com.italeex.huiney.domain.EnforcementPlan

class DeviceOwnerEnforcer(private val context: Context) : Enforcer {

    private val dpm = context.getSystemService(DevicePolicyManager::class.java)
    private val admin = ComponentName(context, HuineyDeviceAdminReceiver::class.java)

    private var lastSuspended: Set<String> = emptySet()

    override fun isAvailable(): Boolean = dpm.isDeviceOwnerApp(context.packageName)

    fun clearDeviceOwner() {
        if (!isAvailable()) return
        runCatching { dpm.clearDeviceOwnerApp(context.packageName) }
    }

    override fun apply(plan: EnforcementPlan) {
        if (!isAvailable()) return

        runCatching {
            val toUnsuspend = lastSuspended - plan.blockedPackages
            if (toUnsuspend.isNotEmpty()) {
                dpm.setPackagesSuspended(admin, toUnsuspend.toTypedArray(), false)
            }
            if (plan.blockedPackages.isNotEmpty()) {
                dpm.setPackagesSuspended(admin, plan.blockedPackages.toTypedArray(), true)
            }
            lastSuspended = plan.blockedPackages

            val restrictions = Bundle().apply {
                putStringArray(CHROME_URL_BLOCKLIST, plan.blockedHosts.toTypedArray())
            }
            dpm.setApplicationRestrictions(admin, CHROME_PACKAGE, restrictions)

            dpm.setUninstallBlocked(admin, context.packageName, true)
        }.onFailure { Log.w(TAG, "Не удалось применить политику: ${it.message}", it) }
    }

    private companion object {
        const val TAG = "DeviceOwnerEnforcer"
        const val CHROME_PACKAGE = "com.android.chrome"
        const val CHROME_URL_BLOCKLIST = "URLBlocklist"
    }
}

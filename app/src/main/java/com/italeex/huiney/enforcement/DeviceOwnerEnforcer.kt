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
    private val prefs = context.getSharedPreferences("device_owner_enforcer", Context.MODE_PRIVATE)

    override fun isAvailable(): Boolean = dpm.isDeviceOwnerApp(context.packageName)

    fun clearDeviceOwner() {
        if (!isAvailable()) return
        runCatching { dpm.clearDeviceOwnerApp(context.packageName) }
    }

    override fun apply(plan: EnforcementPlan) {
        if (!isAvailable()) return

        val previouslySuspended: Set<String> =
            prefs.getStringSet(KEY_SUSPENDED, emptySet()).orEmpty().toSet()
        var tracked = previouslySuspended

        val toUnsuspend = previouslySuspended - plan.blockedPackages
        if (toUnsuspend.isNotEmpty()) {
            val ok = runCatching { dpm.setPackagesSuspended(admin, toUnsuspend.toTypedArray(), false) }
                .onFailure { Log.w(TAG, "Не удалось разморозить пакеты: ${it.message}", it) }
                .isSuccess
            if (ok) tracked = tracked - toUnsuspend
        }
        if (plan.blockedPackages.isNotEmpty()) {
            val failed = runCatching {
                dpm.setPackagesSuspended(admin, plan.blockedPackages.toTypedArray(), true)
            }.onFailure {
                Log.w(TAG, "Не удалось заморозить пакеты: ${it.message}", it)
            }.getOrNull()?.toSet() ?: plan.blockedPackages
            tracked = tracked + (plan.blockedPackages - failed)
        }
        prefs.edit().putStringSet(KEY_SUSPENDED, tracked).apply()

        runCatching {
            val restrictions = Bundle().apply {
                putStringArrayList(CHROME_URL_BLOCKLIST, ArrayList(plan.blockedHosts))
            }
            dpm.setApplicationRestrictions(admin, CHROME_PACKAGE, restrictions)
        }.onFailure { Log.w(TAG, "Не удалось применить ограничения Chrome: ${it.message}", it) }

        runCatching { dpm.setUninstallBlocked(admin, context.packageName, true) }
            .onFailure { Log.w(TAG, "Не удалось запретить удаление: ${it.message}", it) }
    }

    private companion object {
        const val TAG = "DeviceOwnerEnforcer"
        const val CHROME_PACKAGE = "com.android.chrome"
        const val CHROME_URL_BLOCKLIST = "URLBlocklist"
        const val KEY_SUSPENDED = "suspended_packages"
    }
}

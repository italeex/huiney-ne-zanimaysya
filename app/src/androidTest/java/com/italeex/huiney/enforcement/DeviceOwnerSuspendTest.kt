package com.italeex.huiney.enforcement

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.italeex.huiney.admin.HuineyDeviceAdminReceiver
import com.italeex.huiney.domain.EnforcementPlan
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceOwnerSuspendTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun suspendsAndUnsuspendsPackage_whenDeviceOwner() {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        assumeTrue("нет Device Owner — тест пропущен", dpm.isDeviceOwnerApp(context.packageName))

        val admin = ComponentName(context, HuineyDeviceAdminReceiver::class.java)
        val target = "com.android.chrome"
        val installed = runCatching { context.packageManager.getPackageInfo(target, 0) }.isSuccess
        assumeTrue("Chrome не установлен в образе — тест пропущен", installed)

        val enforcer = DeviceOwnerEnforcer(context)
        assertTrue(enforcer.isAvailable())

        enforcer.apply(
            EnforcementPlan(
                blockedPackages = setOf(target),
                blockedHosts = emptySet(),
                overlayOnlyPackages = emptySet(),
                activeRuleIds = emptySet(),
                activeSessionIds = emptySet(),
                unlockRemainingMs = null,
            ),
        )
        assertTrue(dpm.isPackageSuspended(admin, target))

        enforcer.apply(
            EnforcementPlan(
                blockedPackages = emptySet(),
                blockedHosts = emptySet(),
                overlayOnlyPackages = emptySet(),
                activeRuleIds = emptySet(),
                activeSessionIds = emptySet(),
                unlockRemainingMs = null,
            ),
        )
        assertFalse(dpm.isPackageSuspended(admin, target))
    }
}

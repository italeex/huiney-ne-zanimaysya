package com.italeex.huiney.enforcement

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.italeex.huiney.HuineyApplication
import com.italeex.huiney.admin.HuineyDeviceAdminReceiver
import com.italeex.huiney.data.db.TargetEntity
import com.italeex.huiney.domain.UnlockSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WatchdogE2ETest {

    @Test
    fun realCalculator_suspendsChromeThroughDeviceOwner_andGrantUnsuspends() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        assumeTrue("нет Device Owner — тест пропущен", dpm.isDeviceOwnerApp(context.packageName))

        val container = (context as HuineyApplication).container
        val admin = ComponentName(context, HuineyDeviceAdminReceiver::class.java)
        val chrome = "com.android.chrome"
        val now = System.currentTimeMillis()

        val chromeId = container.targets.add(com.italeex.huiney.domain.TargetKind.APP, chrome, "Chrome")
        container.sessions.start("E2E", setOf(chromeId), 5, now)

        val calculator = PlanCalculator(
            targets = container.targets,
            rules = container.rules,
            sessions = container.sessions,
            unlocks = container.unlocks,
            settingsProvider = { container.settings.settings.first() },
            enforcers = listOf(DeviceOwnerEnforcer(context)),
        )

        try {
            val blocked = calculator.recomputeAndApply(now)
            assertTrue(chrome in blocked.blockedPackages)
            assertTrue("Chrome должен быть приостановлен DO", dpm.isPackageSuspended(admin, chrome))

            calculator.grant(now, UnlockSource.BUTTON)
            val unlocked = calculator.recomputeAndApply(now + 1_000)
            assertFalse(chrome in unlocked.blockedPackages)
            assertFalse("Chrome должен быть разморожен после гранта", dpm.isPackageSuspended(admin, chrome))
        } finally {
            runCatching { DeviceOwnerEnforcer(context).apply(com.italeex.huiney.domain.EnforcementPlan(emptySet(), emptySet(), emptySet(), emptySet(), emptySet(), null)) }
            container.database.sessionDao().deleteExpired(now + 600_000)
            container.database.targetDao().delete(chromeId)
            container.database.grantDao().deleteExpired(now + 600_000)
        }
    }
}

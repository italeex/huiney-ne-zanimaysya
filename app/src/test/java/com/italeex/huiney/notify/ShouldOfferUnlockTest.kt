package com.italeex.huiney.notify

import com.italeex.huiney.domain.EnforcementPlan
import com.italeex.huiney.domain.PolicySettings
import com.italeex.huiney.domain.UnlockGrant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShouldOfferUnlockTest {

    private val now = 1_000_000L
    private val telegram = "org.telegram.messenger"
    private val tiktok = "com.zhiliaoapp.musically"
    private val settings = PolicySettings()
    private val plan = EnforcementPlan(
        blockedPackages = setOf(tiktok),
        blockedHosts = emptySet(),
        overlayOnlyPackages = setOf(telegram),
        activeRuleIds = setOf(1L),
        activeSessionIds = emptySet(),
        unlockRemainingMs = null,
    )

    private fun offer(
        packageName: String = telegram,
        grants: List<UnlockGrant> = emptyList(),
        settings: PolicySettings = this.settings,
        plan: EnforcementPlan = this.plan,
    ) = shouldOfferUnlock(now, packageName, plan, settings, grants)

    @Test
    fun `telegram when blocked and no grant offers`() {
        assertTrue(offer())
    }

    @Test
    fun `telegram when grant active does not offer`() {
        val grant = UnlockGrant(1, telegram, now + 60_000, com.italeex.huiney.domain.UnlockSource.NOTIFICATION, null, now)
        assertFalse(offer(grants = listOf(grant)))
    }

    @Test
    fun `global grant does not offer`() {
        val grant = UnlockGrant(2, null, now + 60_000, com.italeex.huiney.domain.UnlockSource.BUTTON, null, now)
        assertFalse(offer(grants = listOf(grant)))
    }

    @Test
    fun `tiktok never offers`() {
        assertFalse(offer(packageName = tiktok))
    }

    @Test
    fun `notify disabled does not offer`() {
        assertFalse(offer(settings = settings.copy(notifyUnlockEnabled = false)))
    }
}

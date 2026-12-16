package com.italeex.huiney.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class UnlockPolicyTest {

    private val zone = ZoneId.of("Europe/Moscow")
    private val now = LocalDateTime.of(2026, 12, 21, 10, 0).atZone(zone).toInstant().toEpochMilli()
    private val settings = PolicySettings(unlockCooldownSec = 30, maxUnlocksPerDay = 3)

    private fun grant(createdAt: Long) =
        UnlockGrant(1, null, createdAt + 300_000, UnlockSource.BUTTON, null, createdAt)

    @Test
    fun `first ever unlock is allowed`() {
        assertEquals(UnlockDecision.Allowed, UnlockPolicy.check(now, emptyList(), settings, zone))
    }

    @Test
    fun `second unlock within cooldown is denied with remaining ms`() {
        val decision = UnlockPolicy.check(now, listOf(grant(now - 1_000)), settings, zone)
        assertEquals(UnlockDecision.Cooldown(29_000), decision)
    }

    @Test
    fun `unlock allowed after cooldown`() {
        assertEquals(UnlockDecision.Allowed, UnlockPolicy.check(now, listOf(grant(now - 30_000)), settings, zone))
    }

    @Test
    fun `limit reached denies until next local midnight`() {
        val grants = listOf(grant(now - 300_000), grant(now - 200_000), grant(now - 100_000))
        val nextMidnight = LocalDate.of(2026, 12, 22).atStartOfDay(zone).toInstant().toEpochMilli()
        assertEquals(UnlockDecision.DailyLimitReached(nextMidnight), UnlockPolicy.check(now, grants, settings, zone))
    }

    @Test
    fun `cooldown wins over daily limit`() {
        val grants = listOf(grant(now - 300_000), grant(now - 200_000), grant(now - 1_000))
        val decision = UnlockPolicy.check(now, grants, settings, zone)
        assertTrue(decision is UnlockDecision.Cooldown)
    }
}

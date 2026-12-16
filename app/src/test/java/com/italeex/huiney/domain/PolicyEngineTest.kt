package com.italeex.huiney.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class PolicyEngineTest {

    private val zone = ZoneId.of("Europe/Moscow")
    private val settings = PolicySettings()

    private val now = LocalDateTime.of(2026, 12, 21, 10, 0).atZone(zone).toInstant().toEpochMilli()
    private val mondayBit = 1 shl 0

    private val tiktok = Target(1, TargetKind.APP, "com.zhiliaoapp.musically", "TikTok")
    private val telegram = Target(2, TargetKind.APP, "org.telegram.messenger", "Telegram")
    private val tiktokSite = Target(3, TargetKind.SITE, "tiktok.com", "TikTok сайт")
    private val targets = listOf(tiktok, telegram, tiktokSite)

    private val activeRule = Rule(
        id = 10,
        name = "Работа",
        enabled = true,
        daysMask = mondayBit,
        startMinute = 540,
        endMinute = 1080,
        targetIds = setOf(tiktok.id, telegram.id, tiktokSite.id),
    )

    private fun evaluate(
        rules: List<Rule> = emptyList(),
        sessions: List<ManualSession> = emptyList(),
        grants: List<UnlockGrant> = emptyList(),
    ) = PolicyEngine.evaluate(now, rules, sessions, targets, grants, settings, zone)

    @Test
    fun `empty rules block nothing`() {
        val plan = evaluate()
        assertTrue(plan.blockedPackages.isEmpty())
        assertTrue(plan.blockedHosts.isEmpty())
        assertTrue(plan.overlayOnlyPackages.isEmpty())
        assertEquals(null, plan.unlockRemainingMs)
    }

    @Test
    fun `active rule blocks its app target`() {
        val plan = evaluate(rules = listOf(activeRule.copy(targetIds = setOf(tiktok.id))))
        assertEquals(setOf("com.zhiliaoapp.musically"), plan.blockedPackages)
    }

    @Test
    fun `disabled rule blocks nothing`() {
        val plan = evaluate(rules = listOf(activeRule.copy(enabled = false)))
        assertTrue(plan.blockedPackages.isEmpty())
        assertTrue(plan.blockedHosts.isEmpty())
    }

    @Test
    fun `manual session blocks until endAt`() {
        val running = ManualSession(1, "Быстрая", setOf(tiktok.id), now + 60_000)
        assertEquals(setOf("com.zhiliaoapp.musically"), evaluate(sessions = listOf(running)).blockedPackages)
    }

    @Test
    fun `expired session blocks nothing`() {
        val ended = ManualSession(2, "Быстрая", setOf(tiktok.id), now)
        assertTrue(evaluate(sessions = listOf(ended)).blockedPackages.isEmpty())
    }

    @Test
    fun `grant for telegram does not unblock tiktok`() {
        val grant = UnlockGrant(1, telegram.value, now + 60_000, UnlockSource.NOTIFICATION, null, now)
        val plan = evaluate(rules = listOf(activeRule), grants = listOf(grant))
        assertEquals(setOf("com.zhiliaoapp.musically"), plan.blockedPackages)
        assertTrue(telegram.value !in plan.overlayOnlyPackages)
    }

    @Test
    fun `global grant unblocks everything`() {
        val grant = UnlockGrant(2, null, now + 60_000, UnlockSource.BUTTON, null, now)
        val plan = evaluate(rules = listOf(activeRule), grants = listOf(grant))
        assertTrue(plan.blockedPackages.isEmpty())
        assertTrue(plan.blockedHosts.isEmpty())
        assertTrue(plan.overlayOnlyPackages.isEmpty())
    }

    @Test
    fun `telegram goes to overlayOnly not blockedPackages`() {
        val plan = evaluate(rules = listOf(activeRule))
        assertEquals(setOf("org.telegram.messenger"), plan.overlayOnlyPackages)
        assertTrue("org.telegram.messenger" !in plan.blockedPackages)
        assertEquals(setOf("com.zhiliaoapp.musically"), plan.blockedPackages)
    }

    @Test
    fun `site target goes to blockedHosts and global grant clears it`() {
        val rule = activeRule.copy(targetIds = setOf(tiktokSite.id))
        assertEquals(setOf("tiktok.com"), evaluate(rules = listOf(rule)).blockedHosts)
        val grant = UnlockGrant(3, null, now + 60_000, UnlockSource.BUTTON, null, now)
        assertTrue(evaluate(rules = listOf(rule), grants = listOf(grant)).blockedHosts.isEmpty())
    }

    @Test
    fun `activeRuleIds and activeSessionIds report running windows`() {
        val session = ManualSession(5, "Сессия", setOf(tiktok.id), now + 60_000)
        val plan = evaluate(rules = listOf(activeRule), sessions = listOf(session))
        assertEquals(setOf(10L), plan.activeRuleIds)
        assertEquals(setOf(5L), plan.activeSessionIds)
    }

    @Test
    fun `unlockRemainingMs is time left of latest grant`() {
        val grant = UnlockGrant(4, null, now + 120_000, UnlockSource.BUTTON, null, now)
        assertEquals(120_000L, evaluate(grants = listOf(grant)).unlockRemainingMs)
    }
}

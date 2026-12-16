package com.italeex.huiney.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class NextBoundaryTest {

    private val zone = ZoneId.of("Europe/Moscow")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `session end is the next boundary`() {
        val now = at(2026, 12, 21, 10, 0)
        val session = ManualSession(1, "Сессия", setOf(1L), now + 60_000)
        assertEquals(now + 60_000, NextBoundary.next(now, emptyList(), listOf(session), emptyList(), zone))
    }

    @Test
    fun `grant expiry is the next boundary`() {
        val now = at(2026, 12, 21, 10, 0)
        val grant = UnlockGrant(1, null, now + 120_000, UnlockSource.BUTTON, null, now)
        assertEquals(now + 120_000, NextBoundary.next(now, emptyList(), emptyList(), listOf(grant), zone))
    }

    @Test
    fun `no rules no sessions no grants returns null`() {
        assertNull(NextBoundary.next(at(2026, 12, 21, 10, 0), emptyList(), emptyList(), emptyList(), zone))
    }

    @Test
    fun `scheduled start within next 7 days is found`() {
        val sunday = at(2026, 12, 20, 10, 0)
        val mondayBit = 1 shl 0
        val rule = Rule(1, "Работа", true, mondayBit, 540, 1080, setOf(1L))
        assertEquals(at(2026, 12, 21, 9, 0), NextBoundary.next(sunday, listOf(rule), emptyList(), emptyList(), zone))
    }
}

package com.italeex.huiney.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ScheduleMatcherTest {

    private val zone = ZoneId.of("Europe/Moscow")
    private val mondayBit = 1 shl 0
    private val fridayBit = 1 shl 4
    private val saturdayBit = 1 shl 5

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `friday 23-02 blocks saturday one am`() {
        assertTrue(ScheduleMatcher.isActive(at(2026, 12, 19, 1, 0), fridayBit, 23 * 60, 2 * 60, zone))
    }

    @Test
    fun `friday 23-02 does not block monday one am`() {
        assertFalse(ScheduleMatcher.isActive(at(2026, 12, 21, 1, 0), fridayBit, 23 * 60, 2 * 60, zone))
    }

    @Test
    fun `saturday 23-02 window blocks saturday 23-30`() {
        assertTrue(ScheduleMatcher.isActive(at(2026, 12, 19, 23, 30), saturdayBit, 23 * 60, 2 * 60, zone))
    }

    @Test
    fun `window end is exclusive`() {
        assertFalse(ScheduleMatcher.isActive(at(2026, 12, 19, 2, 0), fridayBit, 23 * 60, 2 * 60, zone))
    }

    @Test
    fun `same start and end is empty`() {
        assertFalse(ScheduleMatcher.isActive(at(2026, 12, 18, 10, 0), fridayBit, 600, 600, zone))
    }

    @Test
    fun `null schedule is inactive`() {
        assertFalse(ScheduleMatcher.isActive(at(2026, 12, 18, 10, 0), null, null, null, zone))
    }

    @Test
    fun `monday 09-18 active at 09-00 and inactive at 18-00`() {
        assertTrue(ScheduleMatcher.isActive(at(2026, 12, 21, 9, 0), mondayBit, 540, 1080, zone))
        assertFalse(ScheduleMatcher.isActive(at(2026, 12, 21, 18, 0), mondayBit, 540, 1080, zone))
    }
}

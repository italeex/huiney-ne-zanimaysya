package com.italeex.huiney.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CountdownTest {

    @Test
    fun `starts at full duration`() {
        assertEquals(30_000L, Countdown.remainingMs(now = 1_000, startedAt = 1_000, totalMs = 30_000))
    }

    @Test
    fun `counts down`() {
        assertEquals(15_000L, Countdown.remainingMs(now = 16_000, startedAt = 1_000, totalMs = 30_000))
    }

    @Test
    fun `never goes below zero`() {
        assertEquals(0L, Countdown.remainingMs(now = 99_000, startedAt = 1_000, totalMs = 30_000))
    }
}

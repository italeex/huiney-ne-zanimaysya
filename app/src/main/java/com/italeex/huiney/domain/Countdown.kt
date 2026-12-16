package com.italeex.huiney.domain

object Countdown {
    fun remainingMs(now: Long, startedAt: Long, totalMs: Long): Long =
        (totalMs - (now - startedAt)).coerceAtLeast(0L)
}

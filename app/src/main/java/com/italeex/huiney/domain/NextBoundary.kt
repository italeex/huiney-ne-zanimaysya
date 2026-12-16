package com.italeex.huiney.domain

import java.time.Instant
import java.time.ZoneId

object NextBoundary {

    private const val DAYS_AHEAD = 7

    fun next(
        now: Long,
        rules: List<Rule>,
        sessions: List<ManualSession>,
        grants: List<UnlockGrant>,
        zone: ZoneId,
    ): Long? {
        val candidates = mutableListOf<Long>()

        sessions.mapTo(candidates) { it.endAt }
        grants.mapTo(candidates) { it.expiresAt }

        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        for (rule in rules) {
            if (!rule.enabled) continue
            val mask = rule.daysMask ?: continue
            val start = rule.startMinute ?: continue
            val end = rule.endMinute ?: continue
            if (start == end) continue

            for (offset in 0..DAYS_AHEAD) {
                val date = today.plusDays(offset.toLong())
                val bit = 1 shl (date.dayOfWeek.value - 1)
                if (mask and bit == 0) continue

                val startAt = date.atStartOfDay(zone).plusMinutes(start.toLong()).toInstant().toEpochMilli()
                val endDate = if (start < end) date else date.plusDays(1)
                val endAt = endDate.atStartOfDay(zone).plusMinutes(end.toLong()).toInstant().toEpochMilli()
                candidates += startAt
                candidates += endAt
            }
        }

        return candidates.filter { it > now }.minOrNull()
    }
}

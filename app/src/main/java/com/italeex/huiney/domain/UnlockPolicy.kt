package com.italeex.huiney.domain

import java.time.Instant
import java.time.ZoneId

sealed interface UnlockDecision {
    data object Allowed : UnlockDecision
    data class Cooldown(val remainingMs: Long) : UnlockDecision
    data class DailyLimitReached(val nextAllowedAt: Long) : UnlockDecision
}

object UnlockPolicy {

    fun check(now: Long, grants: List<UnlockGrant>, settings: PolicySettings, zone: ZoneId): UnlockDecision {
        val cooldownMs = settings.unlockCooldownSec * 1000L
        val lastGrantAt = grants.maxOfOrNull { it.createdAt }
        if (lastGrantAt != null && now - lastGrantAt < cooldownMs) {
            return UnlockDecision.Cooldown(cooldownMs - (now - lastGrantAt))
        }

        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val grantedToday = grants.count { Instant.ofEpochMilli(it.createdAt).atZone(zone).toLocalDate() == today }
        if (grantedToday >= settings.maxUnlocksPerDay) {
            val nextMidnight = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            return UnlockDecision.DailyLimitReached(nextMidnight)
        }

        return UnlockDecision.Allowed
    }
}

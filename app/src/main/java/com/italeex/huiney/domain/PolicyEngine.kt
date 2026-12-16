package com.italeex.huiney.domain

import java.time.ZoneId

data class EnforcementPlan(
    val blockedPackages: Set<String>,
    val blockedHosts: Set<String>,
    val overlayOnlyPackages: Set<String>,
    val activeRuleIds: Set<Long>,
    val activeSessionIds: Set<Long>,
    val unlockRemainingMs: Long?,
)

object PolicyEngine {

    fun evaluate(
        now: Long,
        rules: List<Rule>,
        sessions: List<ManualSession>,
        targets: List<Target>,
        grants: List<UnlockGrant>,
        settings: PolicySettings,
        zone: ZoneId,
    ): EnforcementPlan {
        val activeRules = rules.filter {
            it.enabled && ScheduleMatcher.isActive(now, it.daysMask, it.startMinute, it.endMinute, zone)
        }
        val activeSessions = sessions.filter { it.endAt > now }

        val blockedTargetIds = (
            activeRules.flatMap { it.targetIds } + activeSessions.flatMap { it.targetIds }
            ).toSet()

        val activeGrants = grants.filter { it.expiresAt > now }
        val globalGrant = activeGrants.any { it.scopePackage == null }
        val grantedPackages = activeGrants.mapNotNull { it.scopePackage }.toSet()

        fun isUnlocked(target: Target): Boolean =
            globalGrant || (target.kind == TargetKind.APP && target.value in grantedPackages)

        val blockedTargets = targets.filter { it.id in blockedTargetIds && !isUnlocked(it) }
        val blockedApps = blockedTargets.filter { it.kind == TargetKind.APP }.map { it.value }.toSet()
        val blockedHosts = blockedTargets.filter { it.kind == TargetKind.SITE }.map { it.value }.toSet()

        val overlayOnly = blockedApps.filter { it in settings.notifyPackages }.toSet()

        return EnforcementPlan(
            blockedPackages = blockedApps - overlayOnly,
            blockedHosts = blockedHosts,
            overlayOnlyPackages = overlayOnly,
            activeRuleIds = activeRules.map { it.id }.toSet(),
            activeSessionIds = activeSessions.map { it.id }.toSet(),
            unlockRemainingMs = activeGrants.maxOfOrNull { it.expiresAt }?.minus(now),
        )
    }
}

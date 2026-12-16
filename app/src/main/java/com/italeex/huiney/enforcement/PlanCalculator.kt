package com.italeex.huiney.enforcement

import com.italeex.huiney.data.RuleRepository
import com.italeex.huiney.data.SessionRepository
import com.italeex.huiney.data.TargetRepository
import com.italeex.huiney.data.UnlockRepository
import com.italeex.huiney.domain.EnforcementPlan
import com.italeex.huiney.domain.NextBoundary
import com.italeex.huiney.domain.PolicyEngine
import com.italeex.huiney.domain.PolicySettings
import com.italeex.huiney.domain.UnlockDecision
import com.italeex.huiney.domain.UnlockSource
import java.time.ZoneId

class PlanCalculator(
    private val targets: TargetRepository,
    private val rules: RuleRepository,
    private val sessions: SessionRepository,
    private val unlocks: UnlockRepository,
    private val settingsProvider: suspend () -> PolicySettings,
    private val enforcers: List<Enforcer>,
    private val onNextBoundary: (Long?) -> Unit = {},
    private val zone: ZoneId = ZoneId.systemDefault(),
) {

    suspend fun recomputeAndApply(now: Long): EnforcementPlan {
        val settings = settingsProvider()
        val rulesList = rules.loadAll()
        val sessionsList = sessions.loadActive(now)
        val targetsList = targets.loadAll()
        val grants = unlocks.activeGrants(now)

        val plan = PolicyEngine.evaluate(now, rulesList, sessionsList, targetsList, grants, settings, zone)
        PolicyCache.plan = plan
        enforcers.filter { it.isAvailable() }.forEach { it.apply(plan) }

        onNextBoundary(NextBoundary.next(now, rulesList, sessionsList, grants, zone))
        return plan
    }

    suspend fun startSession(targetIds: Set<Long>, durationMin: Int, now: Long): Long =
        sessions.start("Быстрая сессия", targetIds, durationMin, now)

    suspend fun grant(now: Long, source: UnlockSource): UnlockDecision =
        unlocks.grant(now, scopePackage = null, source = source, reason = null, settings = settingsProvider())
}

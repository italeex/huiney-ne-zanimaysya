package com.italeex.huiney.notify

import com.italeex.huiney.domain.EnforcementPlan
import com.italeex.huiney.domain.PolicySettings
import com.italeex.huiney.domain.UnlockGrant

fun shouldOfferUnlock(
    now: Long,
    packageName: String,
    plan: EnforcementPlan,
    settings: PolicySettings,
    grants: List<UnlockGrant>,
): Boolean {
    if (!settings.notifyUnlockEnabled) return false
    if (packageName !in settings.notifyPackages) return false
    if (packageName !in plan.overlayOnlyPackages) return false

    val alreadyUnlocked = grants.any {
        it.expiresAt > now && (it.scopePackage == null || it.scopePackage == packageName)
    }
    return !alreadyUnlocked
}

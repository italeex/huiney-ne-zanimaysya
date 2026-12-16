package com.italeex.huiney.enforcement

import com.italeex.huiney.domain.EnforcementPlan

object PolicyCache {

    @Volatile
    var plan: EnforcementPlan? = null

    fun isBlocked(packageName: String): Boolean {
        val current = plan ?: return false
        return packageName in current.blockedPackages || packageName in current.overlayOnlyPackages
    }
}

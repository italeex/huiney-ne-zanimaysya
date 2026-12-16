package com.italeex.huiney.enforcement

import com.italeex.huiney.domain.EnforcementPlan

interface Enforcer {
    fun isAvailable(): Boolean
    fun apply(plan: EnforcementPlan)
}

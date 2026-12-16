package com.italeex.huiney.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.italeex.huiney.di.AppContainer
import com.italeex.huiney.domain.NextBoundary
import com.italeex.huiney.domain.PolicyEngine
import com.italeex.huiney.domain.Target
import com.italeex.huiney.domain.UnlockSource
import com.italeex.huiney.enforcement.DeviceOwnerEnforcer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId

enum class Mode { HARD, SOFT }

data class HomeUiState(
    val mode: Mode = Mode.SOFT,
    val blockedNow: Boolean = false,
    val blockedUntil: Long? = null,
    val targets: List<Target> = emptyList(),
    val unlockRemainingMs: Long? = null,
)

class HomeViewModel(
    private val container: AppContainer,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val mode: Mode =
        if (DeviceOwnerEnforcer(container.appContext).isAvailable()) Mode.HARD else Mode.SOFT

    val state: StateFlow<HomeUiState> = combine(
        container.targets.targets,
        container.rules.rules,
        container.sessions.sessions,
        container.settings.settings,
    ) { targets, rules, sessions, settings ->
        val now = clock()
        val grants = container.unlocks.activeGrants(now)
        val plan = PolicyEngine.evaluate(now, rules, sessions, targets, grants, settings, zone)
        val blockedNow = plan.blockedPackages.isNotEmpty() ||
            plan.blockedHosts.isNotEmpty() ||
            plan.overlayOnlyPackages.isNotEmpty()
        val blockedTargets = if (!blockedNow) emptyList() else targets.filter {
            it.value in plan.blockedPackages || it.value in plan.overlayOnlyPackages || it.value in plan.blockedHosts
        }
        HomeUiState(
            mode = mode,
            blockedNow = blockedNow,
            blockedUntil = if (blockedNow) NextBoundary.next(now, rules, sessions, grants, zone) else null,
            targets = blockedTargets,
            unlockRemainingMs = plan.unlockRemainingMs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState(mode = mode))

    fun startSession(minutes: Int) {
        viewModelScope.launch {
            val rules = container.rules.rules.first()
            val targets = container.targets.targets.first()
            val enabledTargetIds = rules.filter { it.enabled }.flatMap { it.targetIds }.toSet()
            val targetIds = enabledTargetIds.ifEmpty { targets.map { it.id }.toSet() }
            if (targetIds.isEmpty()) return@launch
            container.sessions.start("Быстрая сессия", targetIds, minutes, clock())
        }
    }

    fun grantUnlock() {
        viewModelScope.launch {
            val settings = container.settings.settings.first()
            container.unlocks.grant(
                now = clock(),
                scopePackage = null,
                source = UnlockSource.BUTTON,
                reason = null,
                settings = settings,
            )
        }
    }
}

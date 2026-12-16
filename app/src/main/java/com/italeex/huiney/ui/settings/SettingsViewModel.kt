package com.italeex.huiney.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.italeex.huiney.di.AppContainer
import com.italeex.huiney.domain.PolicySettings
import com.italeex.huiney.enforcement.DeviceOwnerEnforcer
import com.italeex.huiney.ui.home.Mode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    private val mode: Mode =
        if (DeviceOwnerEnforcer(container.appContext).isAvailable()) Mode.HARD else Mode.SOFT

    val state: StateFlow<SettingsUiState> = container.settings.settings
        .map { settings ->
            SettingsUiState(
                unlockDurationMin = settings.unlockDurationMin,
                unlockCooldownSec = settings.unlockCooldownSec,
                maxUnlocksPerDay = settings.maxUnlocksPerDay,
                notifyPackages = settings.notifyPackages,
                notifyUnlockEnabled = settings.notifyUnlockEnabled,
                mode = mode,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState(mode = mode))

    fun save(settings: PolicySettings) {
        viewModelScope.launch {
            container.settings.setUnlockDuration(settings.unlockDurationMin.coerceIn(1, 60))
            container.settings.setCooldown(settings.unlockCooldownSec.coerceIn(0, 600))
            container.settings.setMaxUnlocksPerDay(settings.maxUnlocksPerDay.coerceIn(0, 50))
            container.settings.setNotifyPackages(settings.notifyPackages)
            container.settings.setNotifyUnlockEnabled(settings.notifyUnlockEnabled)
        }
    }

    fun removeDeviceOwner() {
        viewModelScope.launch {
            DeviceOwnerEnforcer(container.appContext).clearDeviceOwner()
        }
    }
}

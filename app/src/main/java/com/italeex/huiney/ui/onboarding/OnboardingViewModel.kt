package com.italeex.huiney.ui.onboarding

import android.app.admin.DevicePolicyManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.italeex.huiney.di.AppContainer
import com.italeex.huiney.ui.home.Mode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OnboardingViewModel(private val container: AppContainer) : ViewModel() {

    private val refresh = MutableStateFlow(0)

    val state: StateFlow<OnboardingState> = refresh
        .map { readState() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, readState())

    fun refresh() {
        refresh.value += 1
    }

    fun complete() {
        viewModelScope.launch {
            container.settings.setOnboardingCompleted()
        }
    }

    private fun readState(): OnboardingState {
        val context = container.appContext
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ).orEmpty()
        val accessibilityEnabled = enabledServices.contains(context.packageName)
        val notificationAccessEnabled =
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        val isDeviceOwner = runCatching { dpm.isDeviceOwnerApp(context.packageName) }.getOrDefault(false)

        return OnboardingState(
            mode = if (isDeviceOwner) Mode.HARD else Mode.SOFT,
            accessibilityEnabled = accessibilityEnabled,
            notificationAccessEnabled = notificationAccessEnabled,
            isDeviceOwner = isDeviceOwner,
        )
    }
}

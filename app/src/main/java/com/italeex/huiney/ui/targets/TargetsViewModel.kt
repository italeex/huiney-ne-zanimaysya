package com.italeex.huiney.ui.targets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.italeex.huiney.data.InstalledApp
import com.italeex.huiney.data.InstalledAppsProvider
import com.italeex.huiney.di.AppContainer
import com.italeex.huiney.domain.Target
import com.italeex.huiney.domain.TargetKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TargetsViewModel(private val container: AppContainer) : ViewModel() {

    val installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())

    val allTargets: StateFlow<List<Target>> = container.targets.targets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sites: StateFlow<List<Target>> = container.targets.targets
        .map { list -> list.filter { it.kind == TargetKind.SITE } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            installedApps.value = InstalledAppsProvider(container.appContext).load()
        }
    }

    fun addApp(app: InstalledApp) {
        viewModelScope.launch {
            container.targets.add(TargetKind.APP, app.packageName, app.label)
        }
    }

    fun addSite(host: String) {
        val normalized = normalizeHost(host) ?: return
        viewModelScope.launch {
            container.targets.add(TargetKind.SITE, normalized, normalized)
        }
    }

    fun remove(targetId: Long) {
        viewModelScope.launch {
            container.targets.remove(targetId)
        }
    }
}

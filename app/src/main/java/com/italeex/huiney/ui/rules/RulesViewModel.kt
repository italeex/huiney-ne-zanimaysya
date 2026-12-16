package com.italeex.huiney.ui.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.italeex.huiney.di.AppContainer
import com.italeex.huiney.domain.Rule
import com.italeex.huiney.domain.Target
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RulesViewModel(private val container: AppContainer) : ViewModel() {

    val rules: StateFlow<List<Rule>> = container.rules.rules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val targets: StateFlow<List<Target>> = container.targets.targets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun save(rule: Rule) {
        viewModelScope.launch { container.rules.save(rule) }
    }

    fun toggle(id: Long, enabled: Boolean) {
        viewModelScope.launch { container.rules.setEnabled(id, enabled) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { container.rules.delete(id) }
    }
}

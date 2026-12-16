package com.italeex.huiney.ui.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.italeex.huiney.data.db.EventEntity
import com.italeex.huiney.di.AppContainer
import com.italeex.huiney.domain.EventType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class LogViewModel(container: AppContainer) : ViewModel() {

    private val filter = MutableStateFlow<EventType?>(null)

    val filterState: StateFlow<EventType?> = filter

    val events: StateFlow<List<EventEntry>> = combine(container.events.events, filter) { entities, type ->
        entities
            .map { it.toEntry() }
            .filter { type == null || it.type == type }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFilter(type: EventType?) {
        filter.value = type
    }
}

private fun EventEntity.toEntry(): EventEntry = EventEntry(
    id = id,
    at = at,
    type = runCatching { EventType.valueOf(type) }.getOrNull(),
    packageName = packageName,
    detail = detail,
)

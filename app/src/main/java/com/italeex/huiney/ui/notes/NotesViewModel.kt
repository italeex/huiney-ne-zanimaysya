package com.italeex.huiney.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.italeex.huiney.di.AppContainer
import com.italeex.huiney.domain.Note
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotesViewModel(private val container: AppContainer) : ViewModel() {

    val notes: StateFlow<List<Note>> = container.notes.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(text: String) {
        viewModelScope.launch { container.notes.add(text, System.currentTimeMillis()) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { container.notes.delete(id) }
    }
}

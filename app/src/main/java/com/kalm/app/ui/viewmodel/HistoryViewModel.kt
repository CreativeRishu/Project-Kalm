package com.kalm.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kalm.app.data.local.RecallNoteEntity
import com.kalm.app.data.local.StudySessionRecord
import com.kalm.app.data.repository.KalmRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class HistoryViewModel(
    private val repository: KalmRepository,
) : ViewModel() {

    val sessions: StateFlow<List<StudySessionRecord>> = repository.sessionsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val recallNotes: StateFlow<List<RecallNoteEntity>> = repository.recallNotesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val totalMinutesToday: StateFlow<Int> = sessions
        .map { list ->
            val startOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            list.filter { it.startTime >= startOfDay }.sumOf { it.durationMinutes }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0,
        )

    fun updateSessionNote(session: StudySessionRecord, newNote: String) {
        viewModelScope.launch {
            repository.updateSession(session.copy(whatIDid = newNote.trim()))
        }
    }

    fun deleteSession(session: StudySessionRecord) {
        viewModelScope.launch {
            repository.deleteSession(session)
        }
    }

    fun deleteRecallNote(note: RecallNoteEntity) {
        viewModelScope.launch {
            repository.deleteRecallNote(note)
        }
    }
}

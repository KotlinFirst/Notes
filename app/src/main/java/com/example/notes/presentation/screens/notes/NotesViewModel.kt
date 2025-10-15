package com.example.notes.presentation.screens.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.notes.domain.GetAllNotesUseCase
import com.example.notes.domain.Note
import com.example.notes.domain.SearchNotesUseCase
import com.example.notes.domain.SwitchPinnedStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModel @Inject constructor(
    private val getAllNotes: GetAllNotesUseCase,
    private val searchNotes: SearchNotesUseCase,
    private val switchPinnedStatus: SwitchPinnedStatusUseCase,
) : ViewModel() {
//    private val repository = NotesRepositoryImpl.getInstance(context)
//
//    private val getAllNotes = GetAllNotesUseCase(repository)
//    private val searchNotes = SearchNotesUseCase(repository)
//    private val switchPinnedStatus = SwitchPinnedStatusUseCase(repository)

    private val queryFlow = MutableStateFlow("")
    private val _state = MutableStateFlow(NotesScreenState())
    val state = _state.asStateFlow()

    init {
        queryFlow
            .onEach { input ->
                _state.update {
                    it.copy(query = input)
                }
            }
            .flatMapLatest { input ->
                if (input.isBlank()) {
                    getAllNotes()
                } else
                    searchNotes(input)
            }
            .onEach { notes ->
                val pinnedNotes = notes.filter { it.isPinned }
                val otherNotes = notes.filter { !it.isPinned }
                _state.update { it.copy(pinned = pinnedNotes, others = otherNotes) }
            }
            .launchIn(viewModelScope)
    }

    fun processCommand(command: NotesCommand) {  //обработка всех команд
        viewModelScope.launch {
            when (command) {

                is NotesCommand.InputSearchQuery -> {
                    queryFlow.update { command.query.trim() }
                }

                is NotesCommand.SwitchPinnedNote -> {
                    switchPinnedStatus(command.noteId)
                }
            }
        }
    }
}

sealed interface NotesCommand { // полный набор команд
    data class InputSearchQuery(val query: String) : NotesCommand
    data class SwitchPinnedNote(val noteId: Int) : NotesCommand
}

data class NotesScreenState(
    val query: String = "",
    val pinned: List<Note> = listOf(),
    val others: List<Note> = listOf(),
)
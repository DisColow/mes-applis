package com.discolow.jeveux.ui.vm

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.discolow.jeveux.data.Challenge
import com.discolow.jeveux.data.DayRecord
import com.discolow.jeveux.data.FirstTime
import com.discolow.jeveux.data.Repo
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.repo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Crée (ou retrouve) le ViewModel d'un écran, branché sur le dépôt de l'appli. */
@Composable
inline fun <reified VM : ViewModel> repoViewModel(key: String? = null, crossinline create: (Repo) -> VM): VM {
    val repo = LocalContext.current.repo
    return viewModel(key = key) { create(repo) }
}

data class Today(val record: DayRecord, val challenge: Challenge)

/** Le défi du jour et ses trois boutons, sans pénalité. */
class TodayViewModel(private val repo: Repo, val day: Long = Days.today()) : ViewModel() {

    val today: StateFlow<Today?> = repo.observeDay(day)
        .map { r -> r?.let { rec -> repo.content.challenge(rec.challengeId)?.let { Today(rec, it) } } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Vrai juste après « C'est fait » : déclenche les confettis. */
    private val _celebrate = MutableStateFlow(false)
    val celebrate = _celebrate.asStateFlow()

    init {
        viewModelScope.launch { repo.ensureDay(day) }
    }

    fun accept(fearBefore: Int?) = viewModelScope.launch { repo.accept(day, fearBefore) }
    fun done(fearAfter: Int?, feeling: String?) = viewModelScope.launch {
        repo.done(day, fearAfter, feeling)
        _celebrate.value = true
    }
    fun celebrated() { _celebrate.value = false }
    fun another() = viewModelScope.launch { repo.swap(day) }
    fun notToday(postpone: Boolean) = viewModelScope.launch { repo.notToday(day, postpone) }
    fun reopen() = viewModelScope.launch { repo.reopen(day) }
    fun saveNote(note: String) = viewModelScope.launch { repo.saveNote(day, note) }
}

/** Premières fois : la banque d'idées et le compteur. */
class FirstsViewModel(private val repo: Repo) : ViewModel() {
    val firsts: StateFlow<List<FirstTime>> = repo.firsts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val kinds = repo.content.firstKinds
    val ideas = repo.content.firstIdeas

    fun add(text: String, kind: String) = viewModelScope.launch { if (text.isNotBlank()) repo.addFirst(text, kind) }
    fun delete(id: Long) = viewModelScope.launch { repo.deleteFirst(id) }
}

data class JournalEntry(val record: DayRecord, val challenge: Challenge?)

/** Le journal : peur prévue, peur réelle, ressenti et bilans du soir. */
class JournalViewModel(private val repo: Repo) : ViewModel() {
    val entries: StateFlow<List<JournalEntry>> = repo.history()
        .map { list ->
            list.filter { it.fearBefore != null || it.fearAfter != null || it.feeling != null || it.note != null }
                .map { JournalEntry(it, repo.content.challenge(it.challengeId)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

/** Bilan du soir en une ligne. */
class BilanViewModel(private val repo: Repo) : ViewModel() {
    val day = Days.today()
    val today: StateFlow<Today?> = repo.observeDay(day)
        .map { r -> r?.let { rec -> repo.content.challenge(rec.challengeId)?.let { Today(rec, it) } } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val recent: StateFlow<List<DayRecord>> = repo.history()
        .map { l -> l.filter { it.note != null && it.day != day }.take(7) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init { viewModelScope.launch { repo.ensureDay(day) } }

    fun save(note: String, then: () -> Unit) = viewModelScope.launch { repo.saveNote(day, note); then() }
}

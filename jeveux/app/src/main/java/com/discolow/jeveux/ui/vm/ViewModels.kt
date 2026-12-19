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
        viewModelScope.launch { repo.ensureDay(day); repo.refreshWidget() }
    }

    private fun act(block: suspend () -> Unit) = viewModelScope.launch { block(); repo.refreshWidget() }
    fun accept(fearBefore: Int?) = act { repo.accept(day, fearBefore) }
    fun done(fearAfter: Int?, feeling: String?) = act {
        repo.done(day, fearAfter, feeling)
        _celebrate.value = true
    }
    fun celebrated() { _celebrate.value = false }
    fun another() = act { repo.swap(day) }
    fun notToday(postpone: Boolean) = act { repo.notToday(day, postpone) }
    fun reopen() = act { repo.reopen(day) }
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

data class WishWithSteps(val wish: com.discolow.jeveux.data.Wish, val steps: List<com.discolow.jeveux.data.Step>) {
    val next get() = steps.firstOrNull { it.doneAt == null }
    val done get() = steps.count { it.doneAt != null }
}

/** Grandes envies : chacune découpée en 5 à 10 marches, de la plus facile à la plus dure. */
class WishesViewModel(private val repo: Repo) : ViewModel() {
    val wishes: StateFlow<List<WishWithSteps>> = kotlinx.coroutines.flow.combine(repo.wishes(), repo.steps()) { w, s ->
        w.map { wish -> WishWithSteps(wish, s.filter { it.wishId == wish.id }.sortedBy { it.position }) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(title: String, then: (Long) -> Unit = {}) = viewModelScope.launch { if (title.isNotBlank()) then(repo.addWish(title)) }
    fun rename(w: com.discolow.jeveux.data.Wish, title: String) = viewModelScope.launch { repo.renameWish(w, title) }
    fun delete(id: Long) = viewModelScope.launch { repo.deleteWish(id) }
    fun addStep(w: WishWithSteps, text: String) = viewModelScope.launch {
        if (text.isNotBlank()) repo.saveStep(com.discolow.jeveux.data.Step(wishId = w.wish.id, position = w.steps.size, text = text.trim()))
    }
    fun toggle(s: com.discolow.jeveux.data.Step) = viewModelScope.launch { repo.saveStep(s.copy(doneAt = if (s.doneAt == null) System.currentTimeMillis() else null)) }
    fun deleteStep(s: com.discolow.jeveux.data.Step) = viewModelScope.launch { repo.deleteStep(s.id) }
    fun move(w: WishWithSteps, s: com.discolow.jeveux.data.Step, delta: Int) = viewModelScope.launch {
        val l = w.steps.toMutableList()
        val i = l.indexOf(s)
        val j = (i + delta).coerceIn(0, l.lastIndex)
        if (i < 0 || i == j) return@launch
        l.removeAt(i); l.add(j, s)
        repo.reorder(l)
    }
}

/** Cartes « J'ai le droit » : celles de l'appli et les tiennes, tirées au hasard. */
class RightsViewModel(private val repo: Repo) : ViewModel() {
    val custom = repo.customRights().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _card = MutableStateFlow<String?>(null)
    val card = _card.asStateFlow()
    private var last: String? = null

    fun draw() {
        val pool = repo.content.rights + custom.value.map { it.text }
        val next = pool.filter { it != last }.randomOrNull() ?: return
        last = next
        _card.value = next
    }
    fun add(text: String) = viewModelScope.launch {
        val t = text.trim().let {
            when {
                it.startsWith("J'ai le droit", ignoreCase = true) || it.startsWith("J’ai le droit", ignoreCase = true) -> it
                it.startsWith("de ", true) || it.startsWith("d'", true) || it.startsWith("d’", true) || it.startsWith("à ", true) -> "J'ai le droit $it"
                (it.firstOrNull()?.lowercaseChar() ?: 'x') in "aeiouyhéèêâîô" -> "J'ai le droit d'$it"
                else -> "J'ai le droit de $it"
            }
        }
        if (text.isNotBlank()) repo.addRight(if (t.endsWith(".")) t else "$t.")
    }
    fun delete(id: Long) = viewModelScope.launch { repo.deleteRight(id) }
}

/** Ma carte des libertés : ce qui a été osé, sans classement ni note. */
data class Freedom(
    val challengesDone: Int = 0,
    val byCategory: Map<com.discolow.jeveux.data.Category, Int> = emptyMap(),
    val firsts: Int = 0,
    val ilFautCaught: Int = 0,
    val ilFautDismantled: Int = 0,
    val sources: List<Pair<com.discolow.jeveux.data.Source, Int>> = emptyList(),
    val stepsDone: Int = 0,
    val fearPairs: Int = 0,
    val fearBefore: Double = 0.0,
    val fearAfter: Double = 0.0,
)

class FreedomViewModel(private val repo: Repo) : ViewModel() {
    val freedom: StateFlow<Freedom> = kotlinx.coroutines.flow.combine(
        repo.history(), repo.firsts(), repo.ilFauts(), repo.steps(),
    ) { days, firsts, ilFauts, steps ->
        val done = days.filter { it.status == com.discolow.jeveux.data.DayStatus.FAIT }
        val pairs = days.mapNotNull { d -> d.fearBefore?.let { b -> d.fearAfter?.let { b to it } } }
        val dismantled = ilFauts.filter { it.dismantled }
        Freedom(
            challengesDone = done.size,
            byCategory = done.mapNotNull { repo.content.challenge(it.challengeId)?.categorie }.groupingBy { it }.eachCount(),
            firsts = firsts.size,
            ilFautCaught = ilFauts.size,
            ilFautDismantled = dismantled.size,
            sources = dismantled.mapNotNull { i -> i.source?.let { runCatching { com.discolow.jeveux.data.Source.valueOf(it) }.getOrNull() } }
                .groupingBy { it }.eachCount().toList().sortedByDescending { it.second },
            stepsDone = steps.count { it.doneAt != null },
            fearPairs = pairs.size,
            fearBefore = pairs.map { it.first }.average().takeIf { !it.isNaN() } ?: 0.0,
            fearAfter = pairs.map { it.second }.average().takeIf { !it.isNaN() } ?: 0.0,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Freedom())
}

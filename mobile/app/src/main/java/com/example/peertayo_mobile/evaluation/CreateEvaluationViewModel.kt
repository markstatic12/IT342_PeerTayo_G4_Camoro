package com.example.peertayo_mobile.evaluation

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.peertayo_mobile.data.model.*
import com.example.peertayo_mobile.data.repository.EvaluationRepository
import com.example.peertayo_mobile.shared.isPast
import com.example.peertayo_mobile.shared.parseDate
import com.example.peertayo_mobile.shared.toIso
import com.example.peertayo_mobile.ui.Load
import com.example.peertayo_mobile.ui.Outcome
import kotlinx.coroutines.async
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Someone on a form: they rate others, get rated, or both. */
data class Member(val id: Long, val name: String, val email: String, val rates: Boolean, val rated: Boolean)

/** What has been typed into a form so far. [deadline] is a local date-time, or empty. */
data class FormDraft(
    val title: String = "",
    val description: String = "",
    val deadline: String = "",
    val evaluationMode: String = ANONYMOUS,
    val people: List<Member> = emptyList()
) {
    /** Ratings this form asks for: everyone who rates, times everyone else who gets rated. */
    val pairs: Int get() = people.filter { it.rates }.sumOf { p -> people.count { it.rated && it.id != p.id } }
}

enum class FormField(val step: Int) { TITLE(1), DESCRIPTION(1), DEADLINE(1), PEOPLE(2) }

sealed class Search {
    object Off : Search()
    object Looking : Search()
    data class Found(val query: String, val users: List<UserResponse>, val problem: String? = null) : Search()
}

/** Making a new form in four steps (1 About, 2 The group, 3 Names, 4 Check and send), or changing one that was sent. */
class CreateEvaluationViewModel : ViewModel() {
    private val repository by lazy { EvaluationRepository() }

    /** Null while making a new form. */
    var editId: Long? = null
    var step = 1
    var reached = 1
    private var original = FormDraft()

    private val _draft = MutableLiveData(FormDraft())
    val draft: LiveData<FormDraft> = _draft
    val form: FormDraft get() = _draft.value!!

    private val _evaluators = MutableLiveData<List<Member>>(emptyList())
    val evaluators: LiveData<List<Member>> = _evaluators
    private val _evaluatees = MutableLiveData<List<Member>>(emptyList())
    val evaluatees: LiveData<List<Member>> = _evaluatees

    val loading = MutableLiveData<Load<ParticipantsResponse?>>()
    val saving = MutableLiveData(false)
    val saved = MutableLiveData<Outcome?>()
    val search = MutableLiveData<Search>(Search.Off)
    private var searching: Job? = null

    fun set(next: FormDraft) {
        _draft.value = next
        _evaluators.value = next.people.filter { it.rates }
        _evaluatees.value = next.people.filter { it.rated }
    }

    fun startOver() { step = 1; reached = 1; set(original) }

    // ── The group ────────────────────────────────────────────────────

    /** Everyone added rates and gets rated unless they're unticked. */
    fun addPerson(user: UserResponse) { addEvaluators(listOf(user)); addEvaluatees(listOf(user)) }
    fun addEvaluators(users: List<UserResponse>) = put(users) { it.copy(rates = true) }
    fun addEvaluatees(users: List<UserResponse>) = put(users) { it.copy(rated = true) }
    fun change(member: Member) = set(form.copy(people = form.people.map { if (it.id == member.id) member else it }))
    fun remove(member: Member) = set(form.copy(people = form.people.filter { it.id != member.id }))

    private fun put(users: List<UserResponse>, tick: (Member) -> Member) {
        val people = form.people.toMutableList()
        users.forEach { u ->
            val at = people.indexOfFirst { it.id == u.id }
            if (at >= 0) people[at] = tick(people[at]) else people += tick(Member(u.id, u.fullName, u.email, rates = false, rated = false))
        }
        set(form.copy(people = people))
    }

    fun search(query: String) {
        searching?.cancel()
        if (query.isEmpty()) { search.value = Search.Off; return }
        search.value = Search.Looking
        searching = viewModelScope.launch {
            delay(250)
            val result = repository.searchUsers(query)
            search.value = Search.Found(query, result.getOrDefault(emptyList()), result.exceptionOrNull()?.message)
        }
    }

    // ── Checking ─────────────────────────────────────────────────────

    /** What still has to be filled in, and what to say about it. */
    fun problems(): Map<FormField, String> = with(form) {
        val found = linkedMapOf<FormField, String>()
        if (title.isBlank()) found[FormField.TITLE] = "Give the form a title."
        if (description.isBlank()) found[FormField.DESCRIPTION] = "Tell the group what this is for."
        if (deadline.isEmpty()) found[FormField.DEADLINE] = "Set a deadline."
        else if (isPast(deadline)) found[FormField.DEADLINE] = "Pick a time that hasn’t passed yet."
        if (editId == null) {
            if (people.size < 2) found[FormField.PEOPLE] = "Add at least two people."
            else if (pairs == 0) found[FormField.PEOPLE] = "Nobody is set to rate anyone else. Tick at least one person in each column."
        }
        found
    }

    fun isValidStep(step: Int): Boolean = problems().keys.none { it.step == step }

    /** Back is always fine. Forward stops at the first step that still needs something. */
    fun goTo(target: Int): Map<FormField, String> {
        val found = problems()
        val stop = (found.keys.map { it.step } + target).min()
        step = stop
        reached = maxOf(reached, stop)
        return if (stop < target) found.filterKeys { it.step == stop } else emptyMap()
    }

    // ── Loading and sending ──────────────────────────────────────────

    fun load(id: Long, kept: FormDraft?) {
        editId = id
        loading.value = Load.Waiting
        viewModelScope.launch {
            val people = async { repository.getParticipants(id) }
            val result = repository.getEvaluation(id)
            val sent = result.getOrNull()
            val group = people.await()
            if (sent == null || group.isFailure) {
                loading.value = Load.Failed((result.exceptionOrNull() ?: group.exceptionOrNull())?.message ?: "Check your connection, then try again.")
                return@launch
            }
            original = FormDraft(sent.title, sent.description.orEmpty(), parseDate(sent.deadline)?.let(::toIso).orEmpty(), sent.evaluationMode ?: ANONYMOUS)
            set(kept ?: original)
            loading.value = Load.Ready(group.getOrNull())
        }
    }

    fun save() {
        if (saving.value == true) return
        saving.value = true
        viewModelScope.launch {
            val title = form.title.trim()
            val description = form.description.trim()
            val id = editId
            val result = if (id != null) repository.updateEvaluation(id, UpdateEvaluationRequest(title, description, form.deadline, form.evaluationMode))
            else repository.createEvaluation(CreateEvaluationRequest(title, description, form.deadline, form.evaluationMode, form.people.filter { it.rates }.map { it.id }, form.people.filter { it.rated }.map { it.id }))
            saving.value = false
            saved.value = if (result.isSuccess) Outcome(if (id != null) "Changes saved" else "$title sent to the group") else Outcome(result.exceptionOrNull()?.message.orEmpty(), failed = true)
        }
    }
}

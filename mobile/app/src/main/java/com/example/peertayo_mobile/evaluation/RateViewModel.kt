package com.example.peertayo_mobile.evaluation

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.peertayo_mobile.data.model.RatingEntry
import com.example.peertayo_mobile.data.model.SubmitEvaluationRequest
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.LoadViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

data class RatingDraft(val ratings: Map<Int, Int> = emptyMap(), val comment: String = "")

data class RateData(val form: FormToRate?, val ratedBefore: Int, val hadNobody: Boolean)

/** Rating the people on one form, one after another. */
class RateViewModel : LoadViewModel<RateData>() {
    var formId = 0L
    var pickedId: Long? = null
    val done = mutableSetOf<Long>()
    val sending = MutableLiveData(false)

    /** Sent just now, or the reason it wasn't. Shown once, then set back to null. */
    val sent = MutableLiveData<Pair<PersonToRate, String?>?>()

    /** Who to rate now: the one picked, or the next in line. */
    val current: PersonToRate? get() = data?.form?.people?.filter { it.assignmentId !in done }?.let { left -> left.firstOrNull { it.assignmentId == pickedId } ?: left.firstOrNull() }

    override suspend fun fetch(): RateData = coroutineScope {
        val open = async { repository.listPending() }
        val archived = async { repository.listPending(archived = true) }
        val completed = async { repository.getCompleted() }
        val form = (open.await().getOrThrow() + archived.await().getOrThrow()).toForms().firstOrNull { it.id == formId }
        val counts = completed.await().getOrThrow().ratedCounts()
        RateData(form, counts[formId] ?: 0, counts.isEmpty())
    }

    fun submit(person: PersonToRate, draft: RatingDraft) {
        if (sending.value == true) return
        sending.value = true
        viewModelScope.launch {
            val answers = CRITERIA.map { RatingEntry(it.id, draft.ratings.getValue(it.id)) }
            val result = repository.submit(person.assignmentId, SubmitEvaluationRequest(answers, draft.comment.trim().ifEmpty { null }))
            if (result.isSuccess) done += person.assignmentId
            sending.value = false
            sent.value = person to result.exceptionOrNull()?.message
        }
    }
}

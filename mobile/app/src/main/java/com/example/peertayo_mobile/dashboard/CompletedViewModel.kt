package com.example.peertayo_mobile.dashboard

import com.example.peertayo_mobile.data.model.CompletedForm
import com.example.peertayo_mobile.data.model.CompletedForms
import com.example.peertayo_mobile.shared.isPast
import com.example.peertayo_mobile.shared.toForms
import com.example.peertayo_mobile.ui.LoadViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** [left]: how many people are still to be rated on each form that's open. */
data class CompletedData(val completed: CompletedForms, val left: Map<Long, Int>)

class CompletedViewModel : LoadViewModel<CompletedData>() {
    var showArchived = false
    var pickedId: Long? = null
    var personId: Long? = null

    override suspend fun fetch(): CompletedData = coroutineScope {
        val completed = async { repository.getCompleted() }
        val todo = async { repository.listPending() }
        CompletedData(completed.await().getOrThrow(), todo.await().getOrThrow().toForms().filter { !isPast(it.deadline) }.associate { it.id to it.people.size })
    }

    fun move(form: CompletedForm) = act("${form.title} ${if (form.archived) "restored" else "archived"}") { setCompletedArchived(form.evaluationId, !form.archived) }
    fun delete(form: CompletedForm) = act("Your ratings were deleted") { deleteCompleted(form.evaluationId) }
}

package com.example.peertayo_mobile.dashboard

import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.LoadViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class PendingData(val todo: List<FormToRate>, val archived: List<FormToRate>, val rated: Map<Long, Int>)

class PendingViewModel : LoadViewModel<PendingData>() {
    var showArchived = false
    var query = ""

    override suspend fun fetch(): PendingData = coroutineScope {
        val todo = async { repository.listPending() }
        val archived = async { repository.listPending(archived = true) }
        val completed = async { repository.getCompleted() }
        PendingData(todo.await().getOrThrow().toForms(), archived.await().getOrThrow().toForms(), completed.await().getOrThrow().ratedCounts())
    }

    fun move(form: FormToRate) = act(if (form.archived) "${form.title} is back in To rate" else "${form.title} archived") { setPendingArchived(form.id, !form.archived) }
}

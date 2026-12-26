package com.example.peertayo_mobile.dashboard

import com.example.peertayo_mobile.data.model.CompletedForms
import com.example.peertayo_mobile.data.model.CreatedEvaluation
import com.example.peertayo_mobile.data.model.MyResults
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.LoadViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class HomeData(val todo: List<FormToRate>, val completed: CompletedForms, val results: MyResults?, val created: List<CreatedEvaluation>) {
    val rated = completed.ratedCounts()
    val running = created.map { it to it.formStatus }.filter { (_, s) -> s.ready || s.key == FormKey.OPEN || s.key == FormKey.ATTENTION }.sortedByDescending { (_, s) -> s.ready }
}

class HomeViewModel : LoadViewModel<HomeData>() {
    var facilitator = false

    override suspend fun fetch(): HomeData = coroutineScope {
        val pending = async { repository.listPending() }
        val completed = async { repository.getCompleted() }
        val results = async { repository.getMyResults() }
        val created = async { if (facilitator) repository.listCreated() else Result.success(emptyList()) }
        HomeData(pending.await().getOrThrow().toForms().filter { !isPast(it.deadline) }, completed.await().getOrThrow(), results.await().getOrThrow(), created.await().getOrThrow())
    }
}

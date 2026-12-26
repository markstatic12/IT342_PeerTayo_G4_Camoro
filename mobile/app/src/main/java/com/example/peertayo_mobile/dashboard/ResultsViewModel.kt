package com.example.peertayo_mobile.dashboard

import com.example.peertayo_mobile.data.model.FormResult
import com.example.peertayo_mobile.data.model.MyResults
import com.example.peertayo_mobile.ui.LoadViewModel

class ResultsViewModel : LoadViewModel<MyResults>() {
    var showArchived = false
    /** The form being looked at. Null is all of them together. */
    var pickedId: Long? = null

    override suspend fun fetch(): MyResults = repository.getMyResults().getOrThrow() ?: MyResults(null, 0, null, null, null, null)

    fun move(form: FormResult) = act("${form.title} ${if (form.archived) "restored" else "archived"}", onDone = { pickedId = null }) { setMyResultArchived(form.evaluationId, !form.archived) }
}

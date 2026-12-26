package com.example.peertayo_mobile.dashboard

import android.app.Dialog
import android.content.Context
import android.view.ViewGroup
import androidx.appcompat.view.ContextThemeWrapper
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.model.FormResult
import com.example.peertayo_mobile.databinding.ItemBrowseBinding
import com.example.peertayo_mobile.databinding.SheetFormsBinding
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.*

/** Every form this person has results on, to search and sort when there are too many for a row of cards. */
class FormBrowser(context: Context, private val forms: List<FormResult>, private val userId: Long, private val allowAll: Boolean, private val onPick: (FormResult?) -> Unit) :
    Dialog(ContextThemeWrapper(context, R.style.Theme_PeerTayo_White), R.style.Theme_PeerTayo_White) {
    private val ui = SheetFormsBinding.inflate(layoutInflater)
    private var sort = 0

    init {
        setContentView(ui.root)
        window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        window?.setWindowAnimations(R.style.PopFade)
        ui.back.setOnClickListener { dismiss() }
        ui.title.text = "Your ${plural(forms.size, "form")}"
        ui.search.placeholder = "Find a form or teacher"
        ui.search.onChange { list() }
        ui.sort.show(listOf("Newest", "Highest", "Lowest"), 0) { sort = it; list() }
        list()
    }

    private fun list() {
        val q = ui.search.query.lowercase()
        val found = forms.filter { "${it.title} ${it.createdByName.orEmpty()}".lowercase().contains(q) }.let { list ->
            when (sort) {
                1 -> list.sortedByDescending { it.overallAverage ?: 0.0 }
                2 -> list.sortedBy { it.overallAverage ?: 9.0 }
                else -> list // the server already sends the latest first
            }
        }
        ui.list.fill(found) { form, parent ->
            ItemBrowseBinding.inflate(layoutInflater, parent, false).apply {
                title.text = form.title
                note.text = listOfNotNull(madeBy(userId, form.createdById, form.createdByName), form.submittedAt?.let(::formatDate), plural(form.responses, "rating")).joinToString(", ")
                score.text = score(form.overallAverage)
                root.setOnClickListener { onPick(form); dismiss() }
            }.root
        }
        if (allowAll && q.isEmpty()) ui.list.addView(ItemBrowseBinding.inflate(layoutInflater, ui.list, false).apply {
            title.text = "All forms together"; note.text = "Your average across every form"
            root.setOnClickListener { onPick(null); dismiss() }
        }.root, 0)
        if (found.isEmpty()) ui.list.addView(text(context, R.style.Text, "No forms match “${ui.search.query}”.").apply { setPadding(dp(11), dp(11), dp(11), dp(11)) })
    }
}

package com.example.peertayo_mobile.ui

import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.databinding.ItemCommentBinding
import com.example.peertayo_mobile.shared.formatDate

class Said(val words: String, val by: String? = null, val at: String? = null)

private val NOTES = listOf(R.color.said_yellow, R.color.said_sky, R.color.said_coral)

/** One comment as a coloured note. [avatar] draws the person beside their name. */
fun LinearLayout.commentNote(said: Said, index: Int, avatar: Boolean = false, short: Boolean = false) = ItemCommentBinding.inflate(inflater, this, false).apply {
    root.background = root.background.mutate().apply { setTint(color(NOTES[index % NOTES.size])) }
    words.text = said.words
    if (short) { words.maxLines = 3; words.ellipsize = android.text.TextUtils.TruncateAt.END; words.textSize = 15.5f }
    by.isVisible = said.by != null
    this.avatar.isVisible = avatar
    said.by?.let { if (avatar) { if (it == NOBODY) this.avatar.plain("?") else this.avatar.name = it } }
    who.text = listOfNotNull(said.by, said.at?.let(::formatDate)).joinToString(", ")
}.root

const val NOBODY = "A groupmate"

fun LinearLayout.showComments(list: List<Said>) {
    if (list.isEmpty()) {
        removeAllViews()
        addView(text(context, R.style.Text_Muted, "No comments were left."))
        return
    }
    fill(list.withIndex().toList(), first = 6, gap = 12) { (i, said), parent -> parent.commentNote(said, i) }
}

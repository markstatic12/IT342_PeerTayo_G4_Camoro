package com.example.peertayo_mobile.landing

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.auth.login.LoginActivity
import com.example.peertayo_mobile.auth.register.RegisterActivity
import com.example.peertayo_mobile.dashboard.DashboardActivity
import com.example.peertayo_mobile.data.local.SessionManager
import com.example.peertayo_mobile.databinding.ActivityLandingBinding
import com.example.peertayo_mobile.databinding.ItemPersonBinding
import com.example.peertayo_mobile.shared.CRITERIA
import com.example.peertayo_mobile.shared.score
import com.example.peertayo_mobile.ui.*

/** The first page, for people who aren't signed in. Its examples are made up and nothing on it is saved. */
class LandingActivity : AppCompatActivity() {
    private lateinit var ui: ActivityLandingBinding
    private val tried = mutableMapOf(1 to 5, 3 to 4)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (SessionManager(this).isLoggedIn()) {
            open<DashboardActivity>()
            finish()
            return
        }
        ui = ActivityLandingBinding.inflate(layoutInflater)
        setContentView(ui.root)

        listOf(ui.start, ui.startAgain).forEach { it.setOnClickListener { open<RegisterActivity>() } }
        ui.signIn.setOnClickListener { open<LoginActivity>() }
        ui.tryIt.setOnClickListener { pick(1); ui.scroll.post { ui.scroll.smoothScrollTo(0, ui.how.top) } }

        ui.heroDots.show(4.4)
        ui.heroPeople.fill(GROUP.take(2)) { name, parent -> person(parent, name, "Rate") }
        ui.student.fadeIn(80); ui.heroScore.fadeIn(260); ui.heroForm.fadeIn(420)

        listOf(ui.step1, ui.step2, ui.step3).forEachIndexed { i, step -> step.setOnClickListener { pick(i) } }
        pick(0)

        ui.record.show(RECORD.map { (name, marks) -> RecordRow(name, marks.average(), marks.withIndex().associate { (i, m) -> i + 1 to m }, "3 of 3") })
        ui.names.show(listOf("Names hidden", "Names shown"), 0) { showNotes(it == 1) }
        showNotes(false)
    }

    private fun showNotes(named: Boolean) {
        ui.notes.fill(NOTES.withIndex().toList(), gap = 12) { (i, note), parent -> parent.commentNote(Said(note.first, if (named) note.second else NOBODY), i, avatar = true) }
        ui.notes.fadeIn()
    }

    private fun person(parent: LinearLayout, name: String, action: String): View = ItemPersonBinding.inflate(layoutInflater, parent, false).apply {
        root.minimumHeight = dp(46); root.setPadding(0, 0, 0, 0)
        avatar.name = name; this.name.text = name; go.text = action
    }.root

    /** Opens one step and shows its picture. */
    private fun pick(at: Int) {
        listOf(ui.step1Dot, ui.step2Dot, ui.step3Dot).forEachIndexed { i, v -> v.isSelected = i == at }
        listOf(ui.step1Text, ui.step2Text, ui.step3Text).forEachIndexed { i, v -> v.isVisible = i == at }
        ui.how.setBackgroundColor(listOf(0xFFE6F0FF, 0xFFFFEAE4, 0xFFFFF4D3)[at].toInt())
        ui.art.removeAllViews()
        when (at) { 0 -> showSending(); 1 -> showRating(); else -> showResults() }
        ui.art.fadeIn()
    }

    private fun showSending() = with(ui.art) {
        addView(text(context, R.style.Text_H2, "Capstone group"))
        addView(text(context, R.style.Text_Muted, "3 people, 6 ratings").apply { setPadding(0, 0, 0, dp(8)) })
        GROUP.forEach { addView(person(this, it, "Added")) }
    }

    private fun showRating() = with(ui.art) {
        val average = TextView(context).apply { textSize = 34f; typeface = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.onest_bold); setTextColor(color(R.color.accent)) }
        fun update() { average.text = score(tried.values.map { it.toDouble() }.average()) }
        CRITERIA.take(4).forEach { c ->
            addView(text(context, R.style.Text_Strong, c.name).apply { setPadding(0, dp(4), 0, dp(2)) })
            addView(RatingInput(context).apply { value = tried[c.id] ?: 0; onRate = { tried[c.id] = it; update() } })
        }
        update()
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(10), 0, 0)
            addView(average)
            addView(text(context, R.style.Text_Sub, "average so far\nNothing here is saved").apply { setPadding(dp(14), 0, 0, 0) })
        })
    }

    private fun showResults() = with(ui.art) {
        addView(text(context, R.style.Text_H2, "Your results"))
        addView(text(context, R.style.Text_Hero, "4.4"))
        addView(text(context, R.style.Text_Muted, "out of 5").apply { setPadding(0, 0, 0, dp(12)) })
        addView(ScoreChart(context).apply { show(RECORD[0].second.withIndex().associate { (i, m) -> i + 1 to m }) })
    }

    private companion object {
        val GROUP = listOf("Mika Torres", "Paolo Reyes", "Aisha Macaraeg")
        val RECORD = listOf(
            "Mika Torres" to listOf(4.8, 5.0, 4.8, 4.5, 4.8, 4.5, 5.0, 4.8, 4.5, 5.0),
            "Paolo Reyes" to listOf(4.3, 4.0, 4.5, 4.3, 3.8, 4.5, 4.8, 4.0, 4.3, 4.3),
            "Aisha Macaraeg" to listOf(4.5, 4.8, 4.3, 4.0, 4.5, 4.8, 4.8, 4.5, 4.3, 4.5),
            "Jude Villanueva" to listOf(2.8, 1.8, 2.5, 2.0, 1.5, 2.8, 3.8, 1.8, 2.5, 1.8)
        )
        val NOTES = listOf(
            "You always finished your part early. Tell us sooner when you’re stuck, because we could have helped with the database." to "Mika Torres",
            "Best at explaining things during the defense. Please reply in the group chat, even just “seen”." to "Paolo Reyes",
            "You caught the bug nobody else could find. Next sprint, let’s split the documentation evenly." to "Aisha Macaraeg"
        )
    }
}

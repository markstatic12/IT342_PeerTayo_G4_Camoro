package com.example.peertayo_mobile.dashboard

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.databinding.ViewBannerBinding
import com.example.peertayo_mobile.shared.*
import com.example.peertayo_mobile.ui.*

/** The top of Home. Its colour, its words and the student in it follow where the person stands. */
class BannerView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val ui: ViewBannerBinding
    private var bobbing = emptyList<ObjectAnimator>()

    private enum class Mood(val back: Int, val disc: Int, val person: Int, val dark: Boolean) {
        RUSH(R.color.yellow, 0xFFFF9D6C.toInt(), R.drawable.person_rush, true),
        TODO(R.color.accent, 0xFF3A74F4.toInt(), R.drawable.person_todo, false),
        DONE(R.color.sky, Color.WHITE, R.drawable.person_done, true),
        FRESH(R.color.accent, 0xFF3A74F4.toInt(), R.drawable.person_fresh, false)
    }

    init {
        orientation = VERTICAL
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) = outline.setRoundRect(0, 0, view.width, view.height, dp(24).toFloat())
        }
        ui = ViewBannerBinding.inflate(inflater, this)
    }

    fun show(name: String, todo: List<FormToRate>, isNew: Boolean, onRate: (FormToRate, PersonToRate?) -> Unit, onResults: () -> Unit) {
        val next = todo.firstOrNull()
        val left = plural(todo.sumOf { it.people.size }, "rating")
        val mood: Mood
        when {
            next == null && isNew -> { mood = Mood.FRESH; ui.bannerTitle.text = "Welcome, $name"; ui.bannerBody.text = "When your group gets a form, the people you need to rate will wait for you right here." }
            next == null -> { mood = Mood.DONE; ui.bannerTitle.text = "All done, $name!"; ui.bannerBody.text = "Everyone you had to rate is rated. Nobody is waiting on you." }
            else -> {
                val soon = isDueSoon(next.deadline)
                mood = if (soon) Mood.RUSH else Mood.TODO
                ui.bannerTitle.text = if (soon) "Hurry, $name! You have $left left" else "Hi $name, you have $left left"
                ui.bannerBody.text = "${next.title} is ${if (next.deadline == null) "open" else dueText(next.deadline).replaceFirstChar { it.lowercase() }}."
            }
        }
        val ink = color(if (mood.dark) R.color.ink else R.color.paper)
        setBackgroundColor(color(mood.back))
        ui.bannerTitle.setTextColor(ink); ui.bannerBody.setTextColor(ink)
        ui.bannerDisc.backgroundTintList = ColorStateList.valueOf(mood.disc)
        ui.bannerPerson.play(mood.person)

        val light = mood == Mood.TODO
        ui.bannerGo.isVisible = mood != Mood.FRESH
        ui.bannerGo.text = if (next != null) "Start rating" else "See my results"
        ui.bannerGo.backgroundTintList = ColorStateList.valueOf(color(if (light) R.color.paper else R.color.accent))
        ui.bannerGo.setTextColor(color(if (light) R.color.accent_dark else R.color.paper))
        ui.bannerGo.setOnClickListener { if (next != null) onRate(next, null) else onResults() }

        // The people still to rate float around; each one opens their sheet
        bobbing.forEach { it.cancel() }
        bobbing = listOf(ui.bannerMate1, ui.bannerMate2, ui.bannerMate3).mapIndexedNotNull { i, chip ->
            val person = next?.people?.getOrNull(i)
            chip.isVisible = person != null
            chip.removeAllViews()
            person ?: return@mapIndexedNotNull null
            chip.addView(AvatarView(context).apply { this.name = person.name }, LayoutParams(dp(34), dp(34)))
            chip.addView(text(context, R.style.Text_Strong, firstName(person.name)).apply { textSize = 15f; setPadding(dp(9), 0, 0, 0) })
            chip.contentDescription = "Rate ${person.name}"
            chip.setOnClickListener { onRate(next, person) }
            ObjectAnimator.ofFloat(chip, View.TRANSLATION_Y, 0f, -dp(8).toFloat()).apply {
                duration = 1900L + i * 300; startDelay = i * 250L; repeatMode = ValueAnimator.REVERSE; repeatCount = ValueAnimator.INFINITE
                interpolator = AccelerateDecelerateInterpolator(); start()
            }
        }
        ui.bannerConfetti.show(next == null, mood == Mood.FRESH)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        bobbing.forEach { it.cancel() }
    }
}

/** Bits of paper falling behind the student when there's nothing left to do. */
class ConfettiView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var colors = listOf<Int>()
    private var time = 0f
    private val clock = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 4400; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
        addUpdateListener { time = it.animatedValue as Float; invalidate() }
    }

    fun show(on: Boolean, onBlue: Boolean) {
        colors = if (onBlue) listOf(R.color.yellow, R.color.sky_deep, R.color.paper).map(::color) else listOf(R.color.yellow, R.color.coral, R.color.accent).map(::color)
        isVisible = on
        if (on) clock.start() else clock.cancel()
    }

    override fun onDraw(canvas: Canvas) {
        val size = dp(10).toFloat()
        repeat(14) { i ->
            val at = (time + i * 0.166f) % 1f
            canvas.save()
            canvas.translate(width * (0.05f + i * 0.066f), -size + at * (height + size * 2))
            canvas.rotate(at * 400)
            paint.color = colors[i % 3]
            val r = if (i % 3 == 0) size / 2 else dp(3).toFloat()
            canvas.drawRoundRect(-size / 2, -size / 2, size / 2, size / 2, r, r, paint)
            canvas.restore()
        }
    }

    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); clock.cancel() }
}

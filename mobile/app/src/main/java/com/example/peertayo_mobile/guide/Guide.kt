package com.example.peertayo_mobile.guide

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.widget.NestedScrollView
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.local.SessionManager
import com.example.peertayo_mobile.databinding.ViewGuideBinding
import com.example.peertayo_mobile.ui.*

/** Opens Tayo by himself for people who are new to a screen, and for anyone who presses "?". */
object Guide {
    private fun prefs(context: Context) = context.getSharedPreferences("peertayo_guide", Context.MODE_PRIVATE)
    private fun key(context: Context, id: String) = "${SessionManager(context).getUserId()}:$id"

    /** Shows the guide once per account, and only to people who are [fresh] to what this screen is for. */
    fun offer(activity: ComponentActivity, id: String, fresh: Boolean) {
        if (prefs(activity).contains(key(activity, id))) return
        if (!fresh) return markShown(activity, id)
        activity.window.decorView.postDelayed({ if (!activity.isFinishing && !prefs(activity).contains(key(activity, id))) explain(activity, id) }, 700)
    }

    fun explain(activity: ComponentActivity, id: String) {
        val root = activity.findViewById<ViewGroup>(android.R.id.content)
        if (root.children.any { it is TourView }) return
        val session = SessionManager(activity)
        val steps = guideSteps(id, session.getFirstName().ifEmpty { "there" }, session.isFacilitator()).filter { it.at == null || find(root, it.at) != null }
        markShown(activity, id)
        if (steps.isNotEmpty()) root.addView(TourView(activity, root, steps))
    }

    private fun markShown(context: Context, id: String) = prefs(context).edit().putBoolean(key(context, id), true).apply()

    /** The first view with this id that's really on the screen's page. */
    internal fun find(root: ViewGroup, id: Int): View? {
        for (child in root.children) {
            if (!child.isVisible || child is TourView) continue
            if (child.id == id && child.height > 0) return child
            if (child is ViewGroup) find(child, id)?.let { return it }
        }
        return null
    }
}

/** Tayo stands beside one part of the screen at a time, points at it and explains it. */
private class TourView(private val activity: ComponentActivity, private val root: ViewGroup, private val steps: List<Step>) : FrameLayout(activity) {
    private val ui = ViewGuideBinding.inflate(inflater, this)
    private val hole = RectF()
    private val shade = Paint().apply { color = 0xB80C1B3D.toInt() }
    private val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    private var at = 0
    private var said = 0
    private var move: ValueAnimator? = null
    private val back = object : OnBackPressedCallback(true) { override fun handleOnBackPressed() = close() }

    init {
        setWillNotDraw(false)
        setLayerType(LAYER_TYPE_HARDWARE, null)
        elevation = dp(30).toFloat()
        isClickable = true
        clipChildren = false
        activity.onBackPressedDispatcher.addCallback(back)
        ui.tourClose.setOnClickListener { close() }
        ui.tourBack.setOnClickListener { go(at - 1) }
        ui.tourNext.setOnClickListener { go(at + 1) }
        ui.tourWords.setOnClickListener { said = steps[at].text.length; speak() }
        ui.tourHost.alpha = 0f
        activity.currentFocus?.let { it.hideKeyboard(); it.clearFocus() }
        fadeIn()
        post { go(0) }
    }

    private fun go(to: Int) {
        if (to >= steps.size) return close()
        at = to
        val step = steps[at]
        ui.tourTitle.text = step.title
        ui.tourCount.text = "${at + 1} of ${steps.size}"
        ui.tourBack.isVisible = at > 0
        ui.tourNext.text = step.next ?: if (at == steps.lastIndex) "Got it" else "Next"
        ui.tourWords.contentDescription = step.text
        ui.tourWords.text = step.text
        said = 0
        ui.tourTayo.play(talking(step, true))
        val target = step.at?.let { Guide.find(root, it) }
        target?.let(::bringIntoView)
        ui.tourHost.animate().cancel()
        ui.tourHost.alpha = 0f
        postDelayed({ place(target); ui.tourHost.animate().alpha(1f).setDuration(220).start(); speak() }, if (target == null) 0 else 60)
    }

    private fun talking(step: Step, on: Boolean) = when {
        step.at == null -> if (on) R.drawable.tayo_wave_talk else R.drawable.tayo_wave
        else -> if (on) R.drawable.tayo_point_talk else R.drawable.tayo_point
    }

    /** The words appear as he says them, with a breath after each sentence. Pressing them shows the rest. */
    private val next = Runnable { said += 1; speak() }
    private fun speak() {
        removeCallbacks(next)
        val words = steps[at].text
        if (!ValueAnimator.areAnimatorsEnabled()) said = words.length
        ui.tourWords.text = SpannableString(words).apply {
            if (said < words.length) setSpan(ForegroundColorSpan(0), said, words.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        if (said >= words.length) { ui.tourTayo.play(talking(steps[at], false)); return }
        val last = words.getOrNull(said - 1)
        postDelayed(next, if (last != null && last in ".!?:") 260 else if (last == ',') 130 else 24)
    }

    /** Scrolls so there's room for both the target and Tayo. */
    private fun bringIntoView(target: View) {
        val scroll = generateSequence(target.parent) { it.parent }.filterIsInstance<NestedScrollView>().firstOrNull() ?: return
        val box = Rect().also(target::getDrawingRect)
        scroll.offsetDescendantRectToMyCoords(target, box)
        scroll.scrollTo(0, (box.top - dp(16)).coerceAtLeast(0))
    }

    private fun place(target: View?) {
        val edge = dp(12)
        val tall = ui.tourHost.height
        val to = RectF()
        if (target == null) {
            to.set(width / 2f, height / 2f, width / 2f, height / 2f)
            ui.tourHost.translationY = (height - tall) / 2f
        } else {
            val mine = IntArray(2).also(::getLocationInWindow)
            val its = IntArray(2).also(target::getLocationInWindow)
            val pad = dp(6)
            val y = its[1] - mine[1]
            val x = its[0] - mine[0]
            to.set(maxOf(x - pad, dp(4)).toFloat(), maxOf(y - pad, dp(4)).toFloat(), minOf(x + target.width + pad, width - dp(4)).toFloat(), minOf(y + target.height + pad, height - dp(4)).toFloat())
            val below = to.bottom + dp(4)
            val above = to.top - tall - edge
            ui.tourHost.translationY = when {
                below + tall + edge <= height -> below
                above >= 0 -> above
                // No room on either side: keep off the top of the target, where its title is
                to.top > height / 2 -> 0f
                else -> (height - tall - edge).toFloat()
            }
        }
        val from = RectF(hole)
        move?.cancel()
        move = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 260
            addUpdateListener {
                val t = it.animatedValue as Float
                hole.set(from.left + (to.left - from.left) * t, from.top + (to.top - from.top) * t, from.right + (to.right - from.right) * t, from.bottom + (to.bottom - from.bottom) * t)
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shade)
        if (hole.width() > 1) canvas.drawRoundRect(hole, dp(16).toFloat(), dp(16).toFloat(), clear)
    }

    override fun onTouchEvent(event: MotionEvent) = true

    private fun close() {
        back.remove()
        removeCallbacks(next)
        animate().alpha(0f).setDuration(180).withEndAction { root.removeView(this) }.start()
    }
}

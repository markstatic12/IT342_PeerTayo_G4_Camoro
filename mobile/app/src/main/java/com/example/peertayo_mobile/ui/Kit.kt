package com.example.peertayo_mobile.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.Animatable
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StyleRes
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.shared.Tone
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar

const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

// ── Sizes, colours, fonts ────────────────────────────────────────────

fun Context.dp(v: Number): Int = (v.toFloat() * resources.displayMetrics.density + 0.5f).toInt()
fun View.dp(v: Number): Int = context.dp(v)
fun Context.color(@ColorRes id: Int): Int = ContextCompat.getColor(this, id)
fun View.color(@ColorRes id: Int): Int = context.color(id)
fun Context.semibold(): Typeface? = ResourcesCompat.getFont(this, R.font.onest_semibold)
val View.inflater: LayoutInflater get() = LayoutInflater.from(context)

fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }

// ── Small helpers ────────────────────────────────────────────────────

/** Shows the text, or hides the view when there is nothing to say. */
fun TextView.showText(value: CharSequence?) {
    text = value
    isVisible = !value.isNullOrEmpty()
}

fun TextView.setTag(label: String, tone: Tone) {
    val (back, ink) = when (tone) {
        Tone.PLAIN -> R.color.track to R.color.ink_2
        Tone.GREEN -> R.color.ok_tint to R.color.ok
        Tone.YELLOW -> R.color.yellow_tint to R.color.yellow_ink
        Tone.RED -> R.color.red_tint to R.color.red
    }
    text = label
    background = rounded(color(back), dp(7).toFloat())
    setTextColor(color(ink))
}

/** "Due tomorrow" in dark yellow when it's close, quiet otherwise. */
fun TextView.setDue(value: String, soon: Boolean) {
    text = value
    setTextColor(color(if (soon) R.color.yellow_ink else R.color.ink_3))
    typeface = ResourcesCompat.getFont(context, if (soon) R.font.onest_semibold else R.font.onest)
}

fun View.fadeIn(delay: Long = 0) {
    alpha = 0f
    animate().alpha(1f).setStartDelay(delay).setDuration(240).start()
}

/** Shows a drawing, moving if it can. */
fun ImageView.play(@DrawableRes id: Int) {
    if (getTag(R.id.playing) == id) return
    setTag(R.id.playing, id)
    setImageResource(id)
    (drawable as? Animatable)?.start()
}

fun View.hideKeyboard() {
    context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(windowToken, 0)
}

fun Context.activity(): Activity? = generateSequence(this) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()

inline fun <reified T : Activity> Context.open(configure: Intent.() -> Unit = {}) = startActivity(Intent(this, T::class.java).apply(configure))

fun text(context: Context, @StyleRes style: Int, value: CharSequence? = null) = TextView(ContextThemeWrapper(context, style), null, 0, style).apply { text = value }

/** [look] is one of the Look.* themes, which choose the button style. */
fun button(context: Context, @StyleRes look: Int, label: String, onClick: () -> Unit) =
    MaterialButton(ContextThemeWrapper(context, look)).apply { text = label; setOnClickListener { onClick() } }

fun MaterialButton.setBusy(busy: Boolean, label: String) {
    isEnabled = !busy
    text = label
}

// ── Lists ────────────────────────────────────────────────────────────

/**
 * Fills this list a piece at a time and always says how much is left, so a long list never makes an endless screen.
 * [row] returns the view for one item; it is added here.
 */
fun <T> LinearLayout.fill(items: List<T>, first: Int = Int.MAX_VALUE, step: Int = 10, gap: Int = 0, row: (T, LinearLayout) -> View) {
    removeAllViews()
    // One leftover isn't worth a button
    var shown = if (items.size - first <= 1) items.size else first
    fun add(from: Int, to: Int) = items.subList(from, to).forEach { item ->
        val view = row(item, this)
        if (gap > 0 && childCount > 0) (view.layoutParams as LinearLayout.LayoutParams).topMargin = dp(gap)
        addView(view)
    }
    add(0, shown)
    if (shown == items.size) return
    val more = button(context, R.style.Look_Quiet, "") {}
    fun label() {
        val left = items.size - shown
        more.text = context.getString(R.string.show_more, minOf(step, left), shown, items.size)
    }
    label()
    more.setOnClickListener {
        removeView(more)
        val next = if (items.size - shown - step <= 1) items.size else shown + step
        add(shown, next)
        shown = next
        if (shown < items.size) { label(); addView(more) }
    }
    addView(more, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(4) })
}

// ── Messages ─────────────────────────────────────────────────────────

/** A message to show on whichever screen comes next, for actions that close the screen they were made on. */
object Later {
    private var message: String? = null
    fun say(text: String) { message = text }
    fun take(): String? = message.also { message = null }
}

fun Activity.toast(message: String, error: Boolean = false) {
    val anchor = listOf(R.id.bottomBar, R.id.guideSubmit, R.id.guideButtons).firstNotNullOfOrNull { id -> findViewById<View>(id)?.takeIf { it.isVisible } }
    Snackbar.make(findViewById(android.R.id.content), message, if (error) 5000 else 3200).apply {
        anchor?.let { anchorView = it }
        animationMode = Snackbar.ANIMATION_MODE_FADE
        view.background = rounded(color(R.color.navy), dp(14).toFloat())
        setBackgroundTint(color(if (error) R.color.red else R.color.navy))
        view.findViewById<TextView>(com.google.android.material.R.id.snackbar_text).apply {
            setTextColor(color(R.color.paper)); textSize = 15.5f; maxLines = 4
        }
    }.show()
}

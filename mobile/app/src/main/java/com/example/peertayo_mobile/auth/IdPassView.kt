package com.example.peertayo_mobile.auth

import android.animation.ObjectAnimator
import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.databinding.ViewIdPassBinding
import com.example.peertayo_mobile.ui.*

/** A school ID that fills itself in as the form is typed. Decorative: it only repeats the fields. */
class IdPassView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
    private val ui = ViewIdPassBinding.inflate(inflater, this)
    private var signingUp = false

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        ui.passCard.rotation = SLANT
        clipChildren = true
    }

    fun setUp(signingUp: Boolean) {
        this.signingUp = signingUp
        setBackgroundColor(if (signingUp) 0xFFFFE6A0.toInt() else color(R.color.sky))
        if (signingUp) ui.passQuarter.background = ui.passQuarter.background.mutate().apply { setTint(color(R.color.yellow)) }
        look(true)
    }

    /** They close their eyes while a password is typed. */
    fun look(open: Boolean) = ui.passPhoto.setImageResource(
        if (signingUp) (if (open) R.drawable.photo_register else R.drawable.photo_register_asleep)
        else if (open) R.drawable.photo_login else R.drawable.photo_login_asleep
    )

    fun show(name: String, email: String, filled: List<Boolean>) {
        write(ui.passName, if (signingUp) name else "Welcome back", "Your name")
        write(ui.passEmail, email, "Your email")
        ui.passDots.removeAllViews()
        filled.forEach { on ->
            ui.passDots.addView(View(context).apply { background = rounded(color(if (on) R.color.accent else R.color.dot_off), dp(8).toFloat()) },
                LinearLayout.LayoutParams(dp(14), dp(14)).apply { marginEnd = dp(6) })
        }
        val count = filled.count { it }
        val ready = count == filled.size
        ui.passCount.text = if (ready) "All set" else "$count of ${filled.size} filled in"
        if (ready && ui.passCheck.visibility != View.VISIBLE) ui.passCheck.fadeIn()
        ui.passCheck.visibility = if (ready) View.VISIBLE else View.INVISIBLE
    }

    private fun write(view: android.widget.TextView, value: String, blank: String) {
        view.text = value.ifBlank { blank }
        view.setTextColor(color(if (value.isBlank()) R.color.ink_3 else if (view === ui.passName) R.color.ink else R.color.ink_2))
    }

    /** A small shake when sign-in is refused. */
    fun slip() {
        ObjectAnimator.ofFloat(ui.passCard, View.ROTATION, SLANT, -5f, 4f, -2f, SLANT).setDuration(620).start()
    }

    private companion object { const val SLANT = -1.2f }
}

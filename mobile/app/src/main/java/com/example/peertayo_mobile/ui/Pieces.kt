package com.example.peertayo_mobile.ui

import android.content.Context
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.text.method.PasswordTransformationMethod
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.databinding.*
import com.example.peertayo_mobile.shared.CRITERIA
import com.example.peertayo_mobile.shared.LOW_SCORE
import com.example.peertayo_mobile.shared.SCALE
import com.example.peertayo_mobile.shared.Scores
import com.example.peertayo_mobile.shared.score

/** A bar with "3 of 6" beside it. */
class ProgressLine @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val bar = BarView(context)
    private val count = text(context, R.style.Text)

    init {
        gravity = Gravity.CENTER_VERTICAL
        count.textSize = 15f
        addView(bar, LayoutParams(0, dp(8), 1f))
        addView(count, LayoutParams(WRAP, WRAP).apply { marginStart = dp(10) })
    }

    fun show(done: Int, total: Int, onBlue: Boolean = false) {
        if (onBlue) {
            bar.trackColor = color(R.color.on_blue_track); bar.barColor = color(R.color.yellow); count.setTextColor(color(R.color.on_blue_2))
        }
        bar.fillTo(if (total == 0) 0f else done / total.toFloat())
        count.text = context.getString(R.string.done_of_total, done, total)
    }
}

/** The ten criteria as bars on the 5-point scale, every value written out. */
class ScoreChart @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    init { orientation = VERTICAL }

    fun show(scores: Scores, digits: Int = 1) {
        if (childCount == 0) CRITERIA.forEach { c ->
            val row = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
            row.addView(text(context, R.style.Text_Sub, c.tick).apply { textSize = 15f }, LayoutParams(dp(116), WRAP))
            row.addView(BarView(context), LayoutParams(0, dp(14), 1f))
            row.addView(text(context, R.style.Text_Strong).apply { textSize = 15f; gravity = Gravity.END }, LayoutParams(dp(38), WRAP))
            addView(row, LayoutParams(MATCH, WRAP).apply { if (childCount > 0) topMargin = dp(11) })
        }
        CRITERIA.forEachIndexed { i, c ->
            val row = getChildAt(i) as LinearLayout
            val value = scores[c.id]?.takeIf { it > 0 }
            val low = value != null && value < LOW_SCORE
            (row.getChildAt(1) as BarView).apply { barColor = color(if (low) R.color.red else R.color.accent); fillTo(((value ?: 0.0) / 5).toFloat(), i * 30L) }
            (row.getChildAt(2) as TextView).apply { text = value?.let { score(it, digits) }.orEmpty(); setTextColor(color(if (low) R.color.red else R.color.ink)) }
            row.contentDescription = "${c.name}: ${if (value == null) "no score yet" else "${score(value, digits)} out of 5"}"
        }
    }
}

/** One criterion as a row of five numbers to press. */
class RatingInput @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    var onRate: (Int) -> Unit = {}
    var value: Int = 0
        set(v) { field = v; (0 until 5).forEach { dot(it).isSelected = it + 1 == v } }

    private fun dot(i: Int) = (getChildAt(i) as ViewGroup).getChildAt(0)

    init {
        (1..5).forEach { n ->
            val cell = LinearLayout(context).apply { orientation = VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
            val dot = object : androidx.appcompat.widget.AppCompatTextView(context) {
                override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
                    super.onInitializeAccessibilityNodeInfo(info)
                    info.className = "android.widget.RadioButton"; info.isCheckable = true; info.isChecked = isSelected
                }
            }.apply {
                text = n.toString(); textSize = 16f; gravity = Gravity.CENTER; typeface = context.semibold()
                setTextColor(ContextCompat.getColorStateList(context, R.color.rate_text)); setBackgroundResource(R.drawable.rate_dot)
                contentDescription = "$n, ${SCALE[n - 1]}"
                setOnClickListener { value = n; onRate(n) }
            }
            cell.addView(dot, LayoutParams(dp(50), dp(50)))
            addView(cell, LayoutParams(0, WRAP, 1f))
        }
    }

    /** What the numbers mean, written once, under the first line. */
    fun nameTheEnds() = listOf(0 to "Poor", 2 to "Fair", 4 to "Excellent").forEach { (i, word) ->
        (getChildAt(i) as ViewGroup).addView(text(context, R.style.Text_Sub, word).apply { setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 12f); maxLines = 1; gravity = Gravity.CENTER; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO })
    }
}

/** A row of choices, one of them picked. */
class TabsView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : HorizontalScrollView(context, attrs) {
    private val row = LinearLayout(context)
    init { isHorizontalScrollBarEnabled = false; addView(row) }

    fun show(options: List<String>, picked: Int, onPick: (Int) -> Unit) {
        row.removeAllViews()
        options.forEachIndexed { i, label ->
            val tab = text(context, R.style.Text_Strong, label).apply {
                textSize = 15.5f; gravity = Gravity.CENTER; setPadding(dp(14), 0, dp(14), 0)
                setBackgroundResource(R.drawable.pick_tab); setTextColor(ContextCompat.getColorStateList(context, R.color.tab_text)); isSelected = i == picked
                setOnClickListener { v ->
                    if (v.isSelected) return@setOnClickListener
                    (0 until row.childCount).forEach { row.getChildAt(it).isSelected = it == i }
                    onPick(i)
                }
            }
            row.addView(tab, LinearLayout.LayoutParams(WRAP, dp(42)).apply { marginEnd = dp(4) })
        }
    }
}

/** A box to type in, with its label, a hint and room for what's wrong. */
class FieldView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val ui: ViewFieldBinding
    private var hint: String? = null
    val input: EditText get() = ui.fieldInput
    var label: String
        get() = ui.fieldLabel.text.toString()
        set(v) { ui.fieldLabel.text = v }
    var value: String
        get() = ui.fieldInput.text.toString()
        set(v) { if (v != value) ui.fieldInput.setText(v) }

    init {
        orientation = VERTICAL
        ui = ViewFieldBinding.inflate(inflater, this)
        val a = context.obtainStyledAttributes(attrs, R.styleable.FieldView)
        ui.fieldLabel.text = a.getString(R.styleable.FieldView_fieldLabel)
        hint = a.getString(R.styleable.FieldView_fieldHint)
        ui.fieldInput.hint = a.getString(R.styleable.FieldView_fieldExample)
        val max = a.getInt(R.styleable.FieldView_fieldMax, 0)
        val lines = a.getInt(R.styleable.FieldView_fieldLines, 1)
        val kind = a.getInt(R.styleable.FieldView_fieldKind, 0)
        a.recycle()
        if (max > 0) ui.fieldInput.filters = arrayOf(InputFilter.LengthFilter(max))
        ui.fieldInput.id = View.generateViewId() // several of these on one screen must not share saved text
        ui.fieldLabel.labelFor = ui.fieldInput.id
        ui.fieldInput.inputType = when (kind) {
            1 -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            2 -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            3, 4 -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            else -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or (if (lines > 1) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0)
        }
        if (lines > 1) { ui.fieldInput.minLines = lines; ui.fieldInput.maxLines = 8; ui.fieldInput.gravity = Gravity.TOP or Gravity.START }
        if (kind >= 3) {
            ui.fieldInput.typeface = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.onest)
            ui.fieldEye.isVisible = true
            ui.fieldEye.setOnClickListener {
                val hidden = ui.fieldInput.transformationMethod is PasswordTransformationMethod
                val at = ui.fieldInput.selectionEnd
                ui.fieldInput.transformationMethod = if (hidden) null else PasswordTransformationMethod.getInstance()
                ui.fieldInput.setSelection(at)
                ui.fieldEye.setImageResource(if (hidden) R.drawable.ph_eye_slash else R.drawable.ph_eye)
                ui.fieldEye.contentDescription = if (hidden) "Hide password" else "Show password"
            }
        }
        ui.fieldInput.setPaddingRelative(dp(13), dp(10), if (kind >= 3) dp(50) else dp(13), dp(10))
        say(null)
    }

    fun setHint(text: String?) { hint = text; if (!ui.fieldInput.isActivated) say(null) }

    /** Writes [error] in red under the box, or puts the hint back. */
    fun say(error: String?) {
        ui.fieldInput.isActivated = error != null
        ui.fieldNote.showText(error ?: hint)
        ui.fieldNote.setTextColor(color(if (error != null) R.color.red else R.color.ink_3))
    }

    fun onChange(run: (String) -> Unit) { ui.fieldInput.doAfterTextChanged { if (ui.fieldInput.isActivated) say(null); run(it.toString()) } }

    fun onDone(run: () -> Unit) {
        ui.fieldInput.imeOptions = EditorInfo.IME_ACTION_DONE
        ui.fieldInput.setOnEditorActionListener { _, _, _ -> run(); true }
    }
}

/** A box to search with. */
class SearchBox @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
    private val ui = ViewSearchBinding.inflate(inflater, this)
    val query: String get() = ui.searchInput.text.toString().trim()
    var placeholder: String
        get() = ui.searchInput.hint.toString()
        set(v) { ui.searchInput.hint = v }
    fun onChange(run: (String) -> Unit) { ui.searchInput.doAfterTextChanged { run(query) } }
    fun clear() = ui.searchInput.setText("")
}

/** A coloured strip with something to know, and maybe something to do about it. */
class NoticeView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    enum class Kind(val back: Int, val ink: Int) {
        YELLOW(R.color.yellow_tint, R.color.ink), BLUE(R.color.accent_tint, R.color.ink), RED(R.color.red_tint, R.color.red_ink)
    }
    private val ui: ViewNoticeBinding

    init {
        orientation = VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
        ui = ViewNoticeBinding.inflate(inflater, this)
    }

    fun show(kind: Kind, title: String?, body: String?, action: String? = null, primary: Boolean = true, onAction: () -> Unit = {}) {
        isVisible = true
        background = rounded(color(kind.back), dp(14).toFloat())
        ui.noticeTitle.showText(title); ui.noticeTitle.setTextColor(color(kind.ink))
        ui.noticeBody.showText(body); ui.noticeBody.setTextColor(color(if (kind == Kind.RED) kind.ink else R.color.ink_2))
        ui.noticePrimary.isVisible = action != null && primary; ui.noticeSecondary.isVisible = action != null && !primary
        listOf(ui.noticePrimary, ui.noticeSecondary).forEach { it.text = action; it.setOnClickListener { onAction() } }
    }
}

/** What a screen says when there's nothing in it yet. */
class EmptyView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val ui: ViewEmptyBinding

    init {
        orientation = VERTICAL
        setBackgroundResource(R.drawable.card); elevation = dp(3).toFloat()
        setPadding(dp(22), dp(24), dp(22), dp(24))
        ui = ViewEmptyBinding.inflate(inflater, this)
    }

    fun show(title: String, body: String, done: Boolean = false, action: String? = null, primary: Boolean = true, onAction: () -> Unit = {}) {
        isVisible = true
        ui.emptyDone.isVisible = done
        ui.emptyTitle.text = title; ui.emptyBody.text = body
        ui.emptyPrimary.isVisible = action != null && primary; ui.emptySecondary.isVisible = action != null && !primary
        listOf(ui.emptyPrimary, ui.emptySecondary).forEach { it.text = action; it.setOnClickListener { onAction() } }
    }
}

/** Grey lines while a screen loads, or what to do when it couldn't. */
class WaitView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    init { orientation = VERTICAL; setBackgroundResource(R.drawable.card); elevation = dp(3).toFloat(); setPadding(dp(22), dp(24), dp(22), dp(24)) }

    fun loading(rows: Int = 6) {
        isVisible = true
        removeAllViews()
        contentDescription = "Loading"
        val width = resources.displayMetrics.widthPixels - dp(76)
        repeat(rows) { i ->
            val bar = View(context).apply { background = rounded(color(R.color.track), dp(4).toFloat()) }
            addView(bar, LayoutParams((width * (0.88f - (i % 3) * 0.17f)).toInt(), dp(16)).apply { if (i > 0) topMargin = dp(18) })
        }
        startAnimation(AlphaAnimation(1f, 0.55f).apply { duration = 900; repeatMode = Animation.REVERSE; repeatCount = Animation.INFINITE })
        removeCallbacks(explain); postDelayed(explain, SLOW)
    }

    /** Long waits only happen when the server was asleep, so say so. */
    private val explain = Runnable {
        clearAnimation(); contentDescription = null
        addView(text(context, R.style.Text_H2, WAKING), 0)
        addView(text(context, R.style.Text_Sub, WAKING_WHY).apply { setPadding(0, dp(6), 0, 0) }, 1)
        (getChildAt(2).layoutParams as LayoutParams).topMargin = dp(18)
    }

    fun failed(what: String, why: String, retry: () -> Unit) {
        isVisible = true
        removeCallbacks(explain); clearAnimation(); removeAllViews(); contentDescription = null
        addView(text(context, R.style.Text_H2, "We couldn’t load $what."))
        addView(text(context, R.style.Text_Sub, why).apply { setPadding(0, dp(6), 0, dp(14)) })
        addView(button(context, R.style.Look_Secondary, "Try again", retry), LayoutParams(WRAP, WRAP))
    }

    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); removeCallbacks(explain) }

    fun hide() { removeCallbacks(explain); clearAnimation(); isVisible = false }

    companion object {
        const val SLOW = 6000L
        const val WAKING = "Waking PeerTayo up"
        const val WAKING_WHY = "Nobody has used it for a while, so this can take a minute or two. After that it’s quick."
    }
}

/** A card with a coloured picture beside its title. */
class PanelView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val ui: ViewPanelHeadBinding

    init {
        orientation = VERTICAL
        setBackgroundResource(R.drawable.card); elevation = dp(3).toFloat()
        setPadding(dp(18), dp(18), dp(18), dp(20))
        ui = ViewPanelHeadBinding.inflate(inflater, this)
        val a = context.obtainStyledAttributes(attrs, R.styleable.PanelView)
        head(a.getResourceId(R.styleable.PanelView_panelIcon, R.drawable.ph_clipboard_text_fill), a.getInt(R.styleable.PanelView_panelTone, 0), a.getString(R.styleable.PanelView_panelTitle).orEmpty(), a.getString(R.styleable.PanelView_panelSub))
        a.recycle()
    }

    fun head(@DrawableRes icon: Int, tone: Int, title: String, sub: String?) { ui.panelIcon.show(icon, tone); ui.panelTitle.text = title; ui.panelSub.showText(sub) }
}

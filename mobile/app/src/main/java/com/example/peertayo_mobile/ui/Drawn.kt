package com.example.peertayo_mobile.ui

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageView
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.shared.initials
import com.example.peertayo_mobile.shared.score

private val TILES = listOf("#cfe1ff", "#ffe6a3", "#d6ecdf", "#ffd9cf", "#dfdcfb", "#cdeaf3", "#f7d9e8").map(Color::parseColor)
private val FILES = listOf("#dbe8ff" to "#1556e8", "#ffe9ad" to "#8a6100", "#ffdcd2" to "#c2492a", "#d3f0e2" to "#17694a", "#e5e1fd" to "#5a47c9")
    .map { (back, ink) -> Color.parseColor(back) to Color.parseColor(ink) }

/** Initials on a small ID-photo tile. The colour follows the name, so it's the same on every screen and on the website. */
class AvatarView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val tile = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = context.semibold(); color = context.color(R.color.ink) }
    private val box = RectF()
    /** Edge drawn around the tile where tiles overlap. */
    var ring = 0

    var name: String = ""
        set(value) {
            field = value
            // The website's hash, kept to 32 bits without a sign
            val hash = value.fold(0L) { h, ch -> (h * 31 + ch.code) and 0xffffffffL }
            tile.color = TILES[(hash % TILES.size).toInt()]
            invalidate()
        }

    /** A tile for "+3 more", or one with a fixed colour. */
    var label: String? = null
    fun more(count: Int) { label = "+$count"; tile.color = color(R.color.navy); ink.color = Color.WHITE; invalidate() }
    fun plain(text: String) { label = text; tile.color = Color.WHITE; invalidate() }

    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    override fun onDraw(canvas: Canvas) {
        val edge = if (ring != 0) dp(2).toFloat() else 0f
        val radius = minOf(dp(8).toFloat(), width * 0.24f)
        if (ring != 0) {
            val fill = tile.color
            tile.color = ring
            box.set(0f, 0f, width.toFloat(), height.toFloat())
            canvas.drawRoundRect(box, radius + edge, radius + edge, tile)
            tile.color = fill
        }
        box.set(edge, edge, width - edge, height - edge)
        canvas.drawRoundRect(box, radius, radius, tile)
        ink.textSize = box.height() * if (label != null && label!!.length > 2) 0.34f else 0.4f
        canvas.drawText(label ?: initials(name), width / 2f, height / 2f - (ink.ascent() + ink.descent()) / 2, ink)
    }
}

/** Overlapping tiles, with a count for whoever doesn't fit. */
class AvatarStack @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    fun show(names: List<String>, max: Int = 4, size: Int = 30, ring: Int = color(R.color.paper)) {
        removeAllViews()
        fun add(configure: AvatarView.() -> Unit) = addView(AvatarView(context).apply { this.ring = ring; configure() },
            LayoutParams(dp(size + 4), dp(size + 4)).apply { if (childCount > 0) marginStart = -dp(8) })
        names.take(max).forEach { add { name = it } }
        if (names.size > max) add { more(names.size - max) }
        contentDescription = names.joinToString()
    }
}

/** Picture on a coloured tile. For a form the colour follows its id, so it's the same on every screen. */
class TileIcon @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : AppCompatImageView(context, attrs) {
    init { scaleType = ImageView.ScaleType.FIT_CENTER; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    fun form(id: Long) = show(R.drawable.ph_clipboard_text_fill, (id % FILES.size).toInt())
    fun show(@DrawableRes icon: Int, tone: Int) = FILES[tone].let { (back, ink) -> show(icon, back, ink) }
    fun show(@DrawableRes icon: Int, back: Int, ink: Int) {
        setImageResource(icon)
        imageTintList = ColorStateList.valueOf(ink)
        background = rounded(back, dp(12).toFloat())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val pad = (w * 0.22f).toInt()
        post { setPadding(pad, pad, pad, pad) }
    }
}

/** A bar that fills smoothly up to [fraction]. */
class BarView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private var shown = 0f
    private var run: ValueAnimator? = null
    var trackColor = color(R.color.track)
        set(v) { field = v; invalidate() }
    var barColor = color(R.color.accent)
        set(v) { field = v; invalidate() }

    fun fillTo(fraction: Float, delay: Long = 0, smooth: Boolean = true) {
        val target = fraction.coerceIn(0f, 1f)
        run?.cancel()
        if (!smooth || target == shown) { shown = target; invalidate(); return }
        run = ValueAnimator.ofFloat(shown, target).apply {
            duration = 620; startDelay = delay; interpolator = DecelerateInterpolator(2f)
            addUpdateListener { shown = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val r = height / 2f
        paint.color = trackColor
        box.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(box, r, r, paint)
        if (shown <= 0f) return
        paint.color = barColor
        box.right = maxOf(height.toFloat(), width * shown)
        canvas.drawRoundRect(box, r, r, paint)
    }
}

/** An average as five dots filled up to the score. */
class ScoreDots @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var value = 0.0
    private var onBlue = false

    fun show(value: Double?, onBlue: Boolean = false) {
        this.value = value ?: 0.0
        this.onBlue = onBlue
        contentDescription = if (this.value > 0) "${score(value)} out of 5" else "No score yet"
        invalidate()
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val h = resolveSize(dp(18), heightSpec)
        setMeasuredDimension(h * 5 + dp(3) * 4, h)
    }

    override fun onDraw(canvas: Canvas) {
        val size = height.toFloat()
        for (i in 0 until 5) {
            val x = i * (size + dp(3))
            paint.color = if (onBlue) color(R.color.on_blue_track) else color(R.color.dot_off)
            canvas.drawCircle(x + size / 2, size / 2, size / 2, paint)
            val part = (value - i).coerceIn(0.0, 1.0).toFloat()
            if (part <= 0f) continue
            paint.color = if (onBlue) Color.WHITE else color(R.color.accent)
            canvas.save()
            canvas.clipRect(x, 0f, x + size * part, size)
            canvas.drawCircle(x + size / 2, size / 2, size / 2, paint)
            canvas.restore()
        }
    }
}

/** A line along the bottom of a row in a list. */
class Underline(context: Context) : android.graphics.drawable.Drawable() {
    private val paint = Paint().apply { color = context.color(R.color.line_strong) }
    private val thick = maxOf(1, context.dp(0.75f))
    override fun draw(canvas: Canvas) = canvas.drawRect(bounds.left.toFloat(), (bounds.bottom - thick).toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat(), paint)
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(filter: android.graphics.ColorFilter?) = Unit
    @Deprecated("Required by Drawable") override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
}

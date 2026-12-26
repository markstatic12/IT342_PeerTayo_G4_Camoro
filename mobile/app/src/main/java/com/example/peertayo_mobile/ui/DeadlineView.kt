package com.example.peertayo_mobile.ui

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.databinding.ViewDeadlineBinding
import com.example.peertayo_mobile.shared.endOfDay
import com.example.peertayo_mobile.shared.formatDayAndTime
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Calendar
import java.util.TimeZone

/** When a form closes: a date and time to pick, with the usual choices one press away. */
class DeadlineView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val ui: ViewDeadlineBinding
    var onPick: (Long) -> Unit = {}
    var label: String
        get() = ui.deadlineLabel.text.toString()
        set(v) { ui.deadlineLabel.text = v }

    var value: Long? = null
        set(v) {
            field = v
            ui.deadlineValue.text = v?.let(::formatDayAndTime) ?: "Pick a date and time"
            ui.deadlineValue.setTextColor(color(if (v == null) R.color.ink_3 else R.color.ink))
            PRESETS.forEachIndexed { i, (days, _) -> ui.deadlinePresets.getChildAt(i).isSelected = v == endOfDay(days) }
        }

    init {
        orientation = VERTICAL
        ui = ViewDeadlineBinding.inflate(inflater, this)
        PRESETS.forEach { (days, name) ->
            ui.deadlinePresets.addView(text(context, R.style.Text_Strong, name).apply {
                gravity = Gravity.CENTER; textSize = 15.5f; setPadding(dp(14), 0, dp(14), 0)
                setBackgroundResource(R.drawable.pick_chip); setTextColor(ContextCompat.getColorStateList(context, R.color.pick_text))
                setOnClickListener { choose(endOfDay(days)) }
            }, LayoutParams(WRAP, dp(42)).apply { marginEnd = dp(8) })
        }
        ui.deadlineBox.setOnClickListener { pickDate() }
        value = null
        say(null)
    }

    fun say(error: String?) {
        ui.deadlineBox.isActivated = error != null
        ui.deadlineNote.text = error ?: "Ratings close at this time."
        ui.deadlineNote.setTextColor(color(if (error != null) R.color.red else R.color.ink_3))
    }

    private fun choose(millis: Long) { value = millis; say(null); onPick(millis) }

    private fun pickDate() {
        val screen = context.activity() as? AppCompatActivity ?: return
        // The date picker thinks in UTC days, so the local day is carried over by its numbers
        fun utcDay(millis: Long): Long {
            val local = Calendar.getInstance().apply { timeInMillis = millis }
            return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(local[Calendar.YEAR], local[Calendar.MONTH], local[Calendar.DAY_OF_MONTH]) }.timeInMillis
        }
        val start = maxOf(value ?: endOfDay(7), System.currentTimeMillis())
        val limits = CalendarConstraints.Builder().setValidator(DateValidatorPointForward.from(utcDay(System.currentTimeMillis()))).build()
        MaterialDatePicker.Builder.datePicker().setTitleText("Last day to rate").setSelection(utcDay(start)).setCalendarConstraints(limits).setPositiveButtonText("Next").build().apply {
            addOnPositiveButtonClickListener { day -> pickTime(screen, day) }
            showNow(screen.supportFragmentManager, "date")
            // Days are picked from the calendar only, so the switch to typing a date goes
            view?.findViewById<View>(com.google.android.material.R.id.mtrl_picker_header_toggle)?.visibility = View.GONE
        }
    }

    private fun pickTime(screen: AppCompatActivity, day: Long) {
        val now = Calendar.getInstance().apply { timeInMillis = value ?: endOfDay(7) }
        val time = MaterialTimePicker.Builder().setTimeFormat(TimeFormat.CLOCK_12H).setHour(now[Calendar.HOUR_OF_DAY]).setMinute(now[Calendar.MINUTE]).setTitleText("Closes at").setPositiveButtonText("Set deadline").build()
        time.addOnPositiveButtonClickListener {
            val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = day }
            choose(Calendar.getInstance().apply { clear(); set(utc[Calendar.YEAR], utc[Calendar.MONTH], utc[Calendar.DAY_OF_MONTH], time.hour, time.minute) }.timeInMillis)
        }
        time.show(screen.supportFragmentManager, "time")
    }

    private companion object { val PRESETS = listOf(3 to "3 days", 7 to "1 week", 14 to "2 weeks") }
}

package com.example.peertayo_mobile.ui

import android.app.Activity
import android.content.Context
import android.content.DialogInterface
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.databinding.ItemMenuBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** One line of a menu. [wait] says what has to happen first; while there is one, it can't be pressed. */
class MenuLine(@DrawableRes val icon: Int, val label: String, val wait: String? = null, val danger: Boolean = false, val run: () -> Unit)

fun showMenu(anchor: View, lines: List<MenuLine>, header: View? = null) {
    val panel = LinearLayout(anchor.context).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.menu_panel)
        setPadding(dp(8), dp(8), dp(8), dp(8))
    }
    val popup = PopupWindow(panel, anchor.dp(252), ViewGroup.LayoutParams.WRAP_CONTENT, true)
    header?.let(panel::addView)
    lines.forEach { line ->
        val row = ItemMenuBinding.inflate(anchor.inflater, panel, true)
        val off = line.wait != null
        val ink = anchor.color(if (line.danger) R.color.red else if (off) R.color.ink_3 else R.color.ink)
        row.icon.setImageResource(line.icon)
        row.icon.setColorFilter(if (line.danger) ink else anchor.color(if (off) R.color.line_strong else R.color.ink_3))
        row.label.text = line.label
        row.label.setTextColor(ink)
        row.note.showText(line.wait)
        row.root.isEnabled = !off
        row.root.setOnClickListener { popup.dismiss(); line.run() }
    }
    popup.elevation = anchor.dp(12).toFloat()
    popup.animationStyle = R.style.PopFade
    popup.setBackgroundDrawable(rounded(anchor.color(R.color.paper), anchor.dp(18).toFloat()))
    popup.showAsDropDown(anchor, anchor.width - popup.width, anchor.dp(4))
}

fun Context.dialog(title: String, body: CharSequence? = null, content: View? = null): MaterialAlertDialogBuilder =
    MaterialAlertDialogBuilder(this).setTitle(title).setMessage(body).apply { content?.let(::setView) }

/** Asks before something that matters. [onYes] gets the dialog so it can stay open, waiting, until the work is done. */
fun Context.confirm(title: String, body: String, yes: String, danger: Boolean = false, no: String = "Cancel", onYes: () -> Unit) {
    val dialog = dialog(title, body).setPositiveButton(yes) { _, _ -> onYes() }.setNegativeButton(no, null).show()
    if (danger) dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(color(R.color.red))
    dialog.unbusy()
}

private fun AlertDialog.unbusy() {
    // Long messages scroll; the buttons stay readable
    listOf(DialogInterface.BUTTON_POSITIVE, DialogInterface.BUTTON_NEGATIVE).forEach { getButton(it)?.isAllCaps = false }
}

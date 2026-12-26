package com.example.peertayo_mobile.shared

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val DAY = 86_400_000L
private const val ISO = "yyyy-MM-dd'T'HH:mm:ss"

private fun pattern(p: String) = SimpleDateFormat(p, Locale.US)

fun plural(n: Int, one: String, many: String = "${one}s") = "$n ${if (n == 1) one else many}"

fun initials(name: String): String {
    val words = name.split(" ").filter { it.isNotBlank() }
    if (words.isEmpty()) return "?"
    return (words.first().take(1) + if (words.size > 1) words.last().take(1) else "").uppercase()
}

fun firstName(name: String) = name.substringBefore(' ')

/** The server's local date-time, with or without seconds, as milliseconds. */
fun parseDate(iso: String?): Long? {
    if (iso.isNullOrBlank()) return null
    val text = if (iso.length == 16) "$iso:00" else iso.take(19)
    return runCatching { pattern(ISO).parse(text)?.time }.getOrNull()
}

fun toIso(millis: Long): String = pattern(ISO).format(Date(millis))

fun formatDate(iso: String?) = parseDate(iso)?.let { pattern("MMM d, yyyy").format(Date(it)) } ?: "No date"

fun formatDateTime(iso: String?) = parseDate(iso)?.let { pattern("MMM d, h:mm a").format(Date(it)) } ?: "No date"

fun formatDayAndTime(millis: Long): String = pattern("EEE, MMM d, yyyy, h:mm a").format(Date(millis))

/** Month and day for a calendar chip: "Dec" to "29". */
fun monthAndDay(iso: String?): Pair<String, String> =
    parseDate(iso)?.let { pattern("MMM").format(Date(it)) to pattern("d").format(Date(it)) } ?: ("" to "")

fun isPast(iso: String?): Boolean = parseDate(iso)?.let { it <= System.currentTimeMillis() } ?: false

fun isDueSoon(iso: String?): Boolean {
    val left = (parseDate(iso) ?: return false) - System.currentTimeMillis()
    return left in 1..3 * DAY
}

/** Whole days until a date, counted by the calendar: today is 0, tomorrow is 1. */
fun daysLeft(iso: String?): Int {
    val due = parseDate(iso) ?: return Int.MAX_VALUE
    val midnight = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return Math.floorDiv(due - midnight, DAY).toInt()
}

fun countdown(iso: String?) = when (val days = daysLeft(iso)) {
    0 -> "Last day"
    1 -> "1 day left"
    else -> "$days days left"
}

/** "Due today, 11:59 PM", "Due tomorrow, ...", "Due Jan 2, ...", "Closed Jan 2, ..." */
fun dueText(iso: String?): String {
    val due = parseDate(iso) ?: return "No deadline"
    if (isPast(iso)) return "Closed ${formatDateTime(iso)}"
    val time = pattern("h:mm a").format(Date(due))
    return when (daysLeft(iso)) {
        0 -> "Due today, $time"
        1 -> "Due tomorrow, $time"
        else -> "Due ${formatDateTime(iso)}"
    }
}

fun timeAgo(iso: String?): String {
    val then = parseDate(iso) ?: return ""
    val mins = ((System.currentTimeMillis() - then) / 60_000).coerceAtLeast(0)
    return when {
        mins < 1 -> "just now"
        mins < 60 -> "$mins min ago"
        mins < 1440 -> "${mins / 60} hr ago"
        else -> formatDate(iso)
    }
}

/** 11:59 PM, [days] from today. */
fun endOfDay(days: Int): Long = Calendar.getInstance().apply {
    add(Calendar.DAY_OF_YEAR, days)
    set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

fun hasScore(v: Double?) = v != null && v > 0

fun score(v: Double?, digits: Int = 1): String = if (hasScore(v)) String.format(Locale.US, "%.${digits}f", v) else "n/a"

fun List<Double>.mean(): Double? = if (isEmpty()) null else average()

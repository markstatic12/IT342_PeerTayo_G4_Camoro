package com.example.peertayo_mobile.evaluation

import com.example.peertayo_mobile.shared.CRITERIA
import com.example.peertayo_mobile.shared.hasScore
import com.example.peertayo_mobile.shared.score
import com.example.peertayo_mobile.ui.RecordRow

/** The class table as a file for a spreadsheet. */
object RecordCsv {
    /** Every cell is quoted, and a name that starts like a formula can't run as one. */
    private fun cell(value: String?): String {
        val text = value.orEmpty()
        val safe = if (text.firstOrNull()?.let { it in "=+-@\t\r" } == true) "'$text" else text
        return "\"${safe.replace("\"", "\"\"")}\""
    }

    private fun mark(v: Double?) = if (hasScore(v)) score(v, 2) else ""

    fun write(rows: List<RecordRow>): String {
        val head = listOf("Name", "Average") + CRITERIA.map { it.name } + "Ratings in"
        val lines = rows.map { r -> listOf(r.name, mark(r.overall)) + CRITERIA.map { mark(r.scores[it.id]) } + r.ratings }
        return "\uFEFF" + (listOf(head) + lines).joinToString("\r\n") { line -> line.joinToString(",", transform = ::cell) }
    }

    fun fileName(title: String) = title.replace(Regex("[^\\p{L}\\p{N}]+"), "-").trim('-').ifEmpty { "results" } + ".csv"
}

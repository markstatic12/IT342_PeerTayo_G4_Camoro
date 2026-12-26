package com.example.peertayo_mobile.shared

import androidx.annotation.DrawableRes
import com.example.peertayo_mobile.R
import com.example.peertayo_mobile.data.model.CriterionAverage

/** One line of the rating sheet. [id] must match the server's list, or ratings are saved under the wrong criterion. */
class Criterion(val id: Int, val name: String, val short: String, val tick: String, val desc: String, @DrawableRes val icon: Int)

/** The ten fixed criteria, in the order and with the ids the server and the website use. */
val CRITERIA = listOf(
    Criterion(1, "Quality of Work", "Quality", "Quality", "Work is accurate, thorough and well organized.", R.drawable.ph_criterion_1),
    Criterion(2, "Reliability & Dependability", "Reliability", "Reliability", "Does what they said they would do.", R.drawable.ph_criterion_2),
    Criterion(3, "Collaboration & Teamwork", "Teamwork", "Teamwork", "Works well with others and helps the group along.", R.drawable.ph_criterion_3),
    Criterion(4, "Communication Skills", "Communication", "Comms", "Explains clearly, listens, and replies on time.", R.drawable.ph_criterion_4),
    Criterion(5, "Initiative & Proactiveness", "Initiative", "Initiative", "Starts on things without having to be asked.", R.drawable.ph_criterion_5),
    Criterion(6, "Problem Solving", "Problem solving", "Problem solving", "Thinks problems through and offers workable fixes.", R.drawable.ph_criterion_6),
    Criterion(7, "Professionalism & Conduct", "Conduct", "Conduct", "Stays respectful, honest and positive.", R.drawable.ph_criterion_7),
    Criterion(8, "Time Management", "Time", "Time", "Meets deadlines without rushing the work.", R.drawable.ph_criterion_8),
    Criterion(9, "Adaptability & Learning", "Adaptability", "Adapting", "Takes feedback well and adjusts to change.", R.drawable.ph_criterion_9),
    Criterion(10, "Overall Contribution", "Contribution", "Overall", "Their overall share in what the group produced.", R.drawable.ph_criterion_10)
)

val SCALE = listOf("Poor", "Below average", "Fair", "Good", "Excellent")

/** Averages below this are written in red, the way failing marks are. */
const val LOW_SCORE = 3.0
const val MAX_COMMENT = 1000

typealias Scores = Map<Int, Double>

fun List<CriterionAverage>?.toScores(): Scores = orEmpty().associate { it.criteriaId to it.average }

/** Plain summary of the strongest and weakest criteria. Skips a side when more than two tie for it. */
fun highLow(scores: Scores): String? {
    val rated = CRITERIA.mapNotNull { c -> scores[c.id]?.takeIf { it > 0 }?.let { c to it } }
    if (rated.isEmpty()) return null
    val low = rated.minOf { it.second }
    val high = rated.maxOf { it.second }
    if (high - low < 0.05) return null
    fun say(word: String, target: Double): String? {
        val names = rated.filter { kotlin.math.abs(it.second - target) < 0.005 }.map { it.first.name }
        return if (names.size <= 2) "$word: ${names.joinToString(" and ")} at ${score(target)}." else null
    }
    return listOfNotNull(say("Strongest", high), say("Lowest", low)).joinToString(" ").ifEmpty { null }
}

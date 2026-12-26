package com.example.peertayo_mobile

import com.example.peertayo_mobile.data.model.CreatedEvaluation
import com.example.peertayo_mobile.data.model.MyResultsResponse
import com.example.peertayo_mobile.data.model.PendingEvaluation
import com.example.peertayo_mobile.shared.*
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormsTest {
    private val soon = toIso(System.currentTimeMillis() + 86_400_000)
    private val later = toIso(System.currentTimeMillis() + 20 * 86_400_000L)
    private val gone = toIso(System.currentTimeMillis() - 86_400_000)

    private fun form(progress: String, released: Boolean? = false, deadline: String = later, status: String = "ACTIVE") = CreatedEvaluation(
        1, "Sprint", "", deadline, status, "ANONYMOUS", progress, progress.substringBefore('/').toInt(), false, released
    )

    @Test
    fun `a finished form asks to be released, then says it was`() {
        assertEquals("Ready to release", form("6/6").formStatus.label)
        assertTrue(form("6/6").formStatus.ready)
        assertEquals("Released", form("6/6", released = true).formStatus.label)
        assertEquals("Open", form("2/6").formStatus.label)
    }

    @Test
    fun `a form nobody answered needs a look`() {
        val status = form("0/6", deadline = gone, status = "CLOSED").formStatus
        assertEquals(FormKey.ATTENTION, status.key)
        assertTrue(status.stalled)
    }

    @Test
    fun `only an open form is still waiting for ratings`() {
        assertEquals(4, form("2/6").ratingsLeft)
        assertEquals(0, form("2/6", deadline = gone).ratingsLeft)
    }

    @Test
    fun `rows become forms, soonest first and closed last`() {
        fun row(id: Long, person: Long, deadline: String) = PendingEvaluation(id, person, "Form $id", deadline, "Person $person", 9, "Ana", "IDENTIFIED")
        val forms = listOf(row(1, 1, gone), row(2, 2, later), row(3, 3, soon), row(2, 4, later)).toForms()
        assertEquals(listOf(3L, 2L, 1L), forms.map { it.id })
        assertEquals(2, forms[1].people.size)
        assertEquals(listOf("Do these first", "Later", "Closed before you finished"), byUrgency(forms).map { it.title })
    }

    @Test
    fun `the server's results can be read`() {
        val json = """{"results":{"overallAverage":3.5,"totalResponses":1,"questionAverages":[{"criteriaId":1,"criteriaName":"Quality of Work","average":3.56}],
            "comments":["Clear."],"evaluations":[{"evaluationId":18,"title":"Sprint 2","createdByName":"Tess","createdById":8,"evaluationMode":"IDENTIFIED","responses":1,
            "overallAverage":3.5,"criteriaAverages":[{"criteriaId":1,"average":5}],"comments":[{"evaluatorName":"Paolo","comment":"Clear.","submittedAt":"2026-12-26T13:07:12.634928"}],"archived":false}],
            "waiting":[{"evaluationId":17,"title":"Capstone","createdById":8}]}}"""
        val results = Gson().fromJson(json, MyResultsResponse::class.java).results!!
        assertEquals("Paolo", results.evaluations!![0].comments!![0].evaluatorName)
        assertEquals(1, results.evaluations!![0].responses)
        assertEquals("Capstone", results.waiting!![0].title)
    }

    @Test
    fun `dates read with or without seconds`() {
        assertEquals("Jan 13, 2027", formatDate("2027-01-13T13:07"))
        assertEquals("Jan 13, 1:07 PM", formatDateTime("2027-01-13T13:07:12.600409"))
        assertFalse(isPast(null))
        assertEquals("No deadline", dueText(null))
    }

    @Test
    fun `strongest and lowest are named unless too many tie`() {
        assertEquals("Strongest: Quality of Work at 5.0. Lowest: Time Management at 2.0.", highLow(mapOf(1 to 5.0, 2 to 4.0, 8 to 2.0)))
        assertNull(highLow(mapOf(1 to 4.0, 2 to 4.0)))
    }
}

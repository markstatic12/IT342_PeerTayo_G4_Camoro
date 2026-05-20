package com.example.peertayo_mobile.evaluation

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.peertayo_mobile.data.model.UserResponse
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CreateEvaluationViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var viewModel: CreateEvaluationViewModel
    private val user1 = UserResponse(1, "Alice", "Smith", "alice@example.com", null, listOf("USER"))
    private val user2 = UserResponse(2, "Bob", "Jones", "bob@example.com", null, listOf("USER"))

    @Before
    fun setup() {
        viewModel = CreateEvaluationViewModel()
    }

    @Test
    fun `test evaluator can also be an evaluatee for group evaluation`() {
        // Given user1 is in evaluatees
        viewModel.addEvaluatees(listOf(user1))
        assertTrue(viewModel.evaluatees.value?.any { it.id == 1L } == true)

        // When user1 is added to evaluators
        viewModel.addEvaluators(listOf(user1))

        // Then user1 remains in both lists because group evaluation allows overlap
        assertTrue(viewModel.evaluatees.value?.any { it.id == 1L } == true)
        assertTrue(viewModel.evaluators.value?.any { it.id == 1L } == true)
    }

    @Test
    fun `test evaluatee can also be an evaluator for group evaluation`() {
        // Given user1 is in evaluators
        viewModel.addEvaluators(listOf(user1))
        assertTrue(viewModel.evaluators.value?.any { it.id == 1L } == true)

        // When user1 is added to evaluatees
        viewModel.addEvaluatees(listOf(user1))

        // Then user1 remains in both lists because group evaluation allows overlap
        assertTrue(viewModel.evaluators.value?.any { it.id == 1L } == true)
        assertTrue(viewModel.evaluatees.value?.any { it.id == 1L } == true)
    }

    @Test
    fun `test participant step is valid when lists overlap`() {
        assertFalse(viewModel.isValidStep(2))

        viewModel.addEvaluators(listOf(user1, user2))
        viewModel.addEvaluatees(listOf(user1))

        assertTrue(viewModel.isValidStep(2))
    }
}

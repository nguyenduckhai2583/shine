package com.example.shine.feature.planix

import com.example.shine.core.common.ui.UiText
import com.example.shine.core.testing.data.testProject
import com.example.shine.core.testing.repository.FakePlanixRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlanixDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val planixRepository = FakePlanixRepository()

    @Test
    fun projectExists_whenObserved_emitsSuccess() = runTest {
        val expectedProject = testProject(id = "proj-1", name = "Mobile App Redesign", prefix = "MAR")
        planixRepository.sendProjects(listOf(expectedProject))

        val viewModel = PlanixDetailViewModel("proj-1", planixRepository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertTrue(state is PlanixDetailUiState.Success)
        assertEquals(expectedProject, (state as PlanixDetailUiState.Success).project)
    }

    @Test
    fun projectMissing_whenObserved_emitsError() = runTest {
        planixRepository.sendProjects(emptyList())

        val viewModel = PlanixDetailViewModel("proj-999", planixRepository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertTrue(state is PlanixDetailUiState.Error)
        assertEquals(
            UiText.Resource(R.string.error_project_not_found),
            (state as PlanixDetailUiState.Error).message,
        )
    }
}

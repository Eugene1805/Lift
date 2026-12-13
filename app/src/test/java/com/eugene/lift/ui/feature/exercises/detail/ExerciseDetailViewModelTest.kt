package com.eugene.lift.ui.feature.exercises.detail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.DistanceUnit
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.ExerciseHistoryEntry
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.UserSettings
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSet
import com.eugene.lift.domain.usecase.exercise.GetExerciseDetailUseCase
import com.eugene.lift.domain.usecase.exercise.GetExerciseHistoryUseCase
import com.eugene.lift.domain.usecase.settings.GetSettingsUseCase
import com.eugene.lift.util.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

class ExerciseDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var getExerciseDetailUseCase: GetExerciseDetailUseCase
    private lateinit var getExerciseHistoryUseCase: GetExerciseHistoryUseCase
    private lateinit var getSettingsUseCase: GetSettingsUseCase

    private val bench = Exercise(
        id = "ex_bench",
        name = "Bench Press (Barbell)",
        category = ExerciseCategory.BARBELL,
        measureType = MeasureType.REPS_AND_WEIGHT,
        instructions = "Press bar.",
        imagePath = null,
        bodyParts = listOf(BodyPart.CHEST)
    )

    @Before
    fun setup() {
        getExerciseDetailUseCase = mockk()
        getExerciseHistoryUseCase = mockk()
        getSettingsUseCase = mockk()
    }

    @Test
    fun `uiState loads exercise, history, and settings and switches tab on event`() = runTest {
        val entries = listOf(
            ExerciseHistoryEntry(
                sessionId = "s1",
                sessionName = "Push Day",
                date = LocalDateTime.of(2026, 4, 10, 12, 0),
                completedSets = listOf(WorkoutSet("w1", weight = 80.0, reps = 10, completed = true))
            )
        )
        every { getExerciseDetailUseCase("ex_bench") } returns flowOf(bench)
        every { getExerciseHistoryUseCase("ex_bench", MeasureType.REPS_AND_WEIGHT) } returns flowOf(entries)
        every { getSettingsUseCase() } returns flowOf(
            UserSettings(weightUnit = WeightUnit.LBS, distanceUnit = DistanceUnit.MILES)
        )

        val viewModel = ExerciseDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("exerciseId" to "ex_bench")),
            getExerciseDetailUseCase = getExerciseDetailUseCase,
            getExerciseHistoryUseCase = getExerciseHistoryUseCase,
            getSettingsUseCase = getSettingsUseCase
        )

        viewModel.uiState.test {
            val loaded = awaitItem().let { if (it.isLoading) awaitItem() else it }
            assertFalse(loaded.isLoading)
            assertEquals("ex_bench", loaded.exercise?.id)
            assertEquals(ExerciseDetailTab.ABOUT, loaded.selectedTab)
            assertEquals(1, loaded.historyEntries.size)
            assertEquals(WeightUnit.LBS, loaded.weightUnit)
            assertEquals(DistanceUnit.MILES, loaded.distanceUnit)

            viewModel.onEvent(ExerciseDetailUiEvent.TabSelected(ExerciseDetailTab.HISTORY))
            val switched = awaitItem()
            assertEquals(ExerciseDetailTab.HISTORY, switched.selectedTab)
        }
    }
}

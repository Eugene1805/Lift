package com.eugene.lift.ui.feature.profile

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.UserProfile
import com.eugene.lift.domain.model.UserSettings
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutSet
import com.eugene.lift.domain.repository.SettingsRepository
import com.eugene.lift.domain.repository.WorkoutRepository
import com.eugene.lift.domain.usecase.exercise.GetExerciseProgressionUseCase
import com.eugene.lift.domain.usecase.exercise.GetExercisesUseCase
import com.eugene.lift.domain.usecase.profile.AchievementEvaluator
import com.eugene.lift.domain.usecase.profile.BodyPartFrequencyCalculator
import com.eugene.lift.domain.usecase.profile.GetCurrentProfileUseCase
import com.eugene.lift.domain.usecase.profile.MascotMoodResolver
import com.eugene.lift.domain.usecase.profile.TrainingInsightsAnalyzer
import com.eugene.lift.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `loadProfile and concurrent calculateStats never leave isLoading stuck true`() = runTest {
        val profile = UserProfile(id = "user-1", username = "eugene", displayName = "Eugene")
        val today = LocalDate.now()
        val sessions = List(45) { weekIdx ->
            val date = today.minusWeeks(weekIdx.toLong())
            WorkoutSession(
                id = "s-$weekIdx",
                templateId = null,
                name = "Workout $weekIdx",
                date = date.atTime(18, 0),
                durationSeconds = 3600L,
                exercises = listOf(
                    SessionExercise(
                        id = "se-$weekIdx",
                        exercise = Exercise(
                            id = "bench",
                            name = "Bench Press",
                            category = ExerciseCategory.BARBELL,
                            measureType = MeasureType.REPS_AND_WEIGHT,
                            instructions = "",
                            imagePath = "",
                            bodyParts = listOf(BodyPart.CHEST)
                        ),
                        sets = listOf(
                            WorkoutSet(
                                id = "set-$weekIdx",
                                weight = 80.0,
                                reps = 10,
                                completed = true
                            )
                        )
                    )
                )
            )
        }

        val getCurrentProfileUseCase = mockk<GetCurrentProfileUseCase>()
        coEvery { getCurrentProfileUseCase.getOrCreate() } returns profile
        every { getCurrentProfileUseCase() } returns flowOf(profile)

        val workoutRepository = mockk<WorkoutRepository>()
        every { workoutRepository.getHistory(null, null) } returns flow {
            delay(50)
            emit(sessions)
        }

        val getExercisesUseCase = mockk<GetExercisesUseCase>()
        every { getExercisesUseCase(any()) } returns flowOf(emptyList())

        val getExerciseProgressionUseCase = mockk<GetExerciseProgressionUseCase>(relaxed = true)

        val settingsRepository = mockk<SettingsRepository>(relaxed = true)
        every { settingsRepository.getSettings() } returns flowOf(UserSettings(weightUnit = WeightUnit.KG))
        every { settingsRepository.getTrackedExerciseIds() } returns flowOf(emptyList())

        val statsCalculator = ProfileStatsCalculator()
        val viewModel = ProfileViewModel(
            getCurrentProfileUseCase = getCurrentProfileUseCase,
            workoutRepository = workoutRepository,
            getExercisesUseCase = getExercisesUseCase,
            getExerciseProgressionUseCase = getExerciseProgressionUseCase,
            settingsRepository = settingsRepository,
            statsCalculator = statsCalculator,
            mascotMoodResolver = MascotMoodResolver(),
            achievementEvaluator = AchievementEvaluator(statsCalculator),
            insightsAnalyzer = TrainingInsightsAnalyzer(),
            bodyPartFrequencyCalculator = BodyPartFrequencyCalculator()
        )

        // Allow both loadProfile() and Dispatchers.Default calculateStats() to settle.
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        Thread.sleep(150)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.profile)
        assertEquals("Eugene", state.profile?.displayName)
        assertEquals(45, state.totalWorkouts)
        assertEquals(45, state.currentStreak)
        assertEquals(45, state.longestStreak)
    }
}

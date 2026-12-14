package com.eugene.lift.ui.feature.workout.generator

import com.eugene.lift.core.util.SafeExecutor
import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.MuscleFocus
import com.eugene.lift.domain.repository.ExerciseRepository
import com.eugene.lift.domain.repository.FolderRepository
import com.eugene.lift.domain.repository.TemplateRepository
import com.eugene.lift.domain.usecase.generator.GenerateRoutinePlanUseCase
import com.eugene.lift.domain.usecase.generator.RoutineGeneratorEngine
import com.eugene.lift.domain.usecase.generator.SaveGeneratedRoutineUseCase
import com.eugene.lift.util.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoutineGeneratorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val catalog = listOf(
        Exercise("1", "Bench Press", ExerciseCategory.BARBELL, MeasureType.REPS_AND_WEIGHT, "", null, listOf(BodyPart.CHEST, BodyPart.TRICEPS)),
        Exercise("2", "Incline Dumbbell Press", ExerciseCategory.DUMBBELL, MeasureType.REPS_AND_WEIGHT, "", null, listOf(BodyPart.CHEST, BodyPart.FRONT_DELTS)),
        Exercise("3", "Barbell Row", ExerciseCategory.BARBELL, MeasureType.REPS_AND_WEIGHT, "", null, listOf(BodyPart.LATS, BodyPart.TRAPS)),
        Exercise("4", "Overhead Press", ExerciseCategory.BARBELL, MeasureType.REPS_AND_WEIGHT, "", null, listOf(BodyPart.FRONT_DELTS, BodyPart.TRICEPS)),
        Exercise("5", "Back Squat", ExerciseCategory.BARBELL, MeasureType.REPS_AND_WEIGHT, "", null, listOf(BodyPart.QUADRICEPS, BodyPart.GLUTES)),
        Exercise("6", "Romanian Deadlift", ExerciseCategory.BARBELL, MeasureType.REPS_AND_WEIGHT, "", null, listOf(BodyPart.HAMSTRINGS, BodyPart.GLUTES))
    )

    private fun buildViewModel(): RoutineGeneratorViewModel {
        val exerciseRepo = mockk<ExerciseRepository>()
        every { exerciseRepo.getExercises() } returns flowOf(catalog)
        val safeExecutor = SafeExecutor(logger = null)
        return RoutineGeneratorViewModel(
            generateRoutinePlanUseCase = GenerateRoutinePlanUseCase(exerciseRepo, RoutineGeneratorEngine(), safeExecutor),
            saveGeneratedRoutineUseCase = SaveGeneratedRoutineUseCase(
                mockk<FolderRepository>(relaxed = true),
                mockk<TemplateRepository>(relaxed = true),
                safeExecutor
            )
        )
    }

    @Test
    fun `priority muscles capped at 3 and toggles cleanly`() {
        val vm = buildViewModel()
        vm.onEvent(RoutineGeneratorUiEvent.PriorityMuscleToggled(MuscleFocus.CHEST))
        vm.onEvent(RoutineGeneratorUiEvent.PriorityMuscleToggled(MuscleFocus.BACK))
        vm.onEvent(RoutineGeneratorUiEvent.PriorityMuscleToggled(MuscleFocus.QUADS))
        vm.onEvent(RoutineGeneratorUiEvent.PriorityMuscleToggled(MuscleFocus.BICEPS)) // Ignored

        assertEquals(3, vm.uiState.value.request.priorityMuscles.size)
        assertTrue(MuscleFocus.BICEPS !in vm.uiState.value.request.priorityMuscles)

        vm.onEvent(RoutineGeneratorUiEvent.PriorityMuscleToggled(MuscleFocus.BACK))
        vm.onEvent(RoutineGeneratorUiEvent.PriorityMuscleToggled(MuscleFocus.BICEPS))
        assertTrue(MuscleFocus.BICEPS in vm.uiState.value.request.priorityMuscles)
    }

    @Test
    fun `generate preview edit sets rename remove and save emit SavedAndClose`() = runTest {
        val vm = buildViewModel()
        vm.onEvent(
            RoutineGeneratorUiEvent.GenerateClicked(
                defaultFolderName = "Hypertrophy · 4 days",
                defaultFolderColor = "#2196F3",
                dayTitleResolver = { it.name }
            )
        )
        advanceUntilIdle()

        assertEquals(GeneratorStep.PREVIEW, vm.uiState.value.step)
        val plan = vm.uiState.value.generatedPlan
        assertNotNull(plan)
        val firstDay = plan!!.days.first()
        val firstEx = firstDay.exercises.first()
        val initialSets = firstEx.targetSets

        vm.onEvent(RoutineGeneratorUiEvent.DayRenamed(firstDay.id, "Heavy Upper"))
        vm.onEvent(RoutineGeneratorUiEvent.ExerciseSetsChanged(firstDay.id, firstEx.id, +1))
        assertEquals("Heavy Upper", vm.uiState.value.generatedPlan!!.days.first().name)
        assertEquals(initialSets + 1, vm.uiState.value.generatedPlan!!.days.first().exercises.first().targetSets)

        vm.onEvent(RoutineGeneratorUiEvent.SaveSplitClicked)
        val effect = vm.effects.first()
        assertTrue(effect is RoutineGeneratorEffect.SavedAndClose)
        assertTrue((effect as RoutineGeneratorEffect.SavedAndClose).folderId.isNotBlank())
    }
}

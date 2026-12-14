package com.eugene.lift.domain.usecase.generator

import com.eugene.lift.core.util.SafeExecutor
import com.eugene.lift.domain.error.AppError
import com.eugene.lift.domain.error.AppResult
import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.Folder
import com.eugene.lift.domain.model.GeneratedRoutineDay
import com.eugene.lift.domain.model.GeneratedRoutinePlan
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.MuscleFocus
import com.eugene.lift.domain.model.RoutineDayTitleKey
import com.eugene.lift.domain.model.SplitType
import com.eugene.lift.domain.model.TemplateExercise
import com.eugene.lift.domain.model.WorkoutTemplate
import com.eugene.lift.domain.repository.FolderRepository
import com.eugene.lift.domain.repository.TemplateRepository
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SaveGeneratedRoutineUseCaseTest {

    private lateinit var folderRepository: FolderRepository
    private lateinit var templateRepository: TemplateRepository
    private lateinit var useCase: SaveGeneratedRoutineUseCase

    private val sampleExercise = Exercise(
        id = "ex-1",
        name = "Bench Press",
        category = ExerciseCategory.BARBELL,
        measureType = MeasureType.REPS_AND_WEIGHT,
        instructions = "",
        imagePath = null,
        bodyParts = listOf(BodyPart.CHEST)
    )

    private val validPlan = GeneratedRoutinePlan(
        splitType = SplitType.UPPER_LOWER,
        folderName = "  Hypertrophy 4 Days  ",
        folderColor = "#2196F3",
        days = listOf(
            GeneratedRoutineDay(
                id = "day-1",
                dayNumber = 1,
                titleKey = RoutineDayTitleKey.UPPER_A,
                name = "Upper A",
                focusAreas = listOf(MuscleFocus.CHEST),
                exercises = listOf(
                    TemplateExercise(id = "te-1", exercise = sampleExercise, orderIndex = 5, targetSets = 4)
                )
            ),
            GeneratedRoutineDay(
                id = "day-2",
                dayNumber = 2,
                titleKey = RoutineDayTitleKey.LOWER_A,
                name = "Lower A",
                focusAreas = listOf(MuscleFocus.QUADS),
                exercises = listOf(
                    TemplateExercise(id = "te-2", exercise = sampleExercise.copy(id = "ex-2", name = "Squat"), orderIndex = 0, targetSets = 4)
                )
            )
        )
    )

    @Before
    fun setup() {
        folderRepository = mockk(relaxed = true)
        templateRepository = mockk(relaxed = true)
        useCase = SaveGeneratedRoutineUseCase(
            folderRepository = folderRepository,
            templateRepository = templateRepository,
            safeExecutor = SafeExecutor(logger = null)
        )
    }

    @Test
    fun `invoke creates folder and saves every split day inside that folder`() = runTest {
        val result = useCase(validPlan)

        assertTrue(result is AppResult.Success)
        val createdFolderId = (result as AppResult.Success).data

        val folderSlot = slot<Folder>()
        coVerify(exactly = 1) { folderRepository.createFolder(capture(folderSlot)) }
        assertEquals(createdFolderId, folderSlot.captured.id)
        assertEquals("Hypertrophy 4 Days", folderSlot.captured.name)
        assertEquals("#2196F3", folderSlot.captured.color)

        val savedTemplates = mutableListOf<WorkoutTemplate>()
        coVerify(exactly = 2) { templateRepository.saveTemplate(capture(savedTemplates)) }
        assertEquals(createdFolderId, savedTemplates[0].folderId)
        assertEquals(0, savedTemplates[0].sortOrder)
        assertEquals(0, savedTemplates[0].exercises.first().orderIndex)
        assertEquals(createdFolderId, savedTemplates[1].folderId)
        assertEquals(1, savedTemplates[1].sortOrder)
    }

    @Test
    fun `invoke returns Validation error when folder name or days are invalid`() = runTest {
        val blankFolderResult = useCase(validPlan.copy(folderName = "   "))
        assertTrue(blankFolderResult is AppResult.Error)
        assertEquals(AppError.Validation, (blankFolderResult as AppResult.Error).error)

        val emptyDaysResult = useCase(validPlan.copy(days = emptyList()))
        assertTrue(emptyDaysResult is AppResult.Error)
        assertEquals(AppError.Validation, (emptyDaysResult as AppResult.Error).error)

        val emptyExercisesDayResult = useCase(
            validPlan.copy(days = listOf(validPlan.days.first().copy(exercises = emptyList())))
        )
        assertTrue(emptyExercisesDayResult is AppResult.Error)
        assertEquals(AppError.Validation, (emptyExercisesDayResult as AppResult.Error).error)

        coVerify(exactly = 0) { folderRepository.createFolder(any()) }
        coVerify(exactly = 0) { templateRepository.saveTemplate(any()) }
    }
}

package com.eugene.lift.domain.usecase.exercise

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutSet
import com.eugene.lift.domain.repository.WorkoutRepository
import com.eugene.lift.domain.util.ExercisePerformanceEvaluator
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

class GetExerciseHistoryUseCaseTest {

    private lateinit var workoutRepository: WorkoutRepository
    private lateinit var useCase: GetExerciseHistoryUseCase

    private val bench = Exercise(
        id = "ex_bench",
        name = "Bench Press",
        category = ExerciseCategory.BARBELL,
        measureType = MeasureType.REPS_AND_WEIGHT,
        instructions = "",
        imagePath = null,
        bodyParts = listOf(BodyPart.CHEST)
    )

    private val pullUp = bench.copy(
        id = "ex_pullup",
        name = "Pull Up",
        category = ExerciseCategory.BODYWEIGHT,
        measureType = MeasureType.REPS_ONLY
    )

    private val plank = bench.copy(
        id = "ex_plank",
        name = "Plank",
        category = ExerciseCategory.BODYWEIGHT,
        measureType = MeasureType.TIME
    )

    @Before
    fun setup() {
        workoutRepository = mockk()
        useCase = GetExerciseHistoryUseCase(workoutRepository, ExercisePerformanceEvaluator())
    }

    @Test
    fun `invoke returns empty list when repository has no history`() = runTest {
        every { workoutRepository.getExerciseHistory("ex_bench") } returns flowOf(emptyList())

        val result = useCase("ex_bench", MeasureType.REPS_AND_WEIGHT).first()

        assertTrue(result.isEmpty())
    }

    @Test
    fun `invoke omits sessions with no completed sets and filters incomplete sets`() = runTest {
        val sessions = listOf(
            WorkoutSession(
                id = "s_incomplete",
                templateId = null,
                name = "Skipped",
                date = LocalDateTime.of(2026, 4, 12, 10, 0),
                durationSeconds = 600L,
                exercises = listOf(
                    SessionExercise(
                        id = "se1",
                        exercise = bench,
                        sets = listOf(WorkoutSet("set1", weight = 80.0, reps = 8, completed = false))
                    )
                )
            ),
            WorkoutSession(
                id = "s_valid",
                templateId = null,
                name = "Push A",
                date = LocalDateTime.of(2026, 4, 10, 10, 0),
                durationSeconds = 1800L,
                exercises = listOf(
                    SessionExercise(
                        id = "se2",
                        exercise = bench,
                        sets = listOf(
                            WorkoutSet("set2", weight = 80.0, reps = 8, completed = true, isPr = false),
                            WorkoutSet("set3", weight = 90.0, reps = 5, completed = true, isPr = true),
                            WorkoutSet("set4", weight = 100.0, reps = 1, completed = false, isPr = false)
                        ),
                        note = "Paused reps"
                    )
                )
            )
        )
        every { workoutRepository.getExerciseHistory("ex_bench") } returns flowOf(sessions)

        val result = useCase("ex_bench", MeasureType.REPS_AND_WEIGHT).first()

        assertEquals(1, result.size)
        val entry = result.first()
        assertEquals("s_valid", entry.sessionId)
        assertEquals(2, entry.completedSets.size)
        assertEquals(80.0 * 8 + 90.0 * 5, entry.totalVolume, 0.001)
        assertEquals("set3", entry.bestSet?.id)
        assertTrue(entry.hasPr)
        assertEquals("Paused reps", entry.note)
    }

    @Test
    fun `invoke merges duplicate exercise entries within the same session`() = runTest {
        val sessions = listOf(
            WorkoutSession(
                id = "s_dup",
                templateId = null,
                name = "Full Body",
                date = LocalDateTime.of(2026, 4, 11, 10, 0),
                durationSeconds = 2400L,
                exercises = listOf(
                    SessionExercise(
                        id = "se1",
                        exercise = bench,
                        sets = listOf(WorkoutSet("set1", weight = 60.0, reps = 10, completed = true)),
                        note = "First block"
                    ),
                    SessionExercise(
                        id = "se2",
                        exercise = bench,
                        sets = listOf(WorkoutSet("set2", weight = 85.0, reps = 6, completed = true)),
                        note = "Back-off"
                    )
                )
            )
        )
        every { workoutRepository.getExerciseHistory("ex_bench") } returns flowOf(sessions)

        val result = useCase("ex_bench", MeasureType.REPS_AND_WEIGHT).first()

        assertEquals(1, result.size)
        assertEquals(2, result.first().completedSets.size)
        assertEquals("First block\nBack-off", result.first().note)
        assertFalse(result.first().hasPr)
    }

    @Test
    fun `invoke selects best set for REPS_ONLY and TIME exercises`() = runTest {
        val repsSession = WorkoutSession(
            id = "s_reps",
            templateId = null,
            name = "Pull",
            date = LocalDateTime.of(2026, 4, 9, 10, 0),
            durationSeconds = 1200L,
            exercises = listOf(
                SessionExercise(
                    id = "se_pull",
                    exercise = pullUp,
                    sets = listOf(
                        WorkoutSet("p1", weight = 0.0, reps = 8, completed = true),
                        WorkoutSet("p2", weight = 0.0, reps = 12, completed = true)
                    )
                )
            )
        )
        val timeSession = WorkoutSession(
            id = "s_time",
            templateId = null,
            name = "Core",
            date = LocalDateTime.of(2026, 4, 8, 10, 0),
            durationSeconds = 900L,
            exercises = listOf(
                SessionExercise(
                    id = "se_plank",
                    exercise = plank,
                    sets = listOf(
                        WorkoutSet("t1", weight = 0.0, reps = 0, completed = true, timeSeconds = 45L),
                        WorkoutSet("t2", weight = 0.0, reps = 0, completed = true, timeSeconds = 90L)
                    )
                )
            )
        )
        every { workoutRepository.getExerciseHistory("ex_pullup") } returns flowOf(listOf(repsSession))
        every { workoutRepository.getExerciseHistory("ex_plank") } returns flowOf(listOf(timeSession))

        val repsResult = useCase("ex_pullup", MeasureType.REPS_ONLY).first()
        val timeResult = useCase("ex_plank", MeasureType.TIME).first()

        assertEquals("p2", repsResult.first().bestSet?.id)
        assertNull(repsResult.first().note)
        assertEquals("t2", timeResult.first().bestSet?.id)
    }
}

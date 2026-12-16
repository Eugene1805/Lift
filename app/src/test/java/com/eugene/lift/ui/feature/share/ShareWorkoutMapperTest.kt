package com.eugene.lift.ui.feature.share

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.ShareLiftHighlight
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutCompletionSummary
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ShareWorkoutMapperTest {

    @Test
    fun `WorkoutCompletionSummary maps fields and highlights cleanly`() {
        val date = LocalDate.of(2026, 4, 15)
        val highlights = listOf(
            ShareLiftHighlight("Bench Press", "100 kg × 5", isPr = true, completedSets = 4)
        )
        val summary = WorkoutCompletionSummary(
            workoutName = "Push Day",
            durationSeconds = 3600L,
            completedExerciseCount = 4,
            completedSetCount = 12,
            totalVolume = 4200.0,
            totalVolumeKg = 4200.0,
            weightUnit = WeightUnit.KG,
            personalRecordCount = 1,
            completedDate = date,
            topHighlights = highlights
        )

        val mapped = summary.toShareWorkoutData()

        assertEquals("Push Day", mapped.workoutName)
        assertEquals(date, mapped.date)
        assertEquals(3600L, mapped.durationSeconds)
        assertEquals(4, mapped.completedExercises)
        assertEquals(12, mapped.completedSets)
        assertEquals(4200.0, mapped.totalVolume, 0.01)
        assertEquals(WeightUnit.KG, mapped.weightUnit)
        assertEquals(1, mapped.personalRecordCount)
        assertEquals(highlights, mapped.topHighlights)
    }

    @Test
    fun `WorkoutSession mapper keeps natural order and set counts when up to 6 exercises`() {
        val session = WorkoutSession(
            id = "s_upper",
            templateId = null,
            name = "Upper A",
            date = LocalDateTime.of(2026, 4, 15, 18, 30),
            durationSeconds = 3200L,
            exercises = listOf(
                sessionExercise("Bench Press", weight = 80.0, reps = 8, setCount = 4, isPr = false),
                sessionExercise("Barbell Row", weight = 70.0, reps = 10, setCount = 4, isPr = true),
                sessionExercise("Overhead Press", weight = 50.0, reps = 8, setCount = 3, isPr = false),
                sessionExercise("Lat Pulldown", weight = 60.0, reps = 10, setCount = 3, isPr = false),
                sessionExercise("Lateral Raise", weight = 12.0, reps = 15, setCount = 3, isPr = false)
            )
        )

        val mapped = session.toShareWorkoutData(WeightUnit.KG)

        assertEquals(5, mapped.completedExercises)
        assertEquals(17, mapped.completedSets)
        assertEquals(1, mapped.personalRecordCount)
        assertEquals(5, mapped.topHighlights.size)
        assertEquals("Bench Press", mapped.topHighlights[0].exerciseName)
        assertEquals(4, mapped.topHighlights[0].completedSets)
        assertFalse(mapped.topHighlights[0].isPr)
        assertEquals("Barbell Row", mapped.topHighlights[1].exerciseName)
        assertEquals(4, mapped.topHighlights[1].completedSets)
        assertTrue(mapped.topHighlights[1].isPr)
        assertEquals("Lateral Raise", mapped.topHighlights[4].exerciseName)
        assertEquals(3, mapped.topHighlights[4].completedSets)
    }

    @Test
    fun `WorkoutSession mapper caps at 6 prioritizing PRs and restores workout order`() {
        val session = WorkoutSession(
            id = "s_eight",
            templateId = null,
            name = "Full Upper",
            date = LocalDateTime.of(2026, 4, 15, 18, 30),
            durationSeconds = 4000L,
            exercises = listOf(
                sessionExercise("Ex1 High", weight = 100.0, reps = 10, setCount = 4),
                sessionExercise("Ex2 Low", weight = 10.0, reps = 10, setCount = 2),
                sessionExercise("Ex3 Med", weight = 60.0, reps = 10, setCount = 3),
                sessionExercise("Ex4 High", weight = 90.0, reps = 10, setCount = 4),
                sessionExercise("Ex5 Low", weight = 15.0, reps = 10, setCount = 2),
                sessionExercise("Ex6 Med", weight = 70.0, reps = 10, setCount = 3),
                sessionExercise("Ex7 Med", weight = 80.0, reps = 10, setCount = 3),
                sessionExercise("Ex8 PR Light", weight = 12.0, reps = 15, setCount = 3, isPr = true)
            )
        )

        val mapped = session.toShareWorkoutData(WeightUnit.LBS)

        assertEquals(8, mapped.completedExercises)
        assertEquals(6, mapped.topHighlights.size)
        assertEquals(
            listOf("Ex1 High", "Ex3 Med", "Ex4 High", "Ex6 Med", "Ex7 Med", "Ex8 PR Light"),
            mapped.topHighlights.map { it.exerciseName }
        )
        assertTrue(mapped.topHighlights.last().isPr)
        assertEquals("12 lbs × 15", mapped.topHighlights.last().bestSetDisplay)
    }

    @Test
    fun `WorkoutSession mapper ignores incomplete sets and handles bodyweight lifts`() {
        val bwExercise = SessionExercise(
            id = "se_bw",
            exercise = Exercise(
                id = "ex_bw",
                name = "Pull Up",
                category = ExerciseCategory.BODYWEIGHT,
                measureType = MeasureType.REPS_ONLY,
                instructions = "",
                imagePath = null,
                bodyParts = listOf(BodyPart.BACK)
            ),
            sets = listOf(
                WorkoutSet("s1", weight = 0.0, reps = 12, completed = true),
                WorkoutSet("s2", weight = 0.0, reps = 15, completed = false)
            )
        )
        val session = WorkoutSession(
            id = "s2",
            templateId = null,
            name = "Quick Calisthenics",
            date = LocalDateTime.of(2026, 4, 15, 8, 0),
            durationSeconds = 900L,
            exercises = listOf(bwExercise)
        )

        val mapped = session.toShareWorkoutData(WeightUnit.KG)

        assertEquals(1, mapped.completedExercises)
        assertEquals(1, mapped.completedSets)
        assertEquals(0.0, mapped.totalVolume, 0.01)
        assertEquals(1, mapped.topHighlights.size)
        assertEquals(1, mapped.topHighlights[0].completedSets)
        assertEquals("12 reps", mapped.topHighlights[0].bestSetDisplay)
    }

    private fun sessionExercise(
        name: String,
        weight: Double,
        reps: Int,
        setCount: Int = 1,
        isPr: Boolean = false
    ): SessionExercise {
        return SessionExercise(
            id = "se_$name",
            exercise = Exercise(
                id = "ex_$name",
                name = name,
                category = ExerciseCategory.BARBELL,
                measureType = MeasureType.REPS_AND_WEIGHT,
                instructions = "",
                imagePath = null,
                bodyParts = listOf(BodyPart.CHEST)
            ),
            sets = (1..setCount).map { idx ->
                WorkoutSet(
                    id = "set_${name}_$idx",
                    weight = weight,
                    reps = reps,
                    completed = true,
                    isPr = isPr && idx == 1
                )
            }
        )
    }
}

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
            ShareLiftHighlight("Bench Press", "100 kg × 5", isPr = true)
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
    fun `WorkoutSession mapper prioritizes PR exercises then top volume and caps at 3`() {
        val session = WorkoutSession(
            id = "s1",
            templateId = null,
            name = "Upper A",
            date = LocalDateTime.of(2026, 4, 15, 18, 30),
            durationSeconds = 2700L,
            exercises = listOf(
                sessionExercise("Bench Press", weight = 80.0, reps = 8, isPr = false),
                sessionExercise("Lateral Raise", weight = 12.0, reps = 15, isPr = true),
                sessionExercise("Barbell Row", weight = 90.0, reps = 10, isPr = false),
                sessionExercise("Bicep Curl", weight = 15.0, reps = 10, isPr = false)
            )
        )

        val mapped = session.toShareWorkoutData(WeightUnit.LBS)

        assertEquals(4, mapped.completedExercises)
        assertEquals(4, mapped.completedSets)
        assertEquals(1, mapped.personalRecordCount)
        assertEquals(3, mapped.topHighlights.size)
        // PR lift first despite lower weight × reps
        assertEquals("Lateral Raise", mapped.topHighlights[0].exerciseName)
        assertTrue(mapped.topHighlights[0].isPr)
        assertEquals("12 lbs × 15", mapped.topHighlights[0].bestSetDisplay)
        // Next sorted by score (90*10=900 > 80*8=640)
        assertEquals("Barbell Row", mapped.topHighlights[1].exerciseName)
        assertFalse(mapped.topHighlights[1].isPr)
        assertEquals("Bench Press", mapped.topHighlights[2].exerciseName)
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
        assertEquals("12 reps", mapped.topHighlights[0].bestSetDisplay)
    }

    private fun sessionExercise(
        name: String,
        weight: Double,
        reps: Int,
        isPr: Boolean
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
            sets = listOf(
                WorkoutSet(
                    id = "set_$name",
                    weight = weight,
                    reps = reps,
                    completed = true,
                    isPr = isPr
                )
            )
        )
    }
}

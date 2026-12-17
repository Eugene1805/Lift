package com.eugene.lift.ui.feature.share

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.TemplateExercise
import com.eugene.lift.domain.model.WorkoutTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineShareMapperTest {

    private fun templateExercise(
        id: String,
        name: String,
        sets: Int,
        reps: String
    ) = TemplateExercise(
        id = id,
        exercise = Exercise(
            id = "ex-$id",
            name = name,
            category = ExerciseCategory.BARBELL,
            measureType = MeasureType.REPS_AND_WEIGHT,
            instructions = "",
            imagePath = "",
            bodyParts = listOf(BodyPart.CHEST)
        ),
        orderIndex = 0,
        targetSets = sets,
        targetReps = reps
    )

    @Test
    fun `toShareRoutineData aggregates exercises, planned sets, and target range formatting`() {
        val template = WorkoutTemplate(
            id = "tpl-1",
            name = "Upper Strength",
            notes = "Heavy focus",
            exercises = listOf(
                templateExercise("1", "Bench Press", sets = 4, reps = "6-8"),
                templateExercise("2", "Weighted Dip", sets = 3, reps = "")
            )
        )

        val data = template.toShareRoutineData(setsLabel = "sets")

        assertEquals("Upper Strength", data.name)
        assertEquals(2, data.totalExercises)
        assertEquals(7, data.totalPlannedSets)
        assertEquals(2, data.items.size)
        assertEquals("4 × 6-8", data.items[0].planText)
        assertEquals("3 sets", data.items[1].planText)
    }

    @Test
    fun `formatRoutineShareText outputs readable multiline summary`() {
        val template = WorkoutTemplate(
            id = "tpl-1",
            name = "Push Day",
            notes = "90s rest",
            exercises = listOf(
                templateExercise("1", "Incline Press", sets = 3, reps = "8-10")
            )
        )

        val text = formatRoutineShareText(template, setsLabel = "sets")
        assertTrue(text.contains("Push Day"))
        assertTrue(text.contains("Incline Press"))
        assertTrue(text.contains("3 × 8-10"))
    }
}

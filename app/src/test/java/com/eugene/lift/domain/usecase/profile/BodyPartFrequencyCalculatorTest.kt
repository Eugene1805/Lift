package com.eugene.lift.domain.usecase.profile

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BodyPartFrequencyCalculatorTest {

    private val calculator = BodyPartFrequencyCalculator()
    private val today = LocalDate.of(2026, 6, 15)

    private fun sessionWith(
        id: String,
        date: LocalDate,
        bodyParts: List<BodyPart>,
        completedSets: Int,
        incompleteSets: Int = 0
    ): WorkoutSession {
        val sets = buildList {
            repeat(completedSets) { idx ->
                add(WorkoutSet(id = "$id-c-$idx", weight = 60.0, reps = 10, completed = true))
            }
            repeat(incompleteSets) { idx ->
                add(WorkoutSet(id = "$id-i-$idx", weight = 60.0, reps = 10, completed = false))
            }
        }
        return WorkoutSession(
            id = id,
            templateId = null,
            name = "Session $id",
            date = date.atTime(18, 0),
            durationSeconds = 3600L,
            exercises = listOf(
                SessionExercise(
                    id = "se-$id",
                    exercise = Exercise(
                        id = "ex-$id",
                        name = "Exercise",
                        category = ExerciseCategory.BARBELL,
                        measureType = MeasureType.REPS_AND_WEIGHT,
                        instructions = "",
                        imagePath = "",
                        bodyParts = bodyParts
                    ),
                    sets = sets
                )
            )
        )
    }

    @Test
    fun `empty sessions returns empty list`() {
        assertTrue(calculator.calculate(emptyList(), HeatmapWindow.THIRTY_DAYS, today).isEmpty())
    }

    @Test
    fun `filters sessions by 7-day and 30-day rolling windows and ignores incomplete sets`() {
        val sessions = listOf(
            sessionWith("recent", today.minusDays(2), listOf(BodyPart.CHEST, BodyPart.TRICEPS), completedSets = 4, incompleteSets = 2),
            sessionWith("mid", today.minusDays(15), listOf(BodyPart.CHEST), completedSets = 6),
            sessionWith("old", today.minusDays(45), listOf(BodyPart.BACK), completedSets = 10),
            sessionWith("zero", today, listOf(BodyPart.BICEPS), completedSets = 0, incompleteSets = 3)
        )

        val sevenDays = calculator.calculate(sessions, HeatmapWindow.SEVEN_DAYS, today)
        assertEquals(2, sevenDays.size)
        assertEquals(4, sevenDays.first { it.bodyPart == BodyPart.CHEST }.completedSets)
        assertEquals(1, sevenDays.first { it.bodyPart == BodyPart.CHEST }.sessionCount)
        assertEquals(1.0f, sevenDays.first().intensity, 0.001f)

        val thirtyDays = calculator.calculate(sessions, HeatmapWindow.THIRTY_DAYS, today)
        val chest30 = thirtyDays.first { it.bodyPart == BodyPart.CHEST }
        val triceps30 = thirtyDays.first { it.bodyPart == BodyPart.TRICEPS }
        assertEquals(10, chest30.completedSets)
        assertEquals(2, chest30.sessionCount)
        assertEquals(1.0f, chest30.intensity, 0.001f)
        assertEquals(4, triceps30.completedSets)
        assertEquals(0.4f, triceps30.intensity, 0.001f)
        assertTrue(thirtyDays.none { it.bodyPart == BodyPart.BACK || it.bodyPart == BodyPart.BICEPS })
    }
}

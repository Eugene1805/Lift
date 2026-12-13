package com.eugene.lift.ui.feature.exercises.detail

import com.eugene.lift.domain.model.ExerciseHistoryEntry
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class ExerciseHistoryFormatterTest {

    @Test
    fun `formatExerciseHistorySet formats REPS_AND_WEIGHT with weight and without weight`() {
        val weighted = WorkoutSet(id = "s1", weight = 80.0, reps = 10, completed = true)
        val decimalWeight = WorkoutSet(id = "s2", weight = 82.5, reps = 8, completed = true)
        val zeroWeight = WorkoutSet(id = "s3", weight = 0.0, reps = 15, completed = true)

        assertEquals(
            "80 kg × 10 reps",
            formatExerciseHistorySet(weighted, MeasureType.REPS_AND_WEIGHT, WeightUnit.KG, "kg", "reps", "km")
        )
        assertEquals(
            "82.5 lbs × 8 reps",
            formatExerciseHistorySet(decimalWeight, MeasureType.REPS_AND_WEIGHT, WeightUnit.LBS, "lbs", "reps", "mi")
        )
        assertEquals(
            "15 reps",
            formatExerciseHistorySet(zeroWeight, MeasureType.REPS_AND_WEIGHT, WeightUnit.KG, "kg", "reps", "km")
        )
    }

    @Test
    fun `formatExerciseHistorySet formats REPS_ONLY TIME and DISTANCE_TIME`() {
        val repsOnly = WorkoutSet(id = "s1", weight = 0.0, reps = 12, completed = true)
        val shortTime = WorkoutSet(id = "s2", weight = 0.0, reps = 0, completed = true, timeSeconds = 45L)
        val longTime = WorkoutSet(id = "s3", weight = 0.0, reps = 0, completed = true, timeSeconds = 125L)
        val distanceTime = WorkoutSet(id = "s4", weight = 0.0, reps = 0, completed = true, distance = 5.0, timeSeconds = 1500L)

        assertEquals(
            "12 reps",
            formatExerciseHistorySet(repsOnly, MeasureType.REPS_ONLY, WeightUnit.KG, "kg", "reps", "km")
        )
        assertEquals(
            "45s",
            formatExerciseHistorySet(shortTime, MeasureType.TIME, WeightUnit.KG, "kg", "reps", "km")
        )
        assertEquals(
            "2:05",
            formatExerciseHistorySet(longTime, MeasureType.TIME, WeightUnit.KG, "kg", "reps", "km")
        )
        assertEquals(
            "5 km · 25:00",
            formatExerciseHistorySet(distanceTime, MeasureType.DISTANCE_TIME, WeightUnit.KG, "kg", "reps", "km")
        )
    }

    @Test
    fun `selectOverallBestSet chooses highest e1RM for REPS_AND_WEIGHT`() {
        val older = ExerciseHistoryEntry(
            sessionId = "s1",
            sessionName = "Push 1",
            date = LocalDateTime.of(2026, 4, 1, 10, 0),
            completedSets = emptyList(),
            bestSet = WorkoutSet(id = "b1", weight = 80.0, reps = 8, completed = true)
        )
        val newer = ExerciseHistoryEntry(
            sessionId = "s2",
            sessionName = "Push 2",
            date = LocalDateTime.of(2026, 4, 8, 10, 0),
            completedSets = emptyList(),
            bestSet = WorkoutSet(id = "b2", weight = 90.0, reps = 6, completed = true)
        )

        val best = selectOverallBestSet(listOf(newer, older), MeasureType.REPS_AND_WEIGHT)

        assertEquals("b2", best?.id)
    }
}

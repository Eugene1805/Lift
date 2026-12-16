package com.eugene.lift.domain.usecase.history

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class SessionComparisonCalculatorTest {

    private val calculator = SessionComparisonCalculator()

    private fun exercise(id: String, name: String) = Exercise(
        id = id,
        name = name,
        category = ExerciseCategory.BARBELL,
        measureType = MeasureType.REPS_AND_WEIGHT,
        instructions = "",
        imagePath = "",
        bodyParts = listOf(BodyPart.CHEST)
    )

    private fun session(
        id: String,
        name: String,
        daysAgo: Long,
        templateId: String? = null,
        durationSeconds: Long = 3600L,
        exercises: List<SessionExercise> = emptyList()
    ) = WorkoutSession(
        id = id,
        templateId = templateId,
        name = name,
        date = LocalDateTime.of(2026, 6, 15, 18, 0).minusDays(daysAgo),
        durationSeconds = durationSeconds,
        exercises = exercises
    )

    @Test
    fun `suggestBaselineSession prioritizes earlier same templateId then same name then latest other`() {
        val target = session("target", "Upper A", daysAgo = 0, templateId = "tpl-upper")
        val sameTemplate = session("s-tpl", "Renamed Upper", daysAgo = 7, templateId = "tpl-upper")
        val sameNameRecent = session("s-name", "upper a", daysAgo = 3, templateId = "tpl-other")
        val latestOther = session("s-other", "Leg Day", daysAgo = 1, templateId = "tpl-legs")

        assertEquals(
            "s-tpl",
            calculator.suggestBaselineSession(target, listOf(target, latestOther, sameNameRecent, sameTemplate))?.id
        )
        assertEquals(
            "s-name",
            calculator.suggestBaselineSession(target, listOf(target, latestOther, sameNameRecent))?.id
        )
        assertEquals(
            "s-other",
            calculator.suggestBaselineSession(target, listOf(target, latestOther))?.id
        )
        assertNull(calculator.suggestBaselineSession(target, listOf(target)))
    }

    @Test
    fun `compare calculates volume sets reps duration deltas and matched vs unmatched exercises`() {
        val bench = exercise("ex-bench", "Bench Press")
        val row = exercise("ex-row", "Barbell Row")
        val fly = exercise("ex-fly", "Cable Fly")

        val left = session(
            id = "left",
            name = "Upper A",
            daysAgo = 7,
            durationSeconds = 3000L,
            exercises = listOf(
                SessionExercise(
                    id = "l1",
                    exercise = bench,
                    sets = listOf(
                        WorkoutSet(id = "ls1", weight = 80.0, reps = 10, completed = true),
                        WorkoutSet(id = "ls2", weight = 100.0, reps = 5, completed = false)
                    )
                ),
                SessionExercise(
                    id = "l2",
                    exercise = row,
                    sets = listOf(WorkoutSet(id = "ls3", weight = 60.0, reps = 10, completed = true))
                )
            )
        )

        val right = session(
            id = "right",
            name = "Upper A",
            daysAgo = 0,
            durationSeconds = 3600L,
            exercises = listOf(
                SessionExercise(
                    id = "r1",
                    exercise = bench,
                    sets = listOf(
                        WorkoutSet(id = "rs1", weight = 90.0, reps = 10, completed = true),
                        WorkoutSet(id = "rs2", weight = 90.0, reps = 10, completed = true)
                    )
                ),
                SessionExercise(
                    id = "r2",
                    exercise = fly,
                    sets = listOf(WorkoutSet(id = "rs3", weight = 20.0, reps = 15, completed = true))
                )
            )
        )

        val result = calculator.compare(left, right)

        assertEquals(1400.0, result.volume.left, 0.01)
        assertEquals(2100.0, result.volume.right, 0.01)
        assertEquals(700.0, result.volume.delta, 0.01)
        assertEquals(50, result.volume.percentDelta)

        assertEquals(2.0, result.totalSets.left, 0.01)
        assertEquals(3.0, result.totalSets.right, 0.01)
        assertEquals(50, result.totalSets.percentDelta)

        assertEquals(20.0, result.totalReps.left, 0.01)
        assertEquals(35.0, result.totalReps.right, 0.01)
        assertEquals(75, result.totalReps.percentDelta)

        assertEquals(600.0, result.durationSeconds.delta, 0.01)
        assertEquals(20, result.durationSeconds.percentDelta)

        assertEquals(listOf("ex-bench", "ex-fly", "ex-row"), result.exerciseRows.map { it.exerciseId })
        val benchRow = result.exerciseRows[0]
        assertEquals(80.0, benchRow.leftBestWeight!!, 0.01)
        assertEquals(90.0, benchRow.rightBestWeight!!, 0.01)
        assertEquals(1000.0, benchRow.volumeDelta!!, 0.01)
        assertNull(result.exerciseRows[1].volumeDelta)
        assertNull(result.exerciseRows[2].volumeDelta)
    }

    @Test
    fun `zero baseline produces null percentDelta without divide by zero`() {
        val left = session(id = "l", name = "Empty", daysAgo = 2, durationSeconds = 0L)
        val right = session(
            id = "r",
            name = "Bench",
            daysAgo = 0,
            durationSeconds = 1200L,
            exercises = listOf(
                SessionExercise(
                    id = "se",
                    exercise = exercise("b", "Bench"),
                    sets = listOf(WorkoutSet(id = "s", weight = 60.0, reps = 10, completed = true))
                )
            )
        )

        val result = calculator.compare(left, right)
        assertNull(result.volume.percentDelta)
        assertNull(result.durationSeconds.percentDelta)
        assertEquals(600.0, result.volume.delta, 0.01)
    }
}

package com.eugene.lift.domain.usecase.profile

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.TrainingInsight
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TrainingInsightsAnalyzerTest {

    private val analyzer = TrainingInsightsAnalyzer()
    private val today = LocalDate.of(2026, 6, 15) // Monday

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
        date: LocalDate,
        weight: Double = 100.0,
        reps: Int = 10,
        exerciseId: String = "bench",
        exerciseName: String = "Bench Press"
    ) = WorkoutSession(
        id = id,
        templateId = null,
        name = "Workout",
        date = date.atTime(18, 0),
        durationSeconds = 3600L,
        exercises = listOf(
            SessionExercise(
                id = "se-$id",
                exercise = exercise(exerciseId, exerciseName),
                sets = listOf(
                    WorkoutSet(
                        id = "set-$id",
                        weight = weight,
                        reps = reps,
                        completed = true
                    )
                )
            )
        )
    )

    @Test
    fun `empty or single session yields no insights`() {
        assertTrue(analyzer.analyze(emptyList(), today).isEmpty())
        assertTrue(analyzer.analyze(listOf(session("1", today)), today).isEmpty())
    }

    @Test
    fun `detects 30-day volume increase and decrease while skipping tiny changes`() {
        val prior = listOf(
            session("p1", today.minusDays(45), weight = 100.0, reps = 10),
            session("p2", today.minusDays(35), weight = 100.0, reps = 10)
        )
        val increased = prior + listOf(
            session("c1", today.minusDays(15), weight = 120.0, reps = 10),
            session("c2", today.minusDays(5), weight = 120.0, reps = 10)
        )
        val trendUp = analyzer.analyze(increased, today)
            .filterIsInstance<TrainingInsight.VolumeTrend>()
            .single()
        assertTrue(trendUp.isIncrease)
        assertEquals(20, trendUp.percentChange)

        val decreased = prior + listOf(
            session("c1", today.minusDays(15), weight = 80.0, reps = 10),
            session("c2", today.minusDays(5), weight = 80.0, reps = 10)
        )
        val trendDown = analyzer.analyze(decreased, today)
            .filterIsInstance<TrainingInsight.VolumeTrend>()
            .single()
        assertFalse(trendDown.isIncrease)
        assertEquals(20, trendDown.percentChange)

        val trivial = prior + listOf(
            session("c1", today.minusDays(15), weight = 101.0, reps = 10),
            session("c2", today.minusDays(5), weight = 101.0, reps = 10)
        )
        assertTrue(analyzer.analyze(trivial, today).none { it is TrainingInsight.VolumeTrend })
    }

    @Test
    fun `detects recovery suggestion only at 4 or more consecutive days`() {
        val threeDays = (0L..2L).map { session("d$it", today.minusDays(it)) }
        assertTrue(analyzer.analyze(threeDays, today).none { it is TrainingInsight.RecoverySuggestion })

        val fourDaysEndingYesterday = (1L..4L).map { session("d$it", today.minusDays(it)) }
        val recovery = analyzer.analyze(fourDaysEndingYesterday, today)
            .filterIsInstance<TrainingInsight.RecoverySuggestion>()
            .single()
        assertEquals(4, recovery.consecutiveDays)

        val brokenStreak = listOf(
            session("1", today),
            session("2", today.minusDays(1)),
            session("3", today.minusDays(3)),
            session("4", today.minusDays(4))
        )
        assertTrue(analyzer.analyze(brokenStreak, today).none { it is TrainingInsight.RecoverySuggestion })
    }

    @Test
    fun `compares fastest progressing lift against slower lift by estimated 1rm`() {
        val sessions = listOf(
            session("s1", today.minusDays(40), weight = 100.0, reps = 5, exerciseId = "squat", exerciseName = "Squat"),
            session("b1", today.minusDays(40), weight = 100.0, reps = 5, exerciseId = "bench", exerciseName = "Bench Press"),
            session("s2", today.minusDays(3), weight = 120.0, reps = 5, exerciseId = "squat", exerciseName = "Squat"),
            session("b2", today.minusDays(3), weight = 105.0, reps = 5, exerciseId = "bench", exerciseName = "Bench Press")
        )

        val comparison = analyzer.analyze(sessions, today)
            .filterIsInstance<TrainingInsight.ExerciseComparison>()
            .single()

        assertEquals("Squat", comparison.fasterExerciseName)
        assertEquals("Bench Press", comparison.slowerExerciseName)
        assertTrue(comparison.fasterGainPercent > comparison.slowerGainPercent)
    }

    @Test
    fun `triggers deload after 4 consecutive high-frequency ramping weeks but not 2 weeks`() {
        val twoWeeks = buildList {
            for (weekOffset in 1L..2L) {
                val weekMonday = today.minusWeeks(weekOffset)
                for (day in 0L..2L) {
                    add(session("w${weekOffset}d$day", weekMonday.plusDays(day * 2), weight = 100.0))
                }
            }
        }
        assertTrue(analyzer.analyze(twoWeeks, today).none { it is TrainingInsight.DeloadSuggestion })

        val fourRampingWeeks = buildList {
            for (weekIdx in 0..3) {
                val weekMonday = today.minusWeeks((4 - weekIdx).toLong())
                val weight = 80.0 + weekIdx * 10.0 // 80 -> 90 -> 100 -> 110 (+37.5%)
                for (day in 0L..2L) {
                    add(session("w${weekIdx}d$day", weekMonday.plusDays(day * 2), weight = weight))
                }
            }
        }

        val deload = analyzer.analyze(fourRampingWeeks, today)
            .filterIsInstance<TrainingInsight.DeloadSuggestion>()
            .single()
        assertEquals(4, deload.highVolumeWeeks)
        assertTrue(deload.volumeIncreasePercent >= 30)
    }
}

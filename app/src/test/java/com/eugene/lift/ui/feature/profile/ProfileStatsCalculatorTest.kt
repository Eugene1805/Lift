package com.eugene.lift.ui.feature.profile

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

class ProfileStatsCalculatorTest {

    private val calculator = ProfileStatsCalculator()

    @Test
    fun `calculateCurrentWeekStreak preserves 1-week grace period and expires after 2 inactive weeks`() {
        val today = LocalDate.of(2026, 4, 15) // Wednesday
        val thisWeek = LocalDate.of(2026, 4, 13)
        val lastWeek = LocalDate.of(2026, 4, 7)
        val twoWeeksAgo = LocalDate.of(2026, 3, 31)
        val fourWeeksAgo = LocalDate.of(2026, 3, 18)

        assertEquals(
            3,
            calculator.calculateCurrentWeekStreak(setOf(thisWeek, lastWeek, twoWeeksAgo), today)
        )
        // Still alive on Wednesday if user trained last week and two weeks ago
        assertEquals(
            2,
            calculator.calculateCurrentWeekStreak(setOf(lastWeek, twoWeeksAgo), today)
        )
        // Expired when last workout was 2 weeks ago
        assertEquals(
            0,
            calculator.calculateCurrentWeekStreak(setOf(twoWeeksAgo, fourWeeksAgo), today)
        )
    }

    @Test
    fun `calculateLongestWeekStreak ignores gaps and finds max consecutive weeks`() {
        val days = setOf(
            LocalDate.of(2026, 1, 5),
            LocalDate.of(2026, 1, 12),
            LocalDate.of(2026, 2, 2),
            LocalDate.of(2026, 2, 9),
            LocalDate.of(2026, 2, 16)
        )

        assertEquals(3, calculator.calculateLongestWeekStreak(days))
    }

    @Test
    fun `calculateStats includes zero-workout weeks in span for accurate weekly average`() {
        val today = LocalDate.of(2026, 4, 15) // Week of Apr 13
        val twoWeeksAgoSessions = listOf(
            sessionOn(LocalDateTime.of(2026, 3, 30, 10, 0)), // Week of Mar 30
            sessionOn(LocalDateTime.of(2026, 4, 1, 10, 0)),  // Week of Mar 30
            sessionOn(LocalDateTime.of(2026, 4, 3, 10, 0)),  // Week of Mar 30
            sessionOn(LocalDateTime.of(2026, 4, 4, 10, 0))   // Week of Mar 30
        )

        val stats = calculator.calculateStats(
            allSessions = twoWeeksAgoSessions,
            range = TimeRange.MONTH,
            today = today,
            locale = Locale.US
        )

        // Weeks covered: Mar 30 (4 workouts), Apr 6 (0 workouts), Apr 13 (0 workouts)
        assertEquals(3, stats.workoutsPerWeek.size)
        assertEquals(4.0, stats.workoutsPerWeek[0].value, 0.001)
        assertEquals(0.0, stats.workoutsPerWeek[1].value, 0.001)
        assertEquals(0.0, stats.workoutsPerWeek[2].value, 0.001)
        assertEquals(4.0 / 3.0, stats.averageWorkoutsPerWeek, 0.001)
    }

    private fun sessionOn(dateTime: LocalDateTime): WorkoutSession {
        val exercise = Exercise(
            id = "ex1",
            name = "Bench",
            category = ExerciseCategory.BARBELL,
            measureType = MeasureType.REPS_AND_WEIGHT,
            instructions = "",
            imagePath = null,
            bodyParts = listOf(BodyPart.CHEST)
        )
        return WorkoutSession(
            id = "s_${dateTime}",
            templateId = null,
            name = "Workout",
            date = dateTime,
            durationSeconds = 1800L,
            exercises = listOf(
                SessionExercise(
                    id = "se1",
                    exercise = exercise,
                    sets = listOf(WorkoutSet("set1", weight = 80.0, reps = 10, completed = true))
                )
            )
        )
    }
}

package com.eugene.lift.domain.usecase.profile

import com.eugene.lift.domain.model.AchievementId
import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.SessionExercise
import com.eugene.lift.domain.model.WeightUnit
import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutSet
import com.eugene.lift.ui.feature.profile.ProfileStatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AchievementEvaluatorTest {

    private val evaluator = AchievementEvaluator(ProfileStatsCalculator())

    @Test
    fun `evaluate returns all 11 locked badges with zero progress for empty history`() {
        val results = evaluator.evaluate(emptyList(), WeightUnit.KG)

        assertEquals(AchievementId.entries.size, results.size)
        assertTrue(results.none { it.unlocked })
        assertTrue(results.all { it.currentValue == 0L })
    }

    @Test
    fun `evaluate unlocks FIRST_WORKOUT FIRST_PR and IRON_WARRIOR cleanly in KG`() {
        val sessions = listOf(
            sessionOn(
                date = LocalDate.of(2026, 4, 13),
                weight = 100.0,
                reps = 10,
                isPr = true
            )
        )

        val byId = evaluator.evaluate(sessions, WeightUnit.KG).associateBy { it.id }

        assertTrue(byId.getValue(AchievementId.FIRST_WORKOUT).unlocked)
        assertTrue(byId.getValue(AchievementId.FIRST_PR).unlocked)
        assertTrue(byId.getValue(AchievementId.IRON_WARRIOR).unlocked)
        assertFalse(byId.getValue(AchievementId.TEN_WORKOUTS).unlocked)
    }

    @Test
    fun `evaluate converts LBS volume to KG before testing IRON_WARRIOR`() {
        val belowThresholdLbs = listOf(
            sessionOn(date = LocalDate.of(2026, 4, 13), weight = 150.0, reps = 10)
        )
        val aboveThresholdLbs = listOf(
            sessionOn(date = LocalDate.of(2026, 4, 13), weight = 221.0, reps = 10)
        )

        val lockedResult = evaluator.evaluate(belowThresholdLbs, WeightUnit.LBS)
            .first { it.id == AchievementId.IRON_WARRIOR }
        val unlockedResult = evaluator.evaluate(aboveThresholdLbs, WeightUnit.LBS)
            .first { it.id == AchievementId.IRON_WARRIOR }

        assertFalse(lockedResult.unlocked)
        assertTrue(unlockedResult.unlocked)
    }

    @Test
    fun `PERFECT_WEEK unlocks only when 7 distinct days fall in the same Monday-Sunday week`() {
        val monday = LocalDate.of(2026, 4, 13)
        val sameWeekSessions = (0L..6L).map { offset ->
            sessionOn(date = monday.plusDays(offset), weight = 50.0, reps = 5)
        }
        val splitWeeksSessions = (0L..6L).map { offset ->
            sessionOn(date = monday.plusDays(offset + 3), weight = 50.0, reps = 5)
        }

        val unlocked = evaluator.evaluate(sameWeekSessions, WeightUnit.KG)
            .first { it.id == AchievementId.PERFECT_WEEK }
        val locked = evaluator.evaluate(splitWeeksSessions, WeightUnit.KG)
            .first { it.id == AchievementId.PERFECT_WEEK }

        assertTrue(unlocked.unlocked)
        assertEquals(7L, unlocked.currentValue)
        assertFalse(locked.unlocked)
        assertEquals(4L, locked.currentValue)
    }

    @Test
    fun `evaluate tracks 4-week streak and 10k lifetime volume milestones`() {
        val startMonday = LocalDate.of(2026, 3, 2)
        val sessions = (0L until 10L).map { index ->
            // Spread across 4 consecutive weeks with 1,200 kg each = 12,000 kg total
            val date = startMonday.plusWeeks(index % 4).plusDays(index / 4)
            sessionOn(date = date, weight = 120.0, reps = 10)
        }

        val byId = evaluator.evaluate(sessions, WeightUnit.KG).associateBy { it.id }

        assertTrue(byId.getValue(AchievementId.TEN_WORKOUTS).unlocked)
        assertTrue(byId.getValue(AchievementId.STREAK_4_WEEKS).unlocked)
        assertTrue(byId.getValue(AchievementId.VOLUME_10K).unlocked)
        assertFalse(byId.getValue(AchievementId.VOLUME_100K).unlocked)
    }

    private fun sessionOn(
        date: LocalDate,
        weight: Double,
        reps: Int,
        isPr: Boolean = false
    ): WorkoutSession {
        val exercise = Exercise(
            id = "ex1",
            name = "Squat",
            category = ExerciseCategory.BARBELL,
            measureType = MeasureType.REPS_AND_WEIGHT,
            instructions = "",
            imagePath = null,
            bodyParts = listOf(BodyPart.CHEST)
        )
        return WorkoutSession(
            id = "s_${date}_$weight",
            templateId = null,
            name = "Workout",
            date = LocalDateTime.of(date.year, date.monthValue, date.dayOfMonth, 9, 0),
            durationSeconds = 2400L,
            exercises = listOf(
                SessionExercise(
                    id = "se1",
                    exercise = exercise,
                    sets = listOf(
                        WorkoutSet(
                            id = "set1",
                            weight = weight,
                            reps = reps,
                            completed = true,
                            isPr = isPr
                        )
                    )
                )
            )
        )
    }
}

package com.eugene.lift.domain.usecase.workout

import com.eugene.lift.domain.model.WorkoutSession
import com.eugene.lift.domain.model.WorkoutTemplate
import com.eugene.lift.ui.feature.profile.ProfileStatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class RoutineSuggestionEngineTest {

    private val engine = RoutineSuggestionEngine(ProfileStatsCalculator())

    @Test
    fun `suggest returns null when templates list is empty or all archived`() {
        val archived = template("t1", "Upper", sortOrder = 0, isArchived = true)

        assertNull(engine.suggest(emptyList(), emptyList(), LocalDate.of(2026, 4, 13)))
        assertNull(engine.suggest(emptyList(), listOf(archived), LocalDate.of(2026, 4, 13)))
    }

    @Test
    fun `suggest returns FirstActive when user has templates but no workout history`() {
        val t1 = template("t1", "Upper A", sortOrder = 0)
        val t2 = template("t2", "Lower A", sortOrder = 1)

        val suggestion = engine.suggest(emptyList(), listOf(t2, t1), LocalDate.of(2026, 4, 13))

        assertEquals(t1, suggestion?.template)
        assertEquals(SuggestionReason.FirstActive, suggestion?.reason)
    }

    @Test
    fun `suggest stays in NextInRotation when user has fewer than 4 distinct training weeks`() {
        val monday = LocalDate.of(2026, 4, 13)
        val upper = template("t1", "Upper A", sortOrder = 0, folderId = "f1")
        val lower = template("t2", "Lower A", sortOrder = 1, folderId = "f1")

        // Only 3 distinct weeks — even though all Mondays were Upper A, falls back to rotation after Saturday's Upper A
        val sessions = listOf(
            sessionOn(monday.minusWeeks(2), "t1"),
            sessionOn(monday.minusWeeks(1), "t1"),
            sessionOn(monday.minusDays(2), "t1") // Saturday of week -1 (still 2 distinct weeks)
        )

        val suggestion = engine.suggest(sessions, listOf(upper, lower), today = monday)

        assertEquals(lower, suggestion?.template)
        assertEquals(SuggestionReason.NextInRotation, suggestion?.reason)
    }

    @Test
    fun `suggest activates WeekdayHabit once history spans 4 distinct weeks`() {
        val todayMonday = LocalDate.of(2026, 4, 27)
        val upper = template("t1", "Upper A", sortOrder = 0, folderId = "f1")
        val lower = template("t2", "Lower A", sortOrder = 1, folderId = "f1")

        // 4 distinct weeks of history; 3 of last 4 Mondays were Upper A, most recent session was Lower A on Friday
        val sessions = listOf(
            sessionOn(todayMonday.minusWeeks(4), "t1"),
            sessionOn(todayMonday.minusWeeks(3), "t1"),
            sessionOn(todayMonday.minusWeeks(2), "t1"),
            sessionOn(todayMonday.minusWeeks(1).plusDays(4), "t2") // Friday of week -1
        )

        val suggestion = engine.suggest(sessions, listOf(upper, lower), today = todayMonday)

        assertEquals(upper, suggestion?.template)
        assertEquals(SuggestionReason.WeekdayHabit(DayOfWeek.MONDAY), suggestion?.reason)
    }

    @Test
    fun `suggest breaks weekday ties by most recent session`() {
        val todayWednesday = LocalDate.of(2026, 4, 29)
        val push = template("t1", "Push", sortOrder = 0)
        val pull = template("t2", "Pull", sortOrder = 1)

        val sessions = listOf(
            sessionOn(todayWednesday.minusWeeks(4), "t1"),
            sessionOn(todayWednesday.minusWeeks(3), "t1"),
            sessionOn(todayWednesday.minusWeeks(2), "t2"),
            sessionOn(todayWednesday.minusWeeks(1), "t2")
        )

        val suggestion = engine.suggest(sessions, listOf(push, pull), today = todayWednesday)

        assertEquals(pull, suggestion?.template)
        assertEquals(SuggestionReason.WeekdayHabit(DayOfWeek.WEDNESDAY), suggestion?.reason)
    }

    @Test
    fun `suggest ignores archived habitual template and wraps rotation inside folder`() {
        val today = LocalDate.of(2026, 4, 27)
        val archivedMonday = template("t_arch", "Old Monday", sortOrder = 0, isArchived = true, folderId = "f1")
        val push = template("t1", "Push", sortOrder = 0, folderId = "f1")
        val pull = template("t2", "Pull", sortOrder = 1, folderId = "f1")
        val legs = template("t3", "Legs", sortOrder = 2, folderId = "f1")

        val sessions = listOf(
            sessionOn(today.minusWeeks(4), "t_arch"),
            sessionOn(today.minusWeeks(3), "t_arch"),
            sessionOn(today.minusWeeks(2), "t_arch"),
            sessionOn(today.minusWeeks(1), "t3") // most recent active was Legs (last in folder)
        )

        val suggestion = engine.suggest(sessions, listOf(archivedMonday, push, pull, legs), today = today)

        assertEquals(push, suggestion?.template)
        assertEquals(SuggestionReason.NextInRotation, suggestion?.reason)
    }

    private fun template(
        id: String,
        name: String,
        sortOrder: Int,
        isArchived: Boolean = false,
        folderId: String? = null
    ) = WorkoutTemplate(
        id = id,
        name = name,
        sortOrder = sortOrder,
        isArchived = isArchived,
        folderId = folderId
    )

    private fun sessionOn(date: LocalDate, templateId: String?) = WorkoutSession(
        id = "s_${date}_$templateId",
        templateId = templateId,
        name = "Workout",
        date = LocalDateTime.of(date.year, date.monthValue, date.dayOfMonth, 18, 0),
        durationSeconds = 3000L
    )
}

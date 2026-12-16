package com.eugene.lift.domain.usecase.profile

import com.eugene.lift.domain.model.MascotMood
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class MascotMoodResolverTest {

    private val resolver = MascotMoodResolver()

    @Test
    fun `resolve returns STRONG_HAPPY when user worked out this week`() {
        val friday = LocalDate.of(2026, 4, 17)
        assertEquals(
            MascotMood.STRONG_HAPPY,
            resolver.resolve(currentStreak = 0, workedOutThisWeek = true, today = friday)
        )
        assertEquals(
            MascotMood.STRONG_HAPPY,
            resolver.resolve(currentStreak = 5, workedOutThisWeek = true, today = friday)
        )
    }

    @Test
    fun `resolve returns MOTIVATING early in week when streak is active and not yet trained`() {
        val monday = LocalDate.of(2026, 4, 13)
        val thursday = LocalDate.of(2026, 4, 16)
        assertEquals(
            MascotMood.MOTIVATING,
            resolver.resolve(currentStreak = 3, workedOutThisWeek = false, today = monday)
        )
        assertEquals(
            MascotMood.MOTIVATING,
            resolver.resolve(currentStreak = 3, workedOutThisWeek = false, today = thursday)
        )
    }

    @Test
    fun `resolve returns STREAK_AT_RISK from Friday to Sunday when streak is active and not yet trained`() {
        val friday = LocalDate.of(2026, 4, 17)
        val saturday = LocalDate.of(2026, 4, 18)
        val sunday = LocalDate.of(2026, 4, 19)
        assertEquals(
            MascotMood.STREAK_AT_RISK,
            resolver.resolve(currentStreak = 2, workedOutThisWeek = false, today = friday)
        )
        assertEquals(
            MascotMood.STREAK_AT_RISK,
            resolver.resolve(currentStreak = 2, workedOutThisWeek = false, today = saturday)
        )
        assertEquals(
            MascotMood.STREAK_AT_RISK,
            resolver.resolve(currentStreak = 2, workedOutThisWeek = false, today = sunday)
        )
    }

    @Test
    fun `resolve returns MOTIVATING on Sunday when streak is zero`() {
        val sunday = LocalDate.of(2026, 4, 19)
        assertEquals(
            MascotMood.MOTIVATING,
            resolver.resolve(currentStreak = 0, workedOutThisWeek = false, today = sunday)
        )
    }
}

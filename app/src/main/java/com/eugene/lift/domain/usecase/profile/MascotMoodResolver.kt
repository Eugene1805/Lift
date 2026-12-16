package com.eugene.lift.domain.usecase.profile

import com.eugene.lift.domain.model.MascotMood
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

/**
 * Resolves the Lift cat mascot mood from the user's weekly workout progress and streak status.
 */
class MascotMoodResolver @Inject constructor() {

    fun resolve(
        currentStreak: Int,
        workedOutThisWeek: Boolean,
        today: LocalDate = LocalDate.now()
    ): MascotMood {
        if (workedOutThisWeek) {
            return MascotMood.STRONG_HAPPY
        }
        if (currentStreak > 0 && today.dayOfWeek.value >= DayOfWeek.FRIDAY.value) {
            return MascotMood.STREAK_AT_RISK
        }
        return MascotMood.MOTIVATING
    }
}

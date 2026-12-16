package com.eugene.lift.domain.model

enum class AchievementId {
    FIRST_WORKOUT,
    FIRST_PR,
    TEN_WORKOUTS,
    FIFTY_WORKOUTS,
    CENTURY_CLUB,
    IRON_WARRIOR,
    VOLUME_10K,
    VOLUME_100K,
    PERFECT_WEEK,
    STREAK_4_WEEKS,
    STREAK_12_WEEKS
}

data class AchievementProgress(
    val id: AchievementId,
    val unlocked: Boolean,
    val currentValue: Long,
    val targetValue: Long
) {
    val progressFraction: Float
        get() = if (targetValue <= 0L) 1f else (currentValue.toFloat() / targetValue.toFloat()).coerceIn(0f, 1f)
}

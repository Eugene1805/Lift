package com.eugene.lift.domain.model

enum class InsightTone {
    POSITIVE,
    RECOVERY,
    INFO,
    WARNING
}

/**
 * Deterministic, offline-computed coaching insights derived from workout history.
 */
sealed interface TrainingInsight {
    val tone: InsightTone

    data class VolumeTrend(
        val percentChange: Int,
        val isIncrease: Boolean
    ) : TrainingInsight {
        override val tone: InsightTone = if (isIncrease) InsightTone.POSITIVE else InsightTone.INFO
    }

    data class RecoverySuggestion(
        val consecutiveDays: Int
    ) : TrainingInsight {
        override val tone: InsightTone = InsightTone.RECOVERY
    }

    data class ExerciseComparison(
        val fasterExerciseName: String,
        val slowerExerciseName: String,
        val fasterGainPercent: Int,
        val slowerGainPercent: Int
    ) : TrainingInsight {
        override val tone: InsightTone = InsightTone.POSITIVE
    }

    data class DeloadSuggestion(
        val highVolumeWeeks: Int,
        val volumeIncreasePercent: Int
    ) : TrainingInsight {
        override val tone: InsightTone = InsightTone.WARNING
    }
}

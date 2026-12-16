package com.eugene.lift.domain.model

/**
 * Side-by-side numeric comparison between a baseline (`left`) and target (`right`) metric.
 */
data class MetricDelta(
    val left: Double,
    val right: Double,
    val delta: Double,
    val percentDelta: Int?
)

/**
 * Side-by-side comparison for a single exercise appearing in either or both sessions.
 */
data class ExerciseComparisonRow(
    val exerciseId: String,
    val exerciseName: String,
    val measureType: MeasureType,
    val leftBestWeight: Double?,
    val rightBestWeight: Double?,
    val leftVolume: Double?,
    val rightVolume: Double?,
    val leftSets: Int,
    val rightSets: Int,
    val volumeDelta: Double?
)

/**
 * Full side-by-side comparison payload for two completed workout sessions.
 */
data class SessionComparisonResult(
    val leftSession: WorkoutSession,
    val rightSession: WorkoutSession,
    val volume: MetricDelta,
    val totalSets: MetricDelta,
    val totalReps: MetricDelta,
    val durationSeconds: MetricDelta,
    val exerciseRows: List<ExerciseComparisonRow>
)

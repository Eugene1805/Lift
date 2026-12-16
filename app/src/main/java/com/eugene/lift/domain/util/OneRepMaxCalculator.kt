package com.eugene.lift.domain.util

import kotlin.math.roundToLong

data class TrainingZone(
    val percentage: Int,
    val targetReps: Int,
    val weight: Double
)

/**
 * Estimates one-rep maximum (Epley formula) and derives percentage-based training zones.
 */
object OneRepMaxCalculator {

    private val zoneSpec = listOf(
        100 to 1,
        95 to 2,
        90 to 4,
        85 to 6,
        80 to 8,
        75 to 10,
        70 to 12
    )

    fun estimate(weight: Double, reps: Int): Double {
        if (!weight.isFinite() || weight <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return roundToHalf(weight)
        val raw = weight * (1.0 + reps / 30.0)
        return roundToHalf(raw)
    }

    fun trainingZones(estimated1Rm: Double): List<TrainingZone> {
        if (!estimated1Rm.isFinite() || estimated1Rm <= 0.0) return emptyList()
        return zoneSpec.map { (pct, reps) ->
            TrainingZone(
                percentage = pct,
                targetReps = reps,
                weight = roundToHalf(estimated1Rm * (pct / 100.0))
            )
        }
    }

    private fun roundToHalf(value: Double): Double = (value * 2.0).roundToLong() / 2.0
}

package com.eugene.lift.domain.util

import com.eugene.lift.domain.model.WeightUnit
import kotlin.math.roundToLong

/**
 * Computes unit-aware quick weight increments for active workout swipe gestures.
 */
object WeightQuickAdjuster {

    private const val STEP_KG = 2.5
    private const val STEP_LBS = 5.0

    fun stepFor(unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> STEP_KG
        WeightUnit.LBS -> STEP_LBS
    }

    fun adjust(
        currentWeight: Double,
        deltaSteps: Int,
        unit: WeightUnit
    ): Double {
        if (deltaSteps == 0) return currentWeight.coerceAtLeast(0.0)
        val raw = currentWeight.coerceAtLeast(0.0) + deltaSteps * stepFor(unit)
        val clamped = raw.coerceAtLeast(0.0)
        return (clamped * 4.0).roundToLong() / 4.0
    }
}

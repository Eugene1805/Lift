package com.eugene.lift.domain.util

import com.eugene.lift.domain.model.WeightUnit
import kotlin.math.roundToLong

data class PlateCount(
    val plateWeight: Double,
    val countPerSide: Int
)

data class PlateBreakdown(
    val targetWeight: Double,
    val barWeight: Double,
    val weightUnit: WeightUnit,
    val platesPerSide: List<PlateCount>,
    val achievedTotalWeight: Double,
    val remainderPerSide: Double,
    val isBelowBarWeight: Boolean
)

/**
 * Computes standard per-side barbell plate loading from a total target weight.
 */
object PlateCalculator {

    private const val EPSILON = 1e-6

    fun defaultBarWeight(unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> 20.0
        WeightUnit.LBS -> 45.0
    }

    fun barPresets(unit: WeightUnit): List<Double> = when (unit) {
        WeightUnit.KG -> listOf(20.0, 15.0, 0.0)
        WeightUnit.LBS -> listOf(45.0, 35.0, 0.0)
    }

    fun standardPlates(unit: WeightUnit): List<Double> = when (unit) {
        WeightUnit.KG -> listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
        WeightUnit.LBS -> listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)
    }

    fun calculate(
        targetWeight: Double,
        weightUnit: WeightUnit,
        barWeight: Double = defaultBarWeight(weightUnit)
    ): PlateBreakdown {
        val safeTarget = targetWeight.coerceAtLeast(0.0)
        val safeBar = barWeight.coerceAtLeast(0.0)

        if (safeTarget + EPSILON < safeBar) {
            return PlateBreakdown(
                targetWeight = safeTarget,
                barWeight = safeBar,
                weightUnit = weightUnit,
                platesPerSide = emptyList(),
                achievedTotalWeight = safeTarget,
                remainderPerSide = 0.0,
                isBelowBarWeight = true
            )
        }

        var remainingPerSide = (safeTarget - safeBar) / 2.0
        val counts = mutableListOf<PlateCount>()

        for (plate in standardPlates(weightUnit)) {
            if (remainingPerSide + EPSILON < plate) continue
            val count = ((remainingPerSide + EPSILON) / plate).toInt()
            if (count > 0) {
                counts += PlateCount(plateWeight = plate, countPerSide = count)
                remainingPerSide = (remainingPerSide - count * plate).coerceAtLeast(0.0)
            }
        }

        val cleanRemainder = ((remainingPerSide * 100.0).roundToLong() / 100.0)
        val loadedPerSide = counts.sumOf { it.plateWeight * it.countPerSide }
        val achieved = ((safeBar + loadedPerSide * 2.0) * 100.0).roundToLong() / 100.0

        return PlateBreakdown(
            targetWeight = safeTarget,
            barWeight = safeBar,
            weightUnit = weightUnit,
            platesPerSide = counts,
            achievedTotalWeight = achieved,
            remainderPerSide = cleanRemainder,
            isBelowBarWeight = false
        )
    }
}

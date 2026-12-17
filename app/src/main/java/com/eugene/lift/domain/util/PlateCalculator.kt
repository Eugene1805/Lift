package com.eugene.lift.domain.util

import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseCategory
import com.eugene.lift.domain.model.MeasureType
import com.eugene.lift.domain.model.WeightUnit
import kotlin.math.roundToLong

enum class PlateLoadingMode {
    BARBELL,
    PLATE_LOADED_MACHINE,
    SINGLE_STACK
}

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
    val isBelowBarWeight: Boolean,
    val isSingleStack: Boolean = false
)

/**
 * Determines plate-calculator eligibility by equipment modality and computes
 * per-side or single-stack (dip belt / loading pin) plate breakdowns.
 */
object PlateCalculator {

    private const val EPSILON = 1e-6

    private val SINGLE_STACK_BARBELL_SEEDS = setOf(
        "seed_t_bar_row",
        "seed_landmine_press"
    )

    private val EZ_BAR_SEEDS = setOf(
        "seed_ez_bar_curl",
        "seed_skull_crusher"
    )

    private val PLATE_LOADED_MACHINE_SEEDS = setOf(
        "seed_leg_press",
        "seed_high_foot_leg_press",
        "seed_narrow_leg_press",
        "seed_wide_leg_press",
        "seed_single_leg_press",
        "seed_hack_squat",
        "seed_pendulum_squat",
        "seed_seated_calf_raise"
    )

    fun loadingModeFor(exercise: Exercise): PlateLoadingMode? {
        if (exercise.measureType != MeasureType.REPS_AND_WEIGHT) return null
        val seed = exercise.seedKey
        return when (exercise.category) {
            ExerciseCategory.BARBELL -> {
                if (seed in SINGLE_STACK_BARBELL_SEEDS) PlateLoadingMode.SINGLE_STACK
                else PlateLoadingMode.BARBELL
            }
            ExerciseCategory.WEIGHTED_BODYWEIGHT -> PlateLoadingMode.SINGLE_STACK
            ExerciseCategory.MACHINE -> {
                val isSmith = seed?.startsWith("seed_smith_machine_") == true ||
                    exercise.name.contains("smith", ignoreCase = true)
                when {
                    isSmith -> PlateLoadingMode.BARBELL
                    seed in PLATE_LOADED_MACHINE_SEEDS -> PlateLoadingMode.PLATE_LOADED_MACHINE
                    else -> null
                }
            }
            else -> null
        }
    }

    fun defaultBarWeightFor(exercise: Exercise, unit: WeightUnit): Double {
        val mode = loadingModeFor(exercise) ?: return 0.0
        if (mode != PlateLoadingMode.BARBELL) return 0.0

        val seed = exercise.seedKey
        val isSmith = seed?.startsWith("seed_smith_machine_") == true ||
            exercise.name.contains("smith", ignoreCase = true)
        if (isSmith) return 0.0

        if (seed in EZ_BAR_SEEDS) {
            return if (unit == WeightUnit.LBS) 20.0 else 10.0
        }
        return defaultBarWeight(unit)
    }

    fun defaultBarWeight(unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> 20.0
        WeightUnit.LBS -> 45.0
    }

    fun barPresets(unit: WeightUnit): List<Double> = when (unit) {
        WeightUnit.KG -> listOf(20.0, 15.0, 10.0, 0.0)
        WeightUnit.LBS -> listOf(45.0, 35.0, 20.0, 0.0)
    }

    fun standardPlates(unit: WeightUnit): List<Double> = when (unit) {
        WeightUnit.KG -> listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
        WeightUnit.LBS -> listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)
    }

    fun calculate(
        targetWeight: Double,
        weightUnit: WeightUnit,
        barWeight: Double = defaultBarWeight(weightUnit),
        singleStack: Boolean = false
    ): PlateBreakdown {
        val safeTarget = targetWeight.coerceAtLeast(0.0)
        if (singleStack) {
            return calculateSingleStack(safeTarget, weightUnit)
        }

        val safeBar = barWeight.coerceAtLeast(0.0)
        if (safeTarget + EPSILON < safeBar) {
            return PlateBreakdown(
                targetWeight = safeTarget,
                barWeight = safeBar,
                weightUnit = weightUnit,
                platesPerSide = emptyList(),
                achievedTotalWeight = safeTarget,
                remainderPerSide = 0.0,
                isBelowBarWeight = true,
                isSingleStack = false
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
            isBelowBarWeight = false,
            isSingleStack = false
        )
    }

    private fun calculateSingleStack(
        safeTarget: Double,
        weightUnit: WeightUnit
    ): PlateBreakdown {
        var remaining = safeTarget
        val counts = mutableListOf<PlateCount>()

        for (plate in standardPlates(weightUnit)) {
            if (remaining + EPSILON < plate) continue
            val count = ((remaining + EPSILON) / plate).toInt()
            if (count > 0) {
                counts += PlateCount(plateWeight = plate, countPerSide = count)
                remaining = (remaining - count * plate).coerceAtLeast(0.0)
            }
        }

        val cleanRemainder = ((remaining * 100.0).roundToLong() / 100.0)
        val loaded = counts.sumOf { it.plateWeight * it.countPerSide }
        val achieved = (loaded * 100.0).roundToLong() / 100.0

        return PlateBreakdown(
            targetWeight = safeTarget,
            barWeight = 0.0,
            weightUnit = weightUnit,
            platesPerSide = counts,
            achievedTotalWeight = achieved,
            remainderPerSide = cleanRemainder,
            isBelowBarWeight = false,
            isSingleStack = true
        )
    }
}

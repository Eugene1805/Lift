package com.eugene.lift.domain.util

import kotlin.math.round

enum class FfmiReferenceSex {
    MALE,
    FEMALE
}

enum class FfmiCategory {
    BELOW_AVERAGE,
    AVERAGE,
    ABOVE_AVERAGE,
    ATHLETIC,
    SUPERIOR,
    ELITE_NATURAL_LIMIT
}

data class FfmiResult(
    val leanMassKg: Double,
    val fatMassKg: Double,
    val ffmi: Double,
    val normalizedFfmi: Double,
    val category: FfmiCategory
)

/**
 * Offline Fat-Free Mass Index (FFMI) calculator using Kouri et al. (1995) height normalization.
 */
object FfmiCalculator {

    private const val MIN_WEIGHT_KG = 20.0
    private const val MAX_WEIGHT_KG = 300.0
    private const val MIN_HEIGHT_CM = 100.0
    private const val MAX_HEIGHT_CM = 250.0
    private const val MIN_BODY_FAT_PCT = 2.0
    private const val MAX_BODY_FAT_PCT = 65.0
    private const val KOURI_HEIGHT_FACTOR = 6.1
    private const val KOURI_REFERENCE_HEIGHT_M = 1.8

    fun calculate(
        weightKg: Double,
        heightCm: Double,
        bodyFatPercent: Double,
        referenceSex: FfmiReferenceSex
    ): FfmiResult? {
        if (!weightKg.isFinite() || !heightCm.isFinite() || !bodyFatPercent.isFinite()) return null
        if (weightKg !in MIN_WEIGHT_KG..MAX_WEIGHT_KG) return null
        if (heightCm !in MIN_HEIGHT_CM..MAX_HEIGHT_CM) return null
        if (bodyFatPercent !in MIN_BODY_FAT_PCT..MAX_BODY_FAT_PCT) return null

        val heightM = heightCm / 100.0
        val fatMassKg = weightKg * (bodyFatPercent / 100.0)
        val leanMassKg = weightKg - fatMassKg
        val ffmi = leanMassKg / (heightM * heightM)
        val normalizedFfmi = ffmi + KOURI_HEIGHT_FACTOR * (KOURI_REFERENCE_HEIGHT_M - heightM)

        val roundedNorm = roundOneDecimal(normalizedFfmi)
        return FfmiResult(
            leanMassKg = roundOneDecimal(leanMassKg),
            fatMassKg = roundOneDecimal(fatMassKg),
            ffmi = roundOneDecimal(ffmi),
            normalizedFfmi = roundedNorm,
            category = classify(roundedNorm, referenceSex)
        )
    }

    fun feetInchesToCm(feet: Int, inches: Double): Double = (feet * 12.0 + inches) * 2.54

    private fun classify(normalizedFfmi: Double, sex: FfmiReferenceSex): FfmiCategory = when (sex) {
        FfmiReferenceSex.MALE -> when {
            normalizedFfmi < 18.0 -> FfmiCategory.BELOW_AVERAGE
            normalizedFfmi < 20.0 -> FfmiCategory.AVERAGE
            normalizedFfmi < 22.0 -> FfmiCategory.ABOVE_AVERAGE
            normalizedFfmi < 23.0 -> FfmiCategory.ATHLETIC
            normalizedFfmi < 25.0 -> FfmiCategory.SUPERIOR
            else -> FfmiCategory.ELITE_NATURAL_LIMIT
        }
        FfmiReferenceSex.FEMALE -> when {
            normalizedFfmi < 14.0 -> FfmiCategory.BELOW_AVERAGE
            normalizedFfmi < 16.0 -> FfmiCategory.AVERAGE
            normalizedFfmi < 18.0 -> FfmiCategory.ABOVE_AVERAGE
            normalizedFfmi < 19.5 -> FfmiCategory.ATHLETIC
            normalizedFfmi < 21.0 -> FfmiCategory.SUPERIOR
            else -> FfmiCategory.ELITE_NATURAL_LIMIT
        }
    }

    private fun roundOneDecimal(value: Double): Double = round(value * 10.0) / 10.0
}

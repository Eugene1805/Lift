package com.eugene.lift.ui.feature.settings

import androidx.annotation.StringRes
import com.eugene.lift.R
import com.eugene.lift.domain.model.DistanceUnit
import com.eugene.lift.domain.model.WeightUnit

enum class SettingsSubmenu(@get:StringRes val titleRes: Int) {
    APPEARANCE(R.string.section_appearance),
    UNITS(R.string.section_units),
    WORKOUT(R.string.section_workout),
    DATA(R.string.section_data),
    HELP(R.string.section_help),
    ABOUT(R.string.section_about)
}

internal fun formatAppearanceSummary(
    themeName: String,
    languageName: String
): String = "$themeName · $languageName"

internal fun formatUnitsSummary(
    weightUnit: WeightUnit,
    distanceUnit: DistanceUnit,
    kmLabel: String,
    milesLabel: String
): String {
    val distanceLabel = when (distanceUnit) {
        DistanceUnit.KM -> kmLabel
        DistanceUnit.MILES -> milesLabel
    }
    return "${weightUnit.name} · $distanceLabel"
}

internal fun formatWorkoutSummary(
    effortMetric: String?,
    autoTimerEnabled: Boolean,
    rpeLabel: String,
    rirLabel: String,
    hiddenLabel: String,
    autoTimerOnLabel: String,
    autoTimerOffLabel: String
): String {
    val effortLabel = when (effortMetric) {
        "RPE" -> rpeLabel
        "RIR" -> rirLabel
        else -> hiddenLabel
    }
    val timerLabel = if (autoTimerEnabled) autoTimerOnLabel else autoTimerOffLabel
    return "$effortLabel · $timerLabel"
}

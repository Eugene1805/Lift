package com.eugene.lift.ui.feature.exercises.detail

import com.eugene.lift.domain.model.DistanceUnit
import com.eugene.lift.domain.model.Exercise
import com.eugene.lift.domain.model.ExerciseHistoryEntry
import com.eugene.lift.domain.model.WeightUnit

enum class ExerciseDetailTab {
    ABOUT,
    HISTORY
}

data class ExerciseDetailUiState(
    val exercise: Exercise? = null,
    val isLoading: Boolean = true,
    val selectedTab: ExerciseDetailTab = ExerciseDetailTab.ABOUT,
    val historyEntries: List<ExerciseHistoryEntry> = emptyList(),
    val weightUnit: WeightUnit = WeightUnit.KG,
    val distanceUnit: DistanceUnit = DistanceUnit.KM
)

sealed interface ExerciseDetailUiEvent {
    data object BackClicked : ExerciseDetailUiEvent
    data object EditClicked : ExerciseDetailUiEvent
    data class TabSelected(val tab: ExerciseDetailTab) : ExerciseDetailUiEvent
}

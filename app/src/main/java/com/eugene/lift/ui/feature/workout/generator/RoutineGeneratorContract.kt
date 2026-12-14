package com.eugene.lift.ui.feature.workout.generator

import com.eugene.lift.domain.model.ExperienceLevel
import com.eugene.lift.domain.model.GeneratedRoutinePlan
import com.eugene.lift.domain.model.MuscleFocus
import com.eugene.lift.domain.model.RoutineDayTitleKey
import com.eugene.lift.domain.model.RoutineGeneratorRequest
import com.eugene.lift.domain.model.SessionDuration
import com.eugene.lift.domain.model.TrainingGoal

enum class GeneratorStep {
    CONFIGURE,
    PREVIEW
}

data class RoutineGeneratorUiState(
    val step: GeneratorStep = GeneratorStep.CONFIGURE,
    val request: RoutineGeneratorRequest = RoutineGeneratorRequest(),
    val generatedPlan: GeneratedRoutinePlan? = null,
    val isGenerating: Boolean = false,
    val isSaving: Boolean = false,
    val errorRes: Int? = null
)

sealed interface RoutineGeneratorUiEvent {
    data class GoalSelected(val goal: TrainingGoal) : RoutineGeneratorUiEvent
    data class DaysSelected(val days: Int) : RoutineGeneratorUiEvent
    data class DurationSelected(val duration: SessionDuration) : RoutineGeneratorUiEvent
    data class LevelSelected(val level: ExperienceLevel) : RoutineGeneratorUiEvent
    data class PriorityMuscleToggled(val muscle: MuscleFocus) : RoutineGeneratorUiEvent

    data class GenerateClicked(
        val defaultFolderName: String,
        val defaultFolderColor: String,
        val dayTitleResolver: (RoutineDayTitleKey) -> String
    ) : RoutineGeneratorUiEvent

    data class RegenerateClicked(
        val defaultFolderName: String,
        val defaultFolderColor: String,
        val dayTitleResolver: (RoutineDayTitleKey) -> String
    ) : RoutineGeneratorUiEvent

    data object BackToConfigureClicked : RoutineGeneratorUiEvent
    data class FolderNameChanged(val name: String) : RoutineGeneratorUiEvent
    data class FolderColorChanged(val color: String) : RoutineGeneratorUiEvent
    data class DayRenamed(val dayId: String, val name: String) : RoutineGeneratorUiEvent
    data class ExerciseSetsChanged(val dayId: String, val exerciseId: String, val delta: Int) : RoutineGeneratorUiEvent
    data class ExerciseSwapped(val dayId: String, val exerciseId: String) : RoutineGeneratorUiEvent
    data class ExerciseRemoved(val dayId: String, val exerciseId: String) : RoutineGeneratorUiEvent
    data object SaveSplitClicked : RoutineGeneratorUiEvent
    data object DismissError : RoutineGeneratorUiEvent
}

sealed interface RoutineGeneratorEffect {
    data class SavedAndClose(val folderId: String) : RoutineGeneratorEffect
}

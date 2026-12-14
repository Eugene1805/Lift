package com.eugene.lift.domain.model

import androidx.annotation.StringRes
import com.eugene.lift.R

enum class TrainingGoal(
    @get:StringRes val labelRes: Int,
    @get:StringRes val descriptionRes: Int
) {
    HYPERTROPHY(R.string.goal_hypertrophy, R.string.goal_hypertrophy_desc),
    STRENGTH(R.string.goal_strength, R.string.goal_strength_desc),
    ENDURANCE_RECOMP(R.string.goal_endurance, R.string.goal_endurance_desc)
}

enum class ExperienceLevel(
    @get:StringRes val labelRes: Int,
    @get:StringRes val descriptionRes: Int
) {
    BEGINNER(R.string.level_beginner, R.string.level_beginner_desc),
    INTERMEDIATE(R.string.level_intermediate, R.string.level_intermediate_desc),
    ADVANCED(R.string.level_advanced, R.string.level_advanced_desc)
}

enum class SessionDuration(
    val minutes: Int,
    @get:StringRes val labelRes: Int
) {
    SHORT_30(30, R.string.duration_30_min),
    MEDIUM_45(45, R.string.duration_45_min),
    STANDARD_60(60, R.string.duration_60_min),
    LONG_90(90, R.string.duration_90_min)
}

enum class MuscleFocus(
    @get:StringRes val labelRes: Int,
    val primaryBodyParts: Set<BodyPart>
) {
    CHEST(R.string.focus_chest, setOf(BodyPart.CHEST)),
    BACK(R.string.focus_back, setOf(BodyPart.LATS, BodyPart.TRAPS, BodyPart.BACK)),
    SHOULDERS(R.string.focus_shoulders, setOf(BodyPart.FRONT_DELTS, BodyPart.SIDE_DELTS, BodyPart.REAR_DELTS, BodyPart.SHOULDERS)),
    BICEPS(R.string.focus_biceps, setOf(BodyPart.BICEPS, BodyPart.FOREARMS)),
    TRICEPS(R.string.focus_triceps, setOf(BodyPart.TRICEPS)),
    QUADS(R.string.focus_quads, setOf(BodyPart.QUADRICEPS, BodyPart.LEGS)),
    POSTERIOR_CHAIN(R.string.focus_posterior_chain, setOf(BodyPart.HAMSTRINGS, BodyPart.GLUTES, BodyPart.LOWER_BACK, BodyPart.ABDUCTORS, BodyPart.ADDUCTORS)),
    CALVES(R.string.focus_calves, setOf(BodyPart.CALVES)),
    CORE(R.string.focus_core, setOf(BodyPart.CORE))
}

enum class SplitType(@get:StringRes val labelRes: Int) {
    FULL_BODY(R.string.split_full_body),
    UPPER_LOWER(R.string.split_upper_lower),
    UPPER_LOWER_PPL(R.string.split_upper_lower_ppl),
    PUSH_PULL_LEGS(R.string.split_push_pull_legs)
}

enum class RoutineDayTitleKey(@get:StringRes val labelRes: Int) {
    FULL_BODY_A(R.string.day_full_body_a),
    FULL_BODY_B(R.string.day_full_body_b),
    FULL_BODY_C(R.string.day_full_body_c),
    UPPER_A(R.string.day_upper_a),
    LOWER_A(R.string.day_lower_a),
    UPPER_B(R.string.day_upper_b),
    LOWER_B(R.string.day_lower_b),
    UPPER(R.string.day_upper),
    LOWER(R.string.day_lower),
    PUSH(R.string.day_push),
    PULL(R.string.day_pull),
    LEGS(R.string.day_legs),
    PUSH_A(R.string.day_push_a),
    PULL_A(R.string.day_pull_a),
    LEGS_A(R.string.day_legs_a),
    PUSH_B(R.string.day_push_b),
    PULL_B(R.string.day_pull_b),
    LEGS_B(R.string.day_legs_b)
}

data class RoutineGeneratorRequest(
    val goal: TrainingGoal = TrainingGoal.HYPERTROPHY,
    val daysPerWeek: Int = 4,
    val duration: SessionDuration = SessionDuration.STANDARD_60,
    val level: ExperienceLevel = ExperienceLevel.INTERMEDIATE,
    val priorityMuscles: Set<MuscleFocus> = emptySet(),
    val variationSeed: Int = 0
)

data class GeneratedRoutineDay(
    val id: String,
    val dayNumber: Int,
    val titleKey: RoutineDayTitleKey,
    val name: String,
    val focusAreas: List<MuscleFocus>,
    val exercises: List<TemplateExercise>
)

data class GeneratedRoutinePlan(
    val splitType: SplitType,
    val folderName: String,
    val folderColor: String,
    val days: List<GeneratedRoutineDay>
)

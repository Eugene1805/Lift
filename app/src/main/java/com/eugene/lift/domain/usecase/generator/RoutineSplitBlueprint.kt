package com.eugene.lift.domain.usecase.generator

import com.eugene.lift.domain.model.BodyPart
import com.eugene.lift.domain.model.MuscleFocus
import com.eugene.lift.domain.model.RoutineDayTitleKey
import com.eugene.lift.domain.model.SessionDuration
import com.eugene.lift.domain.model.SplitType

enum class SlotRole { COMPOUND, ISOLATION }

data class ExerciseSlot(
    val targetBodyParts: Set<BodyPart>,
    val role: SlotRole,
    val focus: MuscleFocus
)

data class DayBlueprint(
    val dayNumber: Int,
    val titleKey: RoutineDayTitleKey,
    val focusAreas: List<MuscleFocus>,
    val coreSlots: List<ExerciseSlot>,
    val extendedSlots: List<ExerciseSlot>
)

data class SplitBlueprint(
    val splitType: SplitType,
    val days: List<DayBlueprint>
)

/**
 * Provides training split structures and duration-scaled exercise slots without network access.
 */
object RoutineSplitBlueprint {

    fun forDays(daysPerWeek: Int): SplitBlueprint {
        return when (daysPerWeek.coerceIn(2, 6)) {
            2 -> SplitBlueprint(
                splitType = SplitType.FULL_BODY,
                days = listOf(
                    fullBodyDay(1, RoutineDayTitleKey.FULL_BODY_A),
                    fullBodyDay(2, RoutineDayTitleKey.FULL_BODY_B)
                )
            )
            3 -> SplitBlueprint(
                splitType = SplitType.FULL_BODY,
                days = listOf(
                    fullBodyDay(1, RoutineDayTitleKey.FULL_BODY_A),
                    fullBodyDay(2, RoutineDayTitleKey.FULL_BODY_B),
                    fullBodyDay(3, RoutineDayTitleKey.FULL_BODY_C)
                )
            )
            4 -> SplitBlueprint(
                splitType = SplitType.UPPER_LOWER,
                days = listOf(
                    upperDay(1, RoutineDayTitleKey.UPPER_A),
                    lowerDay(2, RoutineDayTitleKey.LOWER_A),
                    upperDay(3, RoutineDayTitleKey.UPPER_B),
                    lowerDay(4, RoutineDayTitleKey.LOWER_B)
                )
            )
            5 -> SplitBlueprint(
                splitType = SplitType.UPPER_LOWER_PPL,
                days = listOf(
                    upperDay(1, RoutineDayTitleKey.UPPER),
                    lowerDay(2, RoutineDayTitleKey.LOWER),
                    pushDay(3, RoutineDayTitleKey.PUSH),
                    pullDay(4, RoutineDayTitleKey.PULL),
                    legsDay(5, RoutineDayTitleKey.LEGS)
                )
            )
            else -> SplitBlueprint(
                splitType = SplitType.PUSH_PULL_LEGS,
                days = listOf(
                    pushDay(1, RoutineDayTitleKey.PUSH_A),
                    pullDay(2, RoutineDayTitleKey.PULL_A),
                    legsDay(3, RoutineDayTitleKey.LEGS_A),
                    pushDay(4, RoutineDayTitleKey.PUSH_B),
                    pullDay(5, RoutineDayTitleKey.PULL_B),
                    legsDay(6, RoutineDayTitleKey.LEGS_B)
                )
            )
        }
    }

    /**
     * Resolves day slots scaled to [duration] while injecting volume for matching [priorityMuscles].
     */
    fun resolveSlots(
        day: DayBlueprint,
        duration: SessionDuration,
        priorityMuscles: Set<MuscleFocus>
    ): List<ExerciseSlot> {
        val targetCount = when (duration) {
            SessionDuration.SHORT_30 -> 4
            SessionDuration.MEDIUM_45 -> 5
            SessionDuration.STANDARD_60 -> 6
            SessionDuration.LONG_90 -> 8
        }
        val combined = (day.coreSlots + day.extendedSlots).take(targetCount).toMutableList()
        val matchingPriorities = priorityMuscles.filter { priority ->
            priority in day.focusAreas || SplitType.FULL_BODY.matchesAll(day.focusAreas)
        }
        if (matchingPriorities.isEmpty() || combined.isEmpty()) return combined

        var replaceCursor = combined.lastIndex
        matchingPriorities.forEach { priority ->
            if (replaceCursor >= 2) {
                combined[replaceCursor] = slot(
                    focus = priority,
                    role = if (priority in listOf(MuscleFocus.BICEPS, MuscleFocus.TRICEPS, MuscleFocus.CALVES, MuscleFocus.CORE)) {
                        SlotRole.ISOLATION
                    } else {
                        SlotRole.COMPOUND
                    }
                )
                replaceCursor--
            }
        }
        return combined
    }

    private fun SplitType.matchesAll(focusAreas: List<MuscleFocus>): Boolean {
        return this == SplitType.FULL_BODY &&
            MuscleFocus.CHEST in focusAreas &&
            MuscleFocus.BACK in focusAreas &&
            MuscleFocus.QUADS in focusAreas
    }

    private fun slot(focus: MuscleFocus, role: SlotRole) = ExerciseSlot(
        targetBodyParts = focus.primaryBodyParts,
        role = role,
        focus = focus
    )

    private fun fullBodyDay(dayNumber: Int, titleKey: RoutineDayTitleKey) = DayBlueprint(
        dayNumber = dayNumber,
        titleKey = titleKey,
        focusAreas = listOf(
            MuscleFocus.QUADS,
            MuscleFocus.CHEST,
            MuscleFocus.BACK,
            MuscleFocus.SHOULDERS,
            MuscleFocus.POSTERIOR_CHAIN,
            MuscleFocus.BICEPS,
            MuscleFocus.TRICEPS,
            MuscleFocus.CORE
        ),
        coreSlots = listOf(
            slot(MuscleFocus.QUADS, SlotRole.COMPOUND),
            slot(MuscleFocus.CHEST, SlotRole.COMPOUND),
            slot(MuscleFocus.BACK, SlotRole.COMPOUND),
            slot(MuscleFocus.SHOULDERS, SlotRole.COMPOUND)
        ),
        extendedSlots = listOf(
            slot(MuscleFocus.POSTERIOR_CHAIN, SlotRole.COMPOUND),
            slot(MuscleFocus.BICEPS, SlotRole.ISOLATION),
            slot(MuscleFocus.TRICEPS, SlotRole.ISOLATION),
            slot(MuscleFocus.CORE, SlotRole.ISOLATION)
        )
    )

    private fun upperDay(dayNumber: Int, titleKey: RoutineDayTitleKey) = DayBlueprint(
        dayNumber = dayNumber,
        titleKey = titleKey,
        focusAreas = listOf(
            MuscleFocus.CHEST,
            MuscleFocus.BACK,
            MuscleFocus.SHOULDERS,
            MuscleFocus.BICEPS,
            MuscleFocus.TRICEPS,
            MuscleFocus.CORE
        ),
        coreSlots = listOf(
            slot(MuscleFocus.CHEST, SlotRole.COMPOUND),
            slot(MuscleFocus.BACK, SlotRole.COMPOUND),
            slot(MuscleFocus.SHOULDERS, SlotRole.COMPOUND),
            slot(MuscleFocus.BACK, SlotRole.ISOLATION)
        ),
        extendedSlots = listOf(
            slot(MuscleFocus.BICEPS, SlotRole.ISOLATION),
            slot(MuscleFocus.TRICEPS, SlotRole.ISOLATION),
            slot(MuscleFocus.CHEST, SlotRole.ISOLATION),
            slot(MuscleFocus.SHOULDERS, SlotRole.ISOLATION)
        )
    )

    private fun lowerDay(dayNumber: Int, titleKey: RoutineDayTitleKey) = DayBlueprint(
        dayNumber = dayNumber,
        titleKey = titleKey,
        focusAreas = listOf(
            MuscleFocus.QUADS,
            MuscleFocus.POSTERIOR_CHAIN,
            MuscleFocus.CALVES,
            MuscleFocus.CORE
        ),
        coreSlots = listOf(
            slot(MuscleFocus.QUADS, SlotRole.COMPOUND),
            slot(MuscleFocus.POSTERIOR_CHAIN, SlotRole.COMPOUND),
            slot(MuscleFocus.QUADS, SlotRole.ISOLATION),
            slot(MuscleFocus.POSTERIOR_CHAIN, SlotRole.ISOLATION)
        ),
        extendedSlots = listOf(
            slot(MuscleFocus.CALVES, SlotRole.ISOLATION),
            slot(MuscleFocus.CORE, SlotRole.ISOLATION),
            slot(MuscleFocus.POSTERIOR_CHAIN, SlotRole.COMPOUND),
            slot(MuscleFocus.CALVES, SlotRole.ISOLATION)
        )
    )

    private fun pushDay(dayNumber: Int, titleKey: RoutineDayTitleKey) = DayBlueprint(
        dayNumber = dayNumber,
        titleKey = titleKey,
        focusAreas = listOf(MuscleFocus.CHEST, MuscleFocus.SHOULDERS, MuscleFocus.TRICEPS, MuscleFocus.CORE),
        coreSlots = listOf(
            slot(MuscleFocus.CHEST, SlotRole.COMPOUND),
            slot(MuscleFocus.SHOULDERS, SlotRole.COMPOUND),
            slot(MuscleFocus.CHEST, SlotRole.ISOLATION),
            slot(MuscleFocus.TRICEPS, SlotRole.ISOLATION)
        ),
        extendedSlots = listOf(
            slot(MuscleFocus.SHOULDERS, SlotRole.ISOLATION),
            slot(MuscleFocus.TRICEPS, SlotRole.ISOLATION),
            slot(MuscleFocus.CHEST, SlotRole.COMPOUND),
            slot(MuscleFocus.CORE, SlotRole.ISOLATION)
        )
    )

    private fun pullDay(dayNumber: Int, titleKey: RoutineDayTitleKey) = DayBlueprint(
        dayNumber = dayNumber,
        titleKey = titleKey,
        focusAreas = listOf(MuscleFocus.BACK, MuscleFocus.SHOULDERS, MuscleFocus.BICEPS, MuscleFocus.CORE),
        coreSlots = listOf(
            slot(MuscleFocus.BACK, SlotRole.COMPOUND),
            slot(MuscleFocus.BACK, SlotRole.COMPOUND),
            slot(MuscleFocus.SHOULDERS, SlotRole.ISOLATION),
            slot(MuscleFocus.BICEPS, SlotRole.ISOLATION)
        ),
        extendedSlots = listOf(
            slot(MuscleFocus.BACK, SlotRole.ISOLATION),
            slot(MuscleFocus.BICEPS, SlotRole.ISOLATION),
            slot(MuscleFocus.SHOULDERS, SlotRole.ISOLATION),
            slot(MuscleFocus.CORE, SlotRole.ISOLATION)
        )
    )

    private fun legsDay(dayNumber: Int, titleKey: RoutineDayTitleKey) = lowerDay(dayNumber, titleKey)
}

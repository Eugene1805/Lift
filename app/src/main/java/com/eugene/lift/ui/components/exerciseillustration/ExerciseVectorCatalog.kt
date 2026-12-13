package com.eugene.lift.ui.components.exerciseillustration

import com.eugene.lift.ui.components.exerciseillustration.rigs.benchPressIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.bicepAndForearmIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.cardioAndConditioningIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.chestFlyAndPulloverIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.coreAndCalisthenicsIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.freeWeightRowIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.hingeAndGluteIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.legIsolationIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.legPressIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.overheadPressIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.pullUpAndPulldownIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.seatedMachineRowIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.shoulderAndNeckIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.splitSquatAndBoxIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.standingSquatIllustrations
import com.eugene.lift.ui.components.exerciseillustration.rigs.tricepAndDipIllustrations

/**
 * Registry of all minimalist animated vector exercise illustrations (`151` keys across 10
 * standalone hero rigs and 16 parameterized biomechanical rig families).
 *
 * Every key in [ExerciseImageMapper.allMappedSeedKeys] resolves to an entry here so seeded
 * exercises render smoothly in both animated detail cards and static thumbnails.
 */
object ExerciseVectorCatalog {

    private val registeredIllustrations: List<ExerciseVectorIllustration> = listOf(
        PendulumSquatIllustration,
        MachineLateralRaiseIllustration,
        InclineChestPressMachineIllustration,
        RopeTricepExtensionIllustration,
        LungesIllustration,
        ConcentrationCurlIllustration,
        ShrugsIllustration,
        DeclineChestPressMachineIllustration,
        SeatedCalfRaiseIllustration,
        GoodMorningIllustration
    ) + benchPressIllustrations +
        overheadPressIllustrations +
        chestFlyAndPulloverIllustrations +
        standingSquatIllustrations +
        legPressIllustrations +
        splitSquatAndBoxIllustrations +
        hingeAndGluteIllustrations +
        legIsolationIllustrations +
        pullUpAndPulldownIllustrations +
        freeWeightRowIllustrations +
        seatedMachineRowIllustrations +
        shoulderAndNeckIllustrations +
        bicepAndForearmIllustrations +
        tricepAndDipIllustrations +
        coreAndCalisthenicsIllustrations +
        cardioAndConditioningIllustrations

    private val illustrations: Map<String, ExerciseVectorIllustration> =
        registeredIllustrations.associateBy { it.key }

    fun get(imagePath: String?): ExerciseVectorIllustration? {
        if (imagePath.isNullOrBlank()) return null
        return illustrations[imagePath]
    }

    fun hasVector(imagePath: String?): Boolean = get(imagePath) != null

    internal fun allIllustrations(): List<ExerciseVectorIllustration> = registeredIllustrations
}

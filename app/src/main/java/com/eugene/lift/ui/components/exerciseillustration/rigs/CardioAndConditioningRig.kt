package com.eugene.lift.ui.components.exerciseillustration.rigs

import com.eugene.lift.ui.components.exerciseillustration.toOffset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVectorIllustration
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVectorPalette
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVisualMode
import com.eugene.lift.ui.components.exerciseillustration.Point2D
import com.eugene.lift.ui.components.exerciseillustration.SideLegMuscleHighlight
import com.eugene.lift.ui.components.exerciseillustration.ThumbnailBounds
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideArm
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideLeg
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideTorsoAndHead
import com.eugene.lift.ui.components.exerciseillustration.drawDumbbell
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawPivotHub
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.rotateAround
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk
import kotlin.math.cos
import kotlin.math.sin

private enum class ConditioningMode {
    TREADMILL,
    STATIONARY_BIKE,
    ELLIPTICAL,
    STAIR_CLIMBER,
    ROWING_MACHINE,
    FARMERS_CARRY,
    BURPEE,
    MOUNTAIN_CLIMBER
}

private data class CardioConditioningSpec(
    override val key: String,
    private val condMode: ConditioningMode
) : ExerciseVectorIllustration {
    override val thumbnailProgress: Float = 0.25f
    override val cycleDurationMs: Int = if (condMode == ConditioningMode.BURPEE) 3400 else 2000

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        cycleFraction.coerceIn(0f, 1f)

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val phaseRad = clamped * (2f * Math.PI.toFloat())
        when (condMode) {
            ConditioningMode.TREADMILL -> drawTreadmill(phaseRad, palette, mode)
            ConditioningMode.STATIONARY_BIKE -> drawStationaryBike(phaseRad, palette, mode)
            ConditioningMode.ELLIPTICAL -> drawElliptical(phaseRad, palette, mode)
            ConditioningMode.STAIR_CLIMBER -> drawStairClimber(phaseRad, palette, mode)
            ConditioningMode.ROWING_MACHINE -> drawRowingMachine(clamped, palette, mode)
            ConditioningMode.FARMERS_CARRY -> drawFarmersCarry(phaseRad, palette, mode)
            ConditioningMode.BURPEE -> drawBurpee(clamped, palette, mode)
            ConditioningMode.MOUNTAIN_CLIMBER -> drawMountainClimber(phaseRad, palette, mode)
        }
    }

    private fun DrawScope.drawTreadmill(phase: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val hip = Point2D(152f, 88f + sin(phase * 2f) * 2f)
        val shoulder = Point2D(158f, 52f + sin(phase * 2f) * 2f)
        val head = Point2D(161f, 39f + sin(phase * 2f) * 2f)

        val frontAnkle = Point2D(152f + sin(phase) * 18f, 140f - maxOf(0f, cos(phase)) * 10f)
        val backAnkle = Point2D(152f - sin(phase) * 18f, 140f - maxOf(0f, -cos(phase)) * 10f)
        val frontKnee = solveTwoBoneIk(hip, frontAnkle, 30f, 29f, bendSign = 1f)
        val backKnee = solveTwoBoneIk(hip, backAnkle, 30f, 29f, bendSign = 1f)
        val hand = Point2D(shoulder.x + sin(phase) * 10f, shoulder.y + 24f)
        val elbow = Point2D(shoulder.x - 4f, shoulder.y + 18f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 240f, 20f, 162f), mode = mode, palette = palette) {
            drawLine(palette.machinePad, Offset(114f, 148f), Offset(202f, 146f), strokeWidth = 6.2f, cap = StrokeCap.Round)
            drawLine(palette.machineFrame, Offset(196f, 74f), Offset(202f, 148f), strokeWidth = 4.4f, cap = StrokeCap.Round)
            drawLine(palette.machineFrameAccent, Offset(182f, 74f), Offset(200f, 72f), strokeWidth = 4.2f, cap = StrokeCap.Round)
            drawAnatomicalSideLeg(hip, backKnee, backAnkle, backAnkle, Point2D(backAnkle.x + 8f, backAnkle.y + 4f), true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(
                hip, frontKnee, frontAnkle, Point2D(frontAnkle.x - 3f, frontAnkle.y + 5f), Point2D(frontAnkle.x + 9f, frontAnkle.y + 5f),
                true, false, palette, muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE, muscleActivation = 0.85f
            )
            drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
        }
    }

    private fun DrawScope.drawStationaryBike(phase: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val hip = Point2D(138f, 94f)
        val shoulder = Point2D(156f, 64f)
        val head = Point2D(161f, 52f)
        val crank = Point2D(160f, 134f)
        val nearAnkle = Point2D(crank.x + cos(phase) * 11f, crank.y + sin(phase) * 11f)
        val farAnkle = Point2D(crank.x - cos(phase) * 11f, crank.y - sin(phase) * 11f)
        val nearKnee = solveTwoBoneIk(hip, nearAnkle, 30f, 28f, bendSign = 1f)
        val farKnee = solveTwoBoneIk(hip, farAnkle, 30f, 28f, bendSign = 1f)
        val hand = Point2D(182f, 72f)
        val elbow = solveTwoBoneIk(shoulder, hand, 17f, 16f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 236f, 28f, 162f), mode = mode, palette = palette) {
            drawLine(palette.machineFrame, Offset(114f, 154f), Offset(202f, 154f), strokeWidth = 5.0f, cap = StrokeCap.Round)
            drawLine(palette.machineFrame, Offset(138f, 98f), Offset(160f, 154f), strokeWidth = 4.4f, cap = StrokeCap.Round)
            drawLine(palette.machineFrame, Offset(174f, 74f), Offset(160f, 134f), strokeWidth = 4.4f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(130f, 98f), Offset(146f, 98f), strokeWidth = 5.6f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(174f, 72f), Offset(186f, 72f), strokeWidth = 4.4f, cap = StrokeCap.Round)
            drawAnatomicalSideLeg(hip, farKnee, farAnkle, farAnkle, Point2D(farAnkle.x + 8f, farAnkle.y), true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(
                hip, nearKnee, nearAnkle, Point2D(nearAnkle.x - 3f, nearAnkle.y + 4f), Point2D(nearAnkle.x + 8f, nearAnkle.y + 4f),
                true, false, palette, muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE, muscleActivation = 0.85f
            )
            drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
            drawPivotHub(crank, palette, outerRadius = 5.0f, innerRadius = 2.4f)
        }
    }

    private fun DrawScope.drawElliptical(phase: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val hip = Point2D(150f, 88f + sin(phase * 2f) * 2f)
        val shoulder = Point2D(154f, 52f + sin(phase * 2f) * 2f)
        val head = Point2D(157f, 39f + sin(phase * 2f) * 2f)
        val nearAnkle = Point2D(154f + cos(phase) * 14f, 132f + sin(phase) * 6f)
        val farAnkle = Point2D(154f - cos(phase) * 14f, 132f - sin(phase) * 6f)
        val nearKnee = solveTwoBoneIk(hip, nearAnkle, 30f, 28f, bendSign = 1f)
        val farKnee = solveTwoBoneIk(hip, farAnkle, 30f, 28f, bendSign = 1f)
        val hand = Point2D(176f - cos(phase) * 10f, 64f)
        val elbow = solveTwoBoneIk(shoulder, hand, 17f, 16f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 236f, 20f, 162f), mode = mode, palette = palette) {
            drawLine(palette.machineFrame, Offset(112f, 154f), Offset(204f, 154f), strokeWidth = 5.0f, cap = StrokeCap.Round)
            drawLine(palette.machineFrame, Offset(188f, 56f), Offset(188f, 154f), strokeWidth = 4.4f, cap = StrokeCap.Round)
            drawLine(palette.machineFrameAccent, hand.toOffset(), Offset(182f, 128f), strokeWidth = 3.2f, cap = StrokeCap.Round)
            drawAnatomicalSideLeg(hip, farKnee, farAnkle, farAnkle, Point2D(farAnkle.x + 8f, farAnkle.y), true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(
                hip, nearKnee, nearAnkle, nearAnkle, Point2D(nearAnkle.x + 8f, nearAnkle.y + 4f),
                true, false, palette, muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE, muscleActivation = 0.85f
            )
            drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
        }
    }

    private fun DrawScope.drawStairClimber(phase: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val hip = Point2D(146f, 84f + sin(phase * 2f) * 3f)
        val shoulder = Point2D(154f, 50f + sin(phase * 2f) * 3f)
        val head = Point2D(157f, 38f + sin(phase * 2f) * 3f)
        val stepA = Point2D(164f, 126f + sin(phase) * 10f)
        val stepB = Point2D(152f, 126f - sin(phase) * 10f)
        val kneeA = solveTwoBoneIk(hip, stepA, 30f, 28f, bendSign = 1f)
        val kneeB = solveTwoBoneIk(hip, stepB, 30f, 28f, bendSign = 1f)
        val hand = Point2D(180f, 68f)
        val elbow = solveTwoBoneIk(shoulder, hand, 17f, 16f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 236f, 20f, 162f), mode = mode, palette = palette) {
            drawLine(palette.machineFrame, Offset(122f, 154f), Offset(198f, 154f), strokeWidth = 5.0f, cap = StrokeCap.Round)
            drawLine(palette.machineFrame, Offset(186f, 62f), Offset(196f, 154f), strokeWidth = 4.4f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(stepA.x - 6f, stepA.y + 4f), Offset(stepA.x + 10f, stepA.y + 4f), strokeWidth = 5.2f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(stepB.x - 6f, stepB.y + 4f), Offset(stepB.x + 10f, stepB.y + 4f), strokeWidth = 5.2f, cap = StrokeCap.Round)
            drawAnatomicalSideLeg(hip, kneeB, stepB, stepB, Point2D(stepB.x + 8f, stepB.y + 3f), true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(
                hip, kneeA, stepA, stepA, Point2D(stepA.x + 8f, stepA.y + 3f),
                true, false, palette, muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE, muscleActivation = 0.88f
            )
            drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
        }
    }

    private fun DrawScope.drawRowingMachine(clamped: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val drive = (1f - cos(clamped * Math.PI.toFloat() * 2f)) * 0.5f
        val hip = Point2D(lerp(158f, 122f, drive), 126f)
        val shoulder = rotateAround(Point2D(hip.x + 34f, hip.y), hip, Math.toRadians(lerp(-74f, -110f, drive).toDouble()).toFloat())
        val head = Point2D(shoulder.x + 2f, shoulder.y - 12f)
        val ankle = Point2D(190f, 134f)
        val knee = solveTwoBoneIk(hip, ankle, 30f, 28f, bendSign = 1f)
        val hand = Point2D(lerp(184f, shoulder.x + 16f, drive), shoulder.y + 18f)
        val elbow = solveTwoBoneIk(shoulder, hand, 20f, 18f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(72f, 240f, 34f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(106f, 134f), Point2D(196f, 134f), floorY = 158f, palette = palette)
            drawLine(palette.machineFrame, Offset(196f, 108f), Offset(196f, 154f), strokeWidth = 4.6f, cap = StrokeCap.Round)
            drawLine(palette.machineFrameAccent, Offset(196f, 114f), hand.toOffset(), strokeWidth = 1.8f)
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, ankle, Point2D(194f, 128f), elbow, hand,
                true, palette, legHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE, activation = drive
            )
            drawStickmanGlowLine(
                Point2D(hip.x - 2f, hip.y - 8f),
                Point2D(shoulder.x - 2f, shoulder.y + 8f),
                width = 4.2f, color = palette.secondaryMuscle, activation = drive
            )
        }
    }

    private fun DrawScope.drawFarmersCarry(phase: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val hip = Point2D(156f, 94f)
        val shoulder = Point2D(158f, 56f)
        val head = Point2D(160f, 43f)
        val frontAnkle = Point2D(156f + sin(phase) * 14f, 148f)
        val backAnkle = Point2D(156f - sin(phase) * 14f, 148f)
        val frontKnee = solveTwoBoneIk(hip, frontAnkle, 30f, 28f, bendSign = 1f)
        val backKnee = solveTwoBoneIk(hip, backAnkle, 30f, 28f, bendSign = 1f)
        val hand = Point2D(shoulder.x + 2f, shoulder.y + 42f)
        val elbow = Point2D(shoulder.x + 1f, shoulder.y + 21f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(90f, 230f, 20f, 162f), mode = mode, palette = palette) {
            drawAnatomicalSideLeg(hip, backKnee, backAnkle, backAnkle, Point2D(backAnkle.x + 8f, backAnkle.y + 5f), true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(
                hip, frontKnee, frontAnkle, Point2D(frontAnkle.x - 3f, frontAnkle.y + 6f), Point2D(frontAnkle.x + 9f, frontAnkle.y + 6f),
                true, false, palette
            )
            drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
            drawDumbbell(hand, angleRad = 0f, palette = palette, halfSpan = 8.5f)
            drawStickmanGlowLine(Point2D(elbow.x, elbow.y + 2f), Point2D(hand.x, hand.y - 2f), 3.8f, palette.primaryMuscle, 0.85f)
        }
    }

    private fun DrawScope.drawBurpee(clamped: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val isPlankPhase = clamped in 0.25f..0.75f
        val fold = if (isPlankPhase) 1f else sin(clamped * Math.PI.toFloat() * 2f).coerceIn(0f, 1f)
        val ankle = Point2D(lerp(156f, 88f, fold), 150f)
        val hip = Point2D(lerp(154f, 144f, fold), lerp(92f, 130f, fold))
        val shoulder = Point2D(lerp(156f, 184f, fold), lerp(56f, 122f, fold) - if (!isPlankPhase && clamped < 0.2f) (1f - clamped * 5f) * 14f else 0f)
        val head = Point2D(shoulder.x + lerp(2f, 12f, fold), shoulder.y - lerp(13f, 4f, fold))
        val knee = solveTwoBoneIk(hip, ankle, 30f, 28f, bendSign = 1f)
        val hand = Point2D(shoulder.x + lerp(4f, 4f, fold), lerp(shoulder.y - 22f, 150f, fold))
        val elbow = Point2D(lerp(shoulder.x, hand.x, 0.5f), lerp(shoulder.y, hand.y, 0.5f))

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(70f, 238f, 20f, 162f), mode = mode, palette = palette) {
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, ankle, Point2D(ankle.x + 8f, ankle.y + 5f),
                elbow, hand, true, palette,
                legHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE,
                activation = 0.85f
            )
            drawStickmanGlowLine(Point2D(hip.x, hip.y), Point2D(shoulder.x, shoulder.y), 4.2f, palette.secondaryMuscle, 0.8f)
        }
    }

    private fun DrawScope.drawMountainClimber(phase: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val drive = (sin(phase) + 1f) * 0.5f
        val hip = Point2D(138f, 120f)
        val shoulder = Point2D(184f, 114f)
        val head = Point2D(196f, 110f)
        val nearAnkle = Point2D(lerp(84f, 146f, drive), lerp(150f, 146f, drive))
        val farAnkle = Point2D(lerp(146f, 84f, drive), lerp(146f, 150f, drive))
        val nearKnee = solveTwoBoneIk(hip, nearAnkle, 30f, 28f, bendSign = 1f)
        val farKnee = solveTwoBoneIk(hip, farAnkle, 30f, 28f, bendSign = 1f)
        val hand = Point2D(186f, 150f)
        val elbow = Point2D(186f, 132f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(70f, 238f, 70f, 162f), mode = mode, palette = palette) {
            drawAnatomicalSideLeg(hip, farKnee, farAnkle, farAnkle, Point2D(farAnkle.x + 6f, farAnkle.y + 4f), true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(
                hip, nearKnee, nearAnkle, nearAnkle, Point2D(nearAnkle.x + 6f, nearAnkle.y + 4f),
                true, false, palette, muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE, muscleActivation = 0.85f
            )
            drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
            drawStickmanGlowLine(Point2D(144f, 120f), Point2D(172f, 116f), 4.2f, palette.primaryMuscle, 0.85f)
        }
    }
}

internal val cardioAndConditioningIllustrations: List<ExerciseVectorIllustration> = listOf(
    CardioConditioningSpec("treadmill", ConditioningMode.TREADMILL),
    CardioConditioningSpec("stationary_bike", ConditioningMode.STATIONARY_BIKE),
    CardioConditioningSpec("elliptical", ConditioningMode.ELLIPTICAL),
    CardioConditioningSpec("stair_climber", ConditioningMode.STAIR_CLIMBER),
    CardioConditioningSpec("rowing_machine", ConditioningMode.ROWING_MACHINE),
    CardioConditioningSpec("farmers_carry", ConditioningMode.FARMERS_CARRY),
    CardioConditioningSpec("burpee", ConditioningMode.BURPEE),
    CardioConditioningSpec("mountain_climber", ConditioningMode.MOUNTAIN_CLIMBER)
)

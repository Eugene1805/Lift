package com.eugene.lift.ui.components.exerciseillustration.rigs

import com.eugene.lift.ui.components.exerciseillustration.toOffset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVectorIllustration
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVectorPalette
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVisualMode
import com.eugene.lift.ui.components.exerciseillustration.Point2D
import com.eugene.lift.ui.components.exerciseillustration.STICKMAN_THIGH_STROKE
import com.eugene.lift.ui.components.exerciseillustration.SideLegMuscleHighlight
import com.eugene.lift.ui.components.exerciseillustration.ThumbnailBounds
import com.eugene.lift.ui.components.exerciseillustration.concentricFirstRepTempo
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalFrontLegs
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalFrontUpperBody
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideArm
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideLeg
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideTorsoAndHead
import com.eugene.lift.ui.components.exerciseillustration.drawDashedMotionArc
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawPivotHub
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.rotateAround
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.FrontUpperBodyMuscleOverlay

private enum class LegIsoMode {
    LEG_EXTENSION,
    PRONE_LEG_CURL,
    SEATED_LEG_CURL,
    SINGLE_LEG_CURL,
    HIP_ADDUCTION,
    HIP_ABDUCTION,
    STANDING_CALF_RAISE
}

private data class LegIsolationSpec(
    override val key: String,
    private val isoMode: LegIsoMode
) : ExerciseVectorIllustration {
    override val thumbnailProgress: Float = 0.80f
    override val cycleDurationMs: Int = 3400

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        concentricFirstRepTempo(cycleFraction)

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val activation = smoothStep(clamped)
        when (isoMode) {
            LegIsoMode.LEG_EXTENSION -> drawLegExtension(clamped, activation, palette, mode)
            LegIsoMode.PRONE_LEG_CURL,
            LegIsoMode.SINGLE_LEG_CURL -> drawProneCurl(clamped, activation, palette, mode)
            LegIsoMode.SEATED_LEG_CURL -> drawSeatedCurl(clamped, activation, palette, mode)
            LegIsoMode.HIP_ADDUCTION,
            LegIsoMode.HIP_ABDUCTION -> drawAdductionAbduction(clamped, activation, palette, mode)
            LegIsoMode.STANDING_CALF_RAISE -> drawStandingCalfRaise(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawLegExtension(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(130f, 108f)
        val shoulder = Point2D(122f, 70f)
        val head = Point2D(124f, 54f)
        val knee = Point2D(168f, 108f)
        val ankle = rotateAround(Point2D(168f, 146f), knee, Math.toRadians((-84f * clamped).toDouble()).toFloat())
        val pad = Point2D(lerp(knee.x, ankle.x, 0.82f), lerp(knee.y, ankle.y, 0.82f))

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 240f, 36f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(120f, 112f), Point2D(164f, 112f), Point2D(124f, 110f), Point2D(116f, 68f), 158f, palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(knee, radius = 38f, startAngleDeg = 6f, sweepAngleDeg = 84f, palette = palette)
            }
            drawAnatomicalSideLeg(hip, knee, Point2D(168f, 146f), Point2D(168f, 146f), Point2D(176f, 146f), true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(hip, knee, ankle, ankle, Point2D(ankle.x + 8f, ankle.y - 4f), true, false, palette, muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE, muscleActivation = activation)
            drawAnatomicalSideArm(shoulder, Point2D(128f, 94f), Point2D(138f, 108f), true, false, palette)
            drawLine(palette.machineFrameAccent, knee.toOffset(), pad.toOffset(), strokeWidth = 3.6f, cap = StrokeCap.Round)
            drawCircle(color = palette.machinePad, radius = 4.6f, center = pad.toOffset())
            drawPivotHub(knee, palette, outerRadius = 4.6f, innerRadius = 2.2f)
        }
    }

    private fun DrawScope.drawProneCurl(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(142f, 110f)
        val shoulder = Point2D(104f, 106f)
        val head = Point2D(92f, 102f)
        val knee = Point2D(180f, 114f)
        val ankle = rotateAround(Point2D(216f, 114f), knee, Math.toRadians((-110f * clamped).toDouble()).toFloat())
        val roller = Point2D(lerp(knee.x, ankle.x, 0.80f), lerp(knee.y, ankle.y, 0.80f))

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(68f, 244f, 54f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(98f, 114f), Point2D(176f, 116f), floorY = 158f, palette = palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(knee, radius = 36f, startAngleDeg = -110f, sweepAngleDeg = 110f, palette = palette)
            }
            if (isoMode == LegIsoMode.SINGLE_LEG_CURL) {
                drawAnatomicalSideLeg(hip, knee, Point2D(216f, 114f), Point2D(216f, 114f), Point2D(216f, 122f), true, true, palette)
            }
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(hip, knee, ankle, ankle, Point2D(ankle.x + 2f, ankle.y + 8f), true, false, palette, muscleHighlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE, muscleActivation = activation)
            drawAnatomicalSideArm(shoulder, Point2D(100f, 122f), Point2D(108f, 130f), true, false, palette)
            drawLine(palette.machineFrameAccent, knee.toOffset(), roller.toOffset(), strokeWidth = 3.6f, cap = StrokeCap.Round)
            drawCircle(color = palette.machinePad, radius = 4.6f, center = roller.toOffset())
            drawPivotHub(knee, palette, outerRadius = 4.6f, innerRadius = 2.2f)
        }
    }

    private fun DrawScope.drawSeatedCurl(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(130f, 108f)
        val shoulder = Point2D(124f, 70f)
        val head = Point2D(126f, 54f)
        val knee = Point2D(168f, 108f)
        val ankle = rotateAround(Point2D(204f, 108f), knee, Math.toRadians((86f * clamped).toDouble()).toFloat())
        val roller = Point2D(lerp(knee.x, ankle.x, 0.80f), lerp(knee.y, ankle.y, 0.80f))

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 240f, 36f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(120f, 112f), Point2D(164f, 112f), Point2D(124f, 110f), Point2D(118f, 68f), 158f, palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(knee, radius = 36f, startAngleDeg = 0f, sweepAngleDeg = 86f, palette = palette)
            }
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(hip, knee, ankle, ankle, Point2D(ankle.x + 8f, ankle.y), true, false, palette, muscleHighlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE, muscleActivation = activation)
            drawAnatomicalSideArm(shoulder, Point2D(132f, 94f), Point2D(150f, 102f), true, false, palette)
            drawCircle(color = palette.machinePad, radius = 4.5f, center = Offset(knee.x - 4f, knee.y - 6f))
            drawLine(palette.machineFrameAccent, knee.toOffset(), roller.toOffset(), strokeWidth = 3.6f, cap = StrokeCap.Round)
            drawCircle(color = palette.machinePad, radius = 4.6f, center = roller.toOffset())
            drawPivotHub(knee, palette, outerRadius = 4.6f, innerRadius = 2.2f)
        }
    }

    private fun DrawScope.drawAdductionAbduction(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val isAdduction = isoMode == LegIsoMode.HIP_ADDUCTION
        val spread = if (isAdduction) lerp(20f, 5f, clamped) else lerp(6f, 22f, clamped)
        val hipLeft = Point2D(154f, 102f)
        val hipRight = Point2D(166f, 102f)
        val kneeLeft = Point2D(156f - spread, 116f)
        val kneeRight = Point2D(164f + spread, 116f)
        val ankleLeft = Point2D(kneeLeft.x - 1f, 150f)
        val ankleRight = Point2D(kneeRight.x + 1f, 150f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(96f, 224f, 26f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(140f, 102f), Point2D(180f, 102f), Point2D(152f, 56f), Point2D(168f, 102f), 158f, palette)
            drawAnatomicalFrontLegs(Point2D(160f, 102f), hipLeft, hipRight, kneeLeft, kneeRight, ankleLeft, ankleRight, isSeated = true, palette = palette)
            // Target glow inside (adductors) or outside (abductors / glutes) the thighs
            val bias = if (isAdduction) 1f else -1f
            drawStickmanGlowLine(
                Point2D(hipLeft.x, hipLeft.y + 3f),
                Point2D(kneeLeft.x + bias * 2f, kneeLeft.y),
                width = STICKMAN_THIGH_STROKE * 0.55f,
                color = palette.primaryMuscle,
                activation = activation
            )
            drawStickmanGlowLine(
                Point2D(hipRight.x, hipRight.y + 3f),
                Point2D(kneeRight.x - bias * 2f, kneeRight.y),
                width = STICKMAN_THIGH_STROKE * 0.55f,
                color = palette.primaryMuscle,
                activation = activation
            )
            drawAnatomicalFrontUpperBody(
                centerX = 160f,
                headCenter = Point2D(160f, 47f),
                leftShoulder = Point2D(146f, 62f),
                rightShoulder = Point2D(174f, 62f),
                leftElbow = Point2D(140f, 82f),
                rightElbow = Point2D(180f, 82f),
                leftHand = Point2D(138f, 102f),
                rightHand = Point2D(182f, 102f),
                pelvisY = 100f,
                trapPeakY = 58f,
                palette = palette,
                muscleOverlay = FrontUpperBodyMuscleOverlay.UPPER_TRAPS,
                muscleActivation = 0f
            )
        }
    }

    private fun DrawScope.drawStandingCalfRaise(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val rise = 10f * clamped
        val hip = Point2D(154f, 92f - rise)
        val shoulder = Point2D(154f, 54f - rise)
        val head = Point2D(155f, 41f - rise)
        val knee = Point2D(156f, 122f - rise)
        val ankle = Point2D(158f, 146f - rise)
        val toe = Point2D(172f, 148f)
        val heel = Point2D(152f, 152f - rise * 1.1f)
        val hand = Point2D(162f, 62f - rise)
        val elbow = Point2D(150f, 70f - rise)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(88f, 232f, 22f, 162f), mode = mode, palette = palette) {
            drawLine(palette.machineFrame, Offset(124f, 36f), Offset(124f, 154f), strokeWidth = 4.6f, cap = StrokeCap.Round)
            drawLine(palette.machineFrameAccent, Offset(124f, 50f), Offset(shoulder.x, shoulder.y), strokeWidth = 4.0f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(shoulder.x - 6f, shoulder.y - 4f), Offset(shoulder.x + 8f, shoulder.y - 4f), strokeWidth = 6.2f, cap = StrokeCap.Round)
            // Toe block
            drawLine(palette.machinePad, Offset(162f, 151f), Offset(178f, 151f), strokeWidth = 6.0f, cap = StrokeCap.Round)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(144f, 62f), Point2D(144f, 46f), palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                facingRight = true,
                palette = palette,
                legHighlight = SideLegMuscleHighlight.CALVES,
                activation = activation
            )
        }
    }
}

internal val legIsolationIllustrations: List<ExerciseVectorIllustration> = listOf(
    LegIsolationSpec("leg_extension", LegIsoMode.LEG_EXTENSION),
    LegIsolationSpec("leg_curl", LegIsoMode.PRONE_LEG_CURL),
    LegIsolationSpec("seated_leg_curl", LegIsoMode.SEATED_LEG_CURL),
    LegIsolationSpec("single_leg_curl", LegIsoMode.SINGLE_LEG_CURL),
    LegIsolationSpec("adductors", LegIsoMode.HIP_ADDUCTION),
    LegIsolationSpec("abductors", LegIsoMode.HIP_ABDUCTION),
    LegIsolationSpec("machine_standing_calf_raises", LegIsoMode.STANDING_CALF_RAISE)
)

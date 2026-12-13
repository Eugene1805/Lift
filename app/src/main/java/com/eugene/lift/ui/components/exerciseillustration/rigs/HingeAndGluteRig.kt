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
import com.eugene.lift.ui.components.exerciseillustration.concentricFirstRepTempo
import com.eugene.lift.ui.components.exerciseillustration.defaultRepTempo
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideArm
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideLeg
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideTorsoAndHead
import com.eugene.lift.ui.components.exerciseillustration.drawBarbell
import com.eugene.lift.ui.components.exerciseillustration.drawCableTower
import com.eugene.lift.ui.components.exerciseillustration.drawDashedMotionArc
import com.eugene.lift.ui.components.exerciseillustration.drawDumbbell
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawSmithFrame
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.rotateAround
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk

private enum class HingeStyle {
    CONVENTIONAL_DEADLIFT,
    ROMANIAN_DEADLIFT,
    SUMO_DEADLIFT,
    RACK_PULL,
    SMITH_RDL,
    SINGLE_LEG_RDL,
    POWER_CLEAN,
    HIP_THRUST,
    SMITH_HIP_THRUST,
    GLUTE_BRIDGE,
    HYPEREXTENSION,
    GLUTE_KICKBACK
}

private data class HingeGluteSpec(
    override val key: String,
    private val style: HingeStyle
) : ExerciseVectorIllustration {
    override val thumbnailProgress: Float = 0.72f
    override val cycleDurationMs: Int = 3800

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        when (style) {
            HingeStyle.CONVENTIONAL_DEADLIFT,
            HingeStyle.SUMO_DEADLIFT,
            HingeStyle.RACK_PULL,
            HingeStyle.POWER_CLEAN,
            HingeStyle.HIP_THRUST,
            HingeStyle.SMITH_HIP_THRUST,
            HingeStyle.GLUTE_BRIDGE,
            HingeStyle.GLUTE_KICKBACK -> concentricFirstRepTempo(cycleFraction)
            else -> defaultRepTempo(cycleFraction)
        }

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val activation = smoothStep(clamped)
        when (style) {
            HingeStyle.HIP_THRUST,
            HingeStyle.SMITH_HIP_THRUST,
            HingeStyle.GLUTE_BRIDGE -> drawBridgeOrThrust(clamped, activation, palette, mode)
            HingeStyle.HYPEREXTENSION -> drawHyperextension(clamped, activation, palette, mode)
            HingeStyle.GLUTE_KICKBACK -> drawKickback(clamped, activation, palette, mode)
            else -> drawPullOrHinge(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawPullOrHinge(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        // Pulls start bent (progress 0) and stand to lockout (progress 1); RDLs reverse that feel cleanly.
        val isBottomUp = style == HingeStyle.CONVENTIONAL_DEADLIFT ||
            style == HingeStyle.SUMO_DEADLIFT ||
            style == HingeStyle.RACK_PULL ||
            style == HingeStyle.POWER_CLEAN
        val hingeFraction = if (isBottomUp) 1f - clamped else clamped

        val ankle = Point2D(162f, 150f)
        val heel = Point2D(158f, 157f)
        val toe = Point2D(174f, 157f)
        val hip = Point2D(lerp(156f, 134f, hingeFraction), lerp(92f, 102f, hingeFraction))
        val spineDeg = lerp(-84f, -22f, hingeFraction)
        val spineRad = Math.toRadians(spineDeg.toDouble()).toFloat()
        val shoulder = Point2D(hip.x + kotlin.math.cos(spineRad) * 38f, hip.y + kotlin.math.sin(spineRad) * 38f)
        val head = Point2D(shoulder.x + kotlin.math.cos(spineRad) * 12f, shoulder.y + kotlin.math.sin(spineRad) * 12f)
        val kneeBendSign = if (style == HingeStyle.CONVENTIONAL_DEADLIFT || style == HingeStyle.SUMO_DEADLIFT || style == HingeStyle.POWER_CLEAN) 1f else 1f
        val knee = solveTwoBoneIk(hip, ankle, 32f, 31f, bendSign = kneeBendSign)

        val barY = when (style) {
            HingeStyle.CONVENTIONAL_DEADLIFT,
            HingeStyle.SUMO_DEADLIFT -> lerp(142f, 96f, clamped)
            HingeStyle.RACK_PULL -> lerp(120f, 96f, clamped)
            HingeStyle.POWER_CLEAN -> lerp(142f, 58f, clamped)
            else -> lerp(96f, 134f, hingeFraction)
        }
        val hand = when (style) {
            HingeStyle.POWER_CLEAN -> Point2D(lerp(174f, shoulder.x + 8f, clamped), barY)
            else -> Point2D(shoulder.x + 6f, barY)
        }
        val elbow = when (style) {
            HingeStyle.POWER_CLEAN -> Point2D(lerp(shoulder.x + 3f, shoulder.x + 18f, clamped), lerp(shoulder.y + 18f, shoulder.y + 4f, clamped))
            else -> Point2D(lerp(shoulder.x, hand.x, 0.5f), lerp(shoulder.y, hand.y, 0.5f))
        }

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(82f, 236f, 22f, 162f), mode = mode, palette = palette) {
            if (style == HingeStyle.SMITH_RDL) {
                drawSmithFrame(railX = hand.x, topY = 26f, bottomY = 156f, palette = palette)
            }
            if (style == HingeStyle.RACK_PULL) {
                drawLine(palette.machineFrame, Offset(174f, 122f), Offset(174f, 156f), strokeWidth = 4.2f, cap = StrokeCap.Round)
                drawLine(palette.machinePad, Offset(164f, 122f), Offset(180f, 122f), strokeWidth = 4.0f, cap = StrokeCap.Round)
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(hand.x, 140f), Point2D(hand.x, 96f), palette)
            }

            if (style == HingeStyle.SINGLE_LEG_RDL) {
                val rearAnkle = Point2D(hip.x - lerp(6f, 44f, hingeFraction), hip.y + lerp(54f, 12f, hingeFraction))
                val rearKnee = Point2D(lerp(hip.x, rearAnkle.x, 0.5f), lerp(hip.y, rearAnkle.y, 0.5f))
                drawAnatomicalSideLeg(hip, rearKnee, rearAnkle, rearAnkle, rearAnkle, true, true, palette)
                drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette, lowerBackAccent = activation * 0.7f)
                drawAnatomicalSideLeg(hip, knee, ankle, heel, toe, true, false, palette, muscleHighlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE, muscleActivation = activation)
                drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
                drawDumbbell(hand, angleRad = 0f, palette = palette, halfSpan = 7.0f)
            } else {
                drawSideStickmanBody(
                    hip = hip, shoulder = shoulder, head = head,
                    knee = knee, ankle = ankle, heel = heel, toe = toe,
                    elbow = elbow, hand = hand,
                    facingRight = true,
                    palette = palette,
                    legHighlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE,
                    lowerBackAccent = activation * 0.75f,
                    activation = activation
                )
                drawBarbell(hand, plateRadius = 13.0f, palette = palette)
            }
        }
    }

    private fun DrawScope.drawBridgeOrThrust(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hasBench = style != HingeStyle.GLUTE_BRIDGE
        val knee = Point2D(176f, 114f)
        val ankle = Point2D(184f, 150f)
        val heel = Point2D(181f, 157f)
        val toe = Point2D(196f, 157f)

        val shoulder = if (hasBench) Point2D(114f, 114f) else Point2D(106f, 150f)
        val head = Point2D(shoulder.x - 12f, shoulder.y - 2f)
        val hip = Point2D(lerp(144f, 146f, clamped), lerp(142f, 114f, clamped))
        val barAnchor = hip
        val hand = Point2D(hip.x + 2f, hip.y - 3f)
        val elbow = solveTwoBoneIk(shoulder, hand, 18f, 17f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(68f, 236f, 52f, 162f), mode = mode, palette = palette) {
            if (hasBench) {
                drawFlatOrAngledBench(Point2D(84f, 118f), Point2D(120f, 118f), floorY = 158f, palette = palette)
            }
            if (style == HingeStyle.SMITH_HIP_THRUST) {
                drawSmithFrame(railX = hip.x, topY = 46f, bottomY = 156f, palette = palette)
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(145f, 142f), Point2D(145f, 114f), palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                facingRight = true,
                palette = palette,
                legHighlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE,
                activation = activation
            )
            if (style != HingeStyle.GLUTE_BRIDGE) {
                drawBarbell(barAnchor, plateRadius = 12.5f, palette = palette)
            }
        }
    }

    private fun DrawScope.drawHyperextension(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val ankle = Point2D(116f, 134f)
        val knee = Point2D(138f, 110f)
        val hip = Point2D(158f, 92f)
        val spineAngle = lerp(52f, -12f, clamped)
        val spineRad = Math.toRadians(spineAngle.toDouble()).toFloat()
        val shoulder = Point2D(hip.x + kotlin.math.cos(spineRad) * 36f, hip.y + kotlin.math.sin(spineRad) * 36f)
        val head = Point2D(shoulder.x + kotlin.math.cos(spineRad) * 12f, shoulder.y + kotlin.math.sin(spineRad) * 12f)
        val hand = Point2D(shoulder.x + 8f, shoulder.y + 10f)
        val elbow = Point2D(shoulder.x - 4f, shoulder.y + 12f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 240f, 40f, 162f), mode = mode, palette = palette) {
            drawLine(palette.machineFrame, Offset(110f, 154f), Offset(182f, 154f), strokeWidth = 5.0f, cap = StrokeCap.Round)
            drawLine(palette.machineFrame, Offset(118f, 136f), Offset(158f, 96f), strokeWidth = 4.4f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(146f, 92f), Offset(164f, 98f), strokeWidth = 7.4f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(112f, 128f), Offset(120f, 128f), strokeWidth = 6.2f, cap = StrokeCap.Round)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(hip, radius = 36f, startAngleDeg = -12f, sweepAngleDeg = 64f, palette = palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, ankle, Point2D(ankle.x - 10f, ankle.y + 4f), elbow, hand,
                facingRight = true, palette = palette,
                legHighlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE,
                lowerBackAccent = activation,
                activation = activation
            )
        }
    }

    private fun DrawScope.drawKickback(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(158f, 94f)
        val shoulder = Point2D(168f, 60f)
        val head = Point2D(172f, 47f)
        val standKnee = Point2D(160f, 122f)
        val standAnkle = Point2D(158f, 150f)
        val pulley = Point2D(206f, 146f)

        val sweepRad = Math.toRadians(lerp(90f, 146f, clamped).toDouble()).toFloat()
        val kickAnkle = rotateAround(Point2D(hip.x + 52f, hip.y), hip, sweepRad)
        val kickKnee = Point2D(lerp(hip.x, kickAnkle.x, 0.50f), lerp(hip.y, kickAnkle.y, 0.50f))
        val hand = Point2D(196f, 76f)
        val elbow = solveTwoBoneIk(shoulder, hand, 18f, 17f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(78f, 246f, 24f, 162f), mode = mode, palette = palette) {
            drawCableTower(222f, 26f, 154f, pulley, stackLift = 16f * clamped, palette = palette)
            drawLine(palette.machineFrameAccent, pulley.toOffset(), kickAnkle.toOffset(), strokeWidth = 1.8f)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(hip, radius = 52f, startAngleDeg = 90f, sweepAngleDeg = 56f, palette = palette)
            }
            drawAnatomicalSideLeg(hip, standKnee, standAnkle, Point2D(155f, 157f), Point2D(170f, 157f), true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(
                hip, kickKnee, kickAnkle, kickAnkle, Point2D(kickAnkle.x + 8f, kickAnkle.y + 4f),
                true, false, palette,
                muscleHighlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE,
                muscleActivation = activation
            )
            drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
            drawStickmanGlowLine(Point2D(hip.x - 3f, hip.y), Point2D(hip.x - 1f, hip.y + 6f), 4.6f, palette.primaryMuscle, activation)
        }
    }
}

internal val hingeAndGluteIllustrations: List<ExerciseVectorIllustration> = listOf(
    HingeGluteSpec("deadlift", HingeStyle.CONVENTIONAL_DEADLIFT),
    HingeGluteSpec("romanian_deadlift", HingeStyle.ROMANIAN_DEADLIFT),
    HingeGluteSpec("sumo_deadlift", HingeStyle.SUMO_DEADLIFT),
    HingeGluteSpec("rack_pull", HingeStyle.RACK_PULL),
    HingeGluteSpec("smith_machine_romanian_deadlift", HingeStyle.SMITH_RDL),
    HingeGluteSpec("single_leg_deadlift", HingeStyle.SINGLE_LEG_RDL),
    HingeGluteSpec("power_clean", HingeStyle.POWER_CLEAN),
    HingeGluteSpec("hip_thrust", HingeStyle.HIP_THRUST),
    HingeGluteSpec("smith_machine_hip_thrust", HingeStyle.SMITH_HIP_THRUST),
    HingeGluteSpec("glute_bridge", HingeStyle.GLUTE_BRIDGE),
    HingeGluteSpec("hyperextension", HingeStyle.HYPEREXTENSION),
    HingeGluteSpec("glute_kickback", HingeStyle.GLUTE_KICKBACK)
)

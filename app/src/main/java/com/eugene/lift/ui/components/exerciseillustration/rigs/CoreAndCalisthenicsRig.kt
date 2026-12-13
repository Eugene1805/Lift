package com.eugene.lift.ui.components.exerciseillustration.rigs

import com.eugene.lift.ui.components.exerciseillustration.toOffset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVectorIllustration
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVectorPalette
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVisualMode
import com.eugene.lift.ui.components.exerciseillustration.FrontUpperBodyMuscleOverlay
import com.eugene.lift.ui.components.exerciseillustration.Point2D
import com.eugene.lift.ui.components.exerciseillustration.ThumbnailBounds
import com.eugene.lift.ui.components.exerciseillustration.concentricFirstRepTempo
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalFrontLegs
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalFrontUpperBody
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideArm
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideLeg
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideTorsoAndHead
import com.eugene.lift.ui.components.exerciseillustration.drawBarbell
import com.eugene.lift.ui.components.exerciseillustration.drawCableTower
import com.eugene.lift.ui.components.exerciseillustration.drawDashedMotionArc
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawPullUpBarFrame
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowDot
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.drawVerticalBarbellPlate
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.rotateAround
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import kotlin.math.sin

private enum class CoreMode {
    PLANK,
    SIDE_PLANK,
    AB_WHEEL,
    SIT_UP,
    DECLINE_SIT_UP,
    WEIGHTED_CRUNCH,
    BICYCLE_CRUNCH,
    RUSSIAN_TWIST,
    DRAGON_FLAG,
    FRONT_LEVER,
    HANGING_LEG_RAISE,
    CABLE_CRUNCH,
    WOODCHOPPER
}

private data class CoreCalisthenicsSpec(
    override val key: String,
    private val coreMode: CoreMode
) : ExerciseVectorIllustration {
    override val thumbnailProgress: Float = 0.78f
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
        when (coreMode) {
            CoreMode.PLANK -> drawPlank(clamped, palette, mode)
            CoreMode.SIDE_PLANK -> drawSidePlank(clamped, palette, mode)
            CoreMode.AB_WHEEL -> drawAbWheel(clamped, activation, palette, mode)
            CoreMode.SIT_UP,
            CoreMode.DECLINE_SIT_UP,
            CoreMode.WEIGHTED_CRUNCH,
            CoreMode.BICYCLE_CRUNCH -> drawFloorSitUp(clamped, activation, palette, mode)
            CoreMode.RUSSIAN_TWIST -> drawRussianTwist(clamped, activation, palette, mode)
            CoreMode.DRAGON_FLAG -> drawDragonFlag(clamped, activation, palette, mode)
            CoreMode.FRONT_LEVER -> drawFrontLever(clamped, activation, palette, mode)
            CoreMode.HANGING_LEG_RAISE -> drawHangingLegRaise(clamped, activation, palette, mode)
            CoreMode.CABLE_CRUNCH -> drawCableCrunch(clamped, activation, palette, mode)
            CoreMode.WOODCHOPPER -> drawWoodchopper(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawPlank(clamped: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val pulse = 0.45f + 0.55f * sin(clamped * Math.PI).toFloat()
        val ankle = Point2D(94f, 148f)
        val hip = Point2D(140f, 126f)
        val shoulder = Point2D(184f, 122f)
        val head = Point2D(196f, 120f)
        val knee = Point2D(117f, 137f)
        val elbow = Point2D(184f, 148f)
        val hand = Point2D(198f, 150f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(70f, 238f, 82f, 162f), mode = mode, palette = palette) {
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, Point2D(90f, 140f), Point2D(96f, 155f), elbow, hand,
                true, palette, activation = pulse
            )
            drawStickmanGlowLine(
                Point2D(lerp(hip.x, shoulder.x, 0.14f), lerp(hip.y, shoulder.y, 0.14f) + 2f),
                Point2D(lerp(hip.x, shoulder.x, 0.72f), lerp(hip.y, shoulder.y, 0.72f) + 2f),
                width = 4.6f, color = palette.primaryMuscle, activation = pulse
            )
        }
    }

    private fun DrawScope.drawSidePlank(clamped: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val pulse = 0.5f + 0.5f * sin(clamped * Math.PI).toFloat()
        val ankle = Point2D(94f, 150f)
        val hip = Point2D(142f, 122f - clamped * 4f)
        val shoulder = Point2D(184f, 114f)
        val head = Point2D(196f, 110f)
        val knee = Point2D(118f, 136f)
        val elbow = Point2D(184f, 148f)
        val hand = Point2D(196f, 150f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(70f, 238f, 76f, 162f), mode = mode, palette = palette) {
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, ankle, Point2D(96f, 142f), elbow, hand,
                true, palette, activation = pulse, drawFarLimbs = false
            )
            drawStickmanGlowLine(Point2D(146f, 122f), Point2D(172f, 117f), 4.6f, palette.primaryMuscle, pulse)
        }
    }

    private fun DrawScope.drawAbWheel(clamped: Float, activation: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val ankle = Point2D(90f, 150f)
        val knee = Point2D(118f, 150f)
        val hip = Point2D(lerp(122f, 152f, clamped), lerp(114f, 136f, clamped))
        val shoulder = Point2D(lerp(146f, 198f, clamped), lerp(96f, 130f, clamped))
        val head = Point2D(shoulder.x + 12f, shoulder.y - 4f)
        val wheel = Point2D(lerp(148f, 222f, clamped), 148f)
        val elbow = Point2D(lerp(shoulder.x, wheel.x, 0.5f), lerp(shoulder.y, wheel.y, 0.5f))

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(68f, 246f, 64f, 162f), mode = mode, palette = palette) {
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(148f, 148f), Point2D(222f, 148f), palette)
            }
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, ankle, Point2D(86f, 142f), elbow, wheel, true, palette, activation = activation)
            drawBarbell(wheel, plateRadius = 9.0f, palette = palette, showSleeve = false)
            drawStickmanGlowLine(
                Point2D(lerp(hip.x, shoulder.x, 0.2f), lerp(hip.y, shoulder.y, 0.2f) + 2f),
                Point2D(lerp(hip.x, shoulder.x, 0.78f), lerp(hip.y, shoulder.y, 0.78f) + 2f),
                width = 4.6f, color = palette.primaryMuscle, activation = activation
            )
        }
    }

    private fun DrawScope.drawFloorSitUp(clamped: Float, activation: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val isDecline = coreMode == CoreMode.DECLINE_SIT_UP
        val isBike = coreMode == CoreMode.BICYCLE_CRUNCH
        val hip = if (isDecline) Point2D(148f, 128f) else Point2D(150f, 146f)
        val knee = if (isDecline) Point2D(184f, 108f) else if (isBike) Point2D(lerp(184f, 152f, clamped), lerp(142f, 114f, clamped)) else Point2D(184f, 122f)
        val ankle = if (isDecline) Point2D(206f, 120f) else if (isBike) Point2D(knee.x + 22f, knee.y + 8f) else Point2D(202f, 150f)

        val torsoAngle = when (coreMode) {
            CoreMode.WEIGHTED_CRUNCH,
            CoreMode.BICYCLE_CRUNCH -> lerp(-174f, -138f, clamped)
            CoreMode.DECLINE_SIT_UP -> lerp(-160f, -110f, clamped)
            else -> lerp(-174f, -110f, clamped)
        }
        val shoulder = rotateAround(Point2D(hip.x + 36f, hip.y), hip, Math.toRadians(torsoAngle.toDouble()).toFloat())
        val head = rotateAround(Point2D(hip.x + 48f, hip.y), hip, Math.toRadians((torsoAngle - 4f).toDouble()).toFloat())
        val hand = Point2D(head.x + 4f, head.y - 6f)
        val elbow = Point2D(shoulder.x + 12f, shoulder.y - 14f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(68f, 240f, 64f, 162f), mode = mode, palette = palette) {
            if (isDecline) {
                drawFlatOrAngledBench(Point2D(120f, 140f), Point2D(184f, 110f), floorY = 158f, palette = palette)
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(hip, radius = 36f, startAngleDeg = -174f, sweepAngleDeg = 64f, palette = palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, ankle, Point2D(ankle.x + 6f, ankle.y + 4f),
                elbow, hand, true, palette, activation = activation
            )
            drawStickmanGlowLine(
                Point2D(lerp(hip.x, shoulder.x, 0.16f), lerp(hip.y, shoulder.y, 0.16f) - 2f),
                Point2D(lerp(hip.x, shoulder.x, 0.68f), lerp(hip.y, shoulder.y, 0.68f) - 2f),
                width = 4.6f, color = palette.primaryMuscle, activation = activation
            )
            if (coreMode == CoreMode.WEIGHTED_CRUNCH) {
                drawVerticalBarbellPlate(Point2D(shoulder.x + 4f, shoulder.y - 8f), radius = 8.0f, palette = palette)
            }
        }
    }

    private fun DrawScope.drawRussianTwist(clamped: Float, activation: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val hip = Point2D(146f, 142f)
        val shoulder = Point2D(128f, 112f)
        val head = Point2D(122f, 100f)
        val knee = Point2D(176f, 122f)
        val ankle = Point2D(198f, 134f)
        val sway = (clamped - 0.5f) * 18f
        val hand = Point2D(158f + sway, 118f)
        val elbow = Point2D(144f + sway * 0.5f, 122f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(78f, 236f, 70f, 162f), mode = mode, palette = palette) {
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, ankle, Point2D(ankle.x + 6f, ankle.y - 4f), elbow, hand, true, palette, activation = activation)
            drawStickmanGlowLine(Point2D(134f, 124f), Point2D(146f, 138f), 4.6f, palette.primaryMuscle, activation)
            drawVerticalBarbellPlate(hand, radius = 8.0f, palette = palette)
        }
    }

    private fun DrawScope.drawDragonFlag(clamped: Float, activation: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val shoulder = Point2D(112f, 114f)
        val head = Point2D(100f, 114f)
        val angleRad = Math.toRadians(lerp(-78f, -14f, 1f - clamped).toDouble()).toFloat()
        val hip = rotateAround(Point2D(shoulder.x + 36f, shoulder.y), shoulder, angleRad)
        val knee = rotateAround(Point2D(shoulder.x + 66f, shoulder.y), shoulder, angleRad)
        val ankle = rotateAround(Point2D(shoulder.x + 92f, shoulder.y), shoulder, angleRad)
        val hand = Point2D(102f, 118f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(68f, 240f, 26f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(100f, 118f), Point2D(186f, 118f), floorY = 158f, palette = palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(shoulder, radius = 66f, startAngleDeg = -78f, sweepAngleDeg = 64f, palette = palette)
            }
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, ankle, ankle, Point2D(108f, 116f), hand, true, palette, activation = activation)
            drawStickmanGlowLine(lerpPt(shoulder, hip, 0.25f), lerpPt(shoulder, hip, 0.85f), 4.6f, palette.primaryMuscle, activation)
        }
    }

    private fun DrawScope.drawFrontLever(clamped: Float, activation: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val shoulder = Point2D(136f, 68f)
        val head = Point2D(124f, 68f)
        val bar = Point2D(168f, 34f)
        val angleRad = Math.toRadians(lerp(64f, 0f, clamped).toDouble()).toFloat()
        val hip = rotateAround(Point2D(shoulder.x + 34f, shoulder.y), shoulder, angleRad)
        val knee = rotateAround(Point2D(shoulder.x + 62f, shoulder.y), shoulder, angleRad)
        val ankle = rotateAround(Point2D(shoulder.x + 88f, shoulder.y), shoulder, angleRad)
        val elbow = Point2D(lerp(shoulder.x, bar.x, 0.5f), lerp(shoulder.y, bar.y, 0.5f))

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(72f, 246f, 18f, 162f), mode = mode, palette = palette) {
            drawPullUpBarFrame(barY = bar.y, leftX = 114f, rightX = 212f, floorY = 156f, palette = palette)
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, ankle, ankle, elbow, bar, true, palette, activation = activation)
            drawStickmanGlowLine(lerpPt(shoulder, hip, 0.2f), lerpPt(shoulder, hip, 0.85f), 4.6f, palette.primaryMuscle, activation)
        }
    }

    private fun DrawScope.drawHangingLegRaise(clamped: Float, activation: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val shoulder = Point2D(150f, 62f)
        val head = Point2D(152f, 50f)
        val hip = Point2D(150f, 96f)
        val bar = Point2D(150f, 28f)
        val angleRad = Math.toRadians(lerp(90f, -12f, clamped).toDouble()).toFloat()
        val knee = rotateAround(Point2D(hip.x + 28f, hip.y), hip, angleRad)
        val ankle = rotateAround(Point2D(hip.x + 54f, hip.y), hip, angleRad)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(88f, 232f, 16f, 162f), mode = mode, palette = palette) {
            drawPullUpBarFrame(barY = bar.y, leftX = 114f, rightX = 196f, floorY = 156f, palette = palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(hip, radius = 54f, startAngleDeg = -12f, sweepAngleDeg = 102f, palette = palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, ankle, Point2D(ankle.x + 6f, ankle.y - 4f),
                Point2D(150f, 45f), bar, true, palette, activation = activation
            )
            drawStickmanGlowLine(Point2D(hip.x + 2f, hip.y - 16f), Point2D(hip.x + 2f, hip.y - 2f), 4.6f, palette.primaryMuscle, activation)
        }
    }

    private fun DrawScope.drawCableCrunch(clamped: Float, activation: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val ankle = Point2D(112f, 150f)
        val knee = Point2D(142f, 150f)
        val hip = Point2D(138f, 114f)
        val angleRad = Math.toRadians(lerp(-74f, -14f, clamped).toDouble()).toFloat()
        val shoulder = rotateAround(Point2D(hip.x + 36f, hip.y), hip, angleRad)
        val head = Point2D(shoulder.x + 6f, shoulder.y - 10f)
        val pulley = Point2D(206f, 40f)
        val hand = Point2D(head.x + 6f, head.y + 4f)
        val elbow = Point2D(shoulder.x + 12f, shoulder.y - 2f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(78f, 246f, 22f, 162f), mode = mode, palette = palette) {
            drawCableTower(222f, 26f, 154f, pulley, stackLift = 16f * clamped, palette = palette)
            drawLine(palette.machineFrameAccent, pulley.toOffset(), hand.toOffset(), strokeWidth = 1.8f)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(hip, radius = 36f, startAngleDeg = -74f, sweepAngleDeg = 60f, palette = palette)
            }
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, ankle, Point2D(108f, 142f), elbow, hand, true, palette, activation = activation)
            drawStickmanGlowLine(lerpPt(hip, shoulder, 0.16f), lerpPt(hip, shoulder, 0.72f), 4.6f, palette.primaryMuscle, activation)
        }
    }

    private fun DrawScope.drawWoodchopper(clamped: Float, activation: Float, palette: ExerciseVectorPalette, mode: ExerciseVisualMode) {
        val leftShoulder = Point2D(146f, 62f)
        val rightShoulder = Point2D(174f, 62f)
        val pulley = Point2D(222f, 54f)
        val hand = Point2D(lerp(188f, 134f, clamped), lerp(58f, 108f, clamped))
        val leftElbow = Point2D(lerp(leftShoulder.x, hand.x, 0.52f), lerp(leftShoulder.y, hand.y, 0.52f))
        val rightElbow = Point2D(lerp(rightShoulder.x, hand.x, 0.52f), lerp(rightShoulder.y, hand.y, 0.52f))

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 248f, 22f, 162f), mode = mode, palette = palette) {
            drawCableTower(236f, 34f, 154f, pulley, stackLift = 14f * clamped, palette = palette, stackWidth = 16f)
            drawLine(palette.machineFrameAccent, pulley.toOffset(), hand.toOffset(), strokeWidth = 1.8f)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(188f, 58f), Point2D(134f, 108f), palette)
            }
            drawAnatomicalFrontLegs(
                Point2D(160f, 96f),
                Point2D(154f, 96f), Point2D(166f, 96f),
                Point2D(152f, 125f), Point2D(168f, 125f),
                Point2D(151f, 152f), Point2D(169f, 152f),
                isSeated = false, palette = palette
            )
            drawAnatomicalFrontUpperBody(
                centerX = 160f,
                headCenter = Point2D(160f, 47f),
                leftShoulder = leftShoulder,
                rightShoulder = rightShoulder,
                leftElbow = leftElbow,
                rightElbow = rightElbow,
                leftHand = hand,
                rightHand = hand,
                pelvisY = 96f,
                trapPeakY = 58f,
                palette = palette,
                muscleOverlay = FrontUpperBodyMuscleOverlay.LATERAL_DELTOIDS,
                muscleActivation = activation * 0.35f
            )
            drawStickmanGlowLine(Point2D(155f, 74f), Point2D(164f, 92f), 4.6f, palette.primaryMuscle, activation)
        }
    }

    private fun lerpPt(a: Point2D, b: Point2D, t: Float) = Point2D(lerp(a.x, b.x, t), lerp(a.y, b.y, t))
}

internal val coreAndCalisthenicsIllustrations: List<ExerciseVectorIllustration> = listOf(
    CoreCalisthenicsSpec("plank", CoreMode.PLANK),
    CoreCalisthenicsSpec("side_plank", CoreMode.SIDE_PLANK),
    CoreCalisthenicsSpec("ab_wheel", CoreMode.AB_WHEEL),
    CoreCalisthenicsSpec("sit_up", CoreMode.SIT_UP),
    CoreCalisthenicsSpec("decline_sit_up", CoreMode.DECLINE_SIT_UP),
    CoreCalisthenicsSpec("weighted_crunch", CoreMode.WEIGHTED_CRUNCH),
    CoreCalisthenicsSpec("bicycle_crunch", CoreMode.BICYCLE_CRUNCH),
    CoreCalisthenicsSpec("russian_twist", CoreMode.RUSSIAN_TWIST),
    CoreCalisthenicsSpec("dragon_flag", CoreMode.DRAGON_FLAG),
    CoreCalisthenicsSpec("front_lever", CoreMode.FRONT_LEVER),
    CoreCalisthenicsSpec("hanging_leg_raise", CoreMode.HANGING_LEG_RAISE),
    CoreCalisthenicsSpec("cable_crunch", CoreMode.CABLE_CRUNCH),
    CoreCalisthenicsSpec("woodchopper", CoreMode.WOODCHOPPER)
)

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
import com.eugene.lift.ui.components.exerciseillustration.drawBarbell
import com.eugene.lift.ui.components.exerciseillustration.drawCableTower
import com.eugene.lift.ui.components.exerciseillustration.drawDashedMotionArc
import com.eugene.lift.ui.components.exerciseillustration.drawDumbbell
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowDot
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.rotateAround
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk

private enum class ShoulderNeckMode {
    FRONT_LATERAL_RAISE,
    CABLE_LATERAL_RAISE,
    FRONT_RAISE,
    UPRIGHT_ROW,
    BARBELL_SHRUG,
    BENT_REVERSE_FLY,
    REAR_CABLE_FLY,
    FACE_PULL,
    NECK_CURL,
    NECK_EXTENSION
}

private data class ShoulderNeckSpec(
    override val key: String,
    private val modeType: ShoulderNeckMode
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
        when (modeType) {
            ShoulderNeckMode.FRONT_LATERAL_RAISE,
            ShoulderNeckMode.CABLE_LATERAL_RAISE,
            ShoulderNeckMode.REAR_CABLE_FLY -> drawFrontShoulderMotion(clamped, activation, palette, mode)
            ShoulderNeckMode.BARBELL_SHRUG,
            ShoulderNeckMode.UPRIGHT_ROW -> drawFrontPullShrug(clamped, activation, palette, mode)
            ShoulderNeckMode.FRONT_RAISE -> drawSideFrontRaise(clamped, activation, palette, mode)
            ShoulderNeckMode.BENT_REVERSE_FLY -> drawBentReverseFly(clamped, activation, palette, mode)
            ShoulderNeckMode.FACE_PULL -> drawFacePull(clamped, activation, palette, mode)
            ShoulderNeckMode.NECK_CURL,
            ShoulderNeckMode.NECK_EXTENSION -> drawNeckFlexion(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawFrontShoulderMotion(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val leftShoulder = Point2D(146f, 62f)
        val rightShoulder = Point2D(174f, 62f)
        val isUniCable = modeType == ShoulderNeckMode.CABLE_LATERAL_RAISE

        val leftAngle = Math.toRadians(lerp(14f, 84f, clamped).toDouble()).toFloat()
        val leftElbow = rotateAround(Point2D(leftShoulder.x, leftShoulder.y + 24f), leftShoulder, leftAngle)
        val leftHand = rotateAround(Point2D(leftShoulder.x, leftShoulder.y + 44f), leftShoulder, leftAngle)

        val rightElbow = if (isUniCable) {
            Point2D(rightShoulder.x + 4f, rightShoulder.y + 22f)
        } else {
            rotateAround(Point2D(rightShoulder.x, rightShoulder.y + 24f), rightShoulder, -leftAngle)
        }
        val rightHand = if (isUniCable) {
            Point2D(rightShoulder.x + 6f, rightShoulder.y + 42f)
        } else {
            rotateAround(Point2D(rightShoulder.x, rightShoulder.y + 44f), rightShoulder, -leftAngle)
        }

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 240f, 22f, 162f), mode = mode, palette = palette) {
            if (modeType == ShoulderNeckMode.CABLE_LATERAL_RAISE) {
                val pulley = Point2D(206f, 146f)
                drawCableTower(224f, 36f, 154f, pulley, stackLift = 14f * clamped, palette = palette)
                drawLine(palette.machineFrameAccent, pulley.toOffset(), leftHand.toOffset(), strokeWidth = 1.6f)
            } else if (modeType == ShoulderNeckMode.REAR_CABLE_FLY) {
                drawCableTower(64f, 36f, 154f, Point2D(64f, 62f), stackLift = 12f * clamped, palette = palette, stackWidth = 14f)
                drawCableTower(256f, 36f, 154f, Point2D(256f, 62f), stackLift = 12f * clamped, palette = palette, stackWidth = 14f)
                drawLine(palette.machineFrameAccent, Offset(64f, 62f), rightHand.toOffset(), strokeWidth = 1.5f)
                drawLine(palette.machineFrameAccent, Offset(256f, 62f), leftHand.toOffset(), strokeWidth = 1.5f)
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
                leftHand = leftHand,
                rightHand = rightHand,
                pelvisY = 96f,
                trapPeakY = 58f,
                palette = palette,
                muscleOverlay = FrontUpperBodyMuscleOverlay.LATERAL_DELTOIDS,
                muscleActivation = activation
            )
            if (modeType == ShoulderNeckMode.FRONT_LATERAL_RAISE) {
                drawDumbbell(leftHand, angleRad = leftAngle, palette = palette, halfSpan = 6.5f)
                drawDumbbell(rightHand, angleRad = -leftAngle, palette = palette, halfSpan = 6.5f)
            }
        }
    }

    private fun DrawScope.drawFrontPullShrug(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val isShrug = modeType == ShoulderNeckMode.BARBELL_SHRUG
        val lift = if (isShrug) 9.0f * clamped else 5.0f * clamped
        val shoulderY = 62f - lift
        val leftShoulder = Point2D(146f, shoulderY)
        val rightShoulder = Point2D(174f, shoulderY)

        val leftHand = if (isShrug) Point2D(144f, shoulderY + 42f) else Point2D(150f, lerp(102f, 64f, clamped))
        val rightHand = if (isShrug) Point2D(176f, shoulderY + 42f) else Point2D(170f, lerp(102f, 64f, clamped))
        val leftElbow = if (isShrug) Point2D(144f, shoulderY + 21f) else solveTwoBoneIk(leftShoulder, leftHand, 22f, 20f, bendSign = -1f)
        val rightElbow = if (isShrug) Point2D(176f, shoulderY + 21f) else solveTwoBoneIk(rightShoulder, rightHand, 22f, 20f, bendSign = 1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(90f, 230f, 20f, 162f), mode = mode, palette = palette) {
            drawAnatomicalFrontLegs(
                Point2D(160f, 96f),
                Point2D(154f, 96f), Point2D(166f, 96f),
                Point2D(152f, 125f), Point2D(168f, 125f),
                Point2D(151f, 152f), Point2D(169f, 152f),
                isSeated = false, palette = palette
            )
            drawAnatomicalFrontUpperBody(
                centerX = 160f,
                headCenter = Point2D(160f, 42f),
                leftShoulder = leftShoulder,
                rightShoulder = rightShoulder,
                leftElbow = leftElbow,
                rightElbow = rightElbow,
                leftHand = leftHand,
                rightHand = rightHand,
                pelvisY = 96f,
                trapPeakY = 56f - lift * 0.8f,
                palette = palette,
                muscleOverlay = if (isShrug) FrontUpperBodyMuscleOverlay.UPPER_TRAPS else FrontUpperBodyMuscleOverlay.LATERAL_DELTOIDS,
                muscleActivation = activation
            )
            drawLine(palette.machineFrameAccent, Offset(128f, leftHand.y), Offset(192f, rightHand.y), strokeWidth = 3.0f, cap = StrokeCap.Round)
            drawBarbell(Point2D(128f, leftHand.y), plateRadius = 9.0f, palette = palette, showSleeve = false)
            drawBarbell(Point2D(192f, rightHand.y), plateRadius = 9.0f, palette = palette, showSleeve = false)
        }
    }

    private fun DrawScope.drawSideFrontRaise(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(152f, 98f)
        val shoulder = Point2D(154f, 60f)
        val head = Point2D(156f, 47f)
        val knee = Point2D(155f, 126f)
        val ankle = Point2D(154f, 151f)
        val heel = Point2D(151f, 157f)
        val toe = Point2D(166f, 157f)
        val angleRad = Math.toRadians(lerp(82f, -6f, clamped).toDouble()).toFloat()
        val hand = rotateAround(Point2D(shoulder.x + 38f, shoulder.y), shoulder, angleRad)
        val elbow = Point2D(lerp(shoulder.x, hand.x, 0.52f), lerp(shoulder.y, hand.y, 0.52f) + 2f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(88f, 232f, 22f, 162f), mode = mode, palette = palette) {
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(shoulder, radius = 38f, startAngleDeg = -6f, sweepAngleDeg = 88f, palette = palette)
            }
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, heel, toe, elbow, hand, true, palette, activation = activation)
            drawStickmanGlowDot(shoulder, radius = 4.4f, color = palette.primaryMuscle, activation = activation)
            drawDumbbell(hand, angleRad = angleRad, palette = palette, halfSpan = 6.8f)
        }
    }

    private fun DrawScope.drawBentReverseFly(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(132f, 96f)
        val shoulder = Point2D(168f, 78f)
        val head = Point2D(180f, 72f)
        val knee = Point2D(146f, 124f)
        val ankle = Point2D(144f, 150f)
        val heel = Point2D(141f, 157f)
        val toe = Point2D(156f, 157f)

        val handStart = Point2D(170f, 118f)
        val handEnd = Point2D(146f, 80f)
        val hand = Point2D(lerp(handStart.x, handEnd.x, clamped), lerp(handStart.y, handEnd.y, clamped))
        val elbow = Point2D(lerp(shoulder.x, hand.x, 0.5f) - 2f, lerp(shoulder.y, hand.y, 0.5f) + 2f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 236f, 34f, 162f), mode = mode, palette = palette) {
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(handStart, handEnd, palette)
            }
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, heel, toe, elbow, hand, true, palette, activation = activation)
            drawStickmanGlowDot(Point2D(shoulder.x - 2f, shoulder.y - 1f), radius = 4.4f, color = palette.primaryMuscle, activation = activation)
            drawDumbbell(hand, angleRad = 0f, palette = palette, halfSpan = 6.8f)
        }
    }

    private fun DrawScope.drawFacePull(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(136f, 98f)
        val shoulder = Point2D(134f, 60f)
        val head = Point2D(136f, 47f)
        val knee = Point2D(142f, 125f)
        val ankle = Point2D(140f, 150f)
        val heel = Point2D(137f, 157f)
        val toe = Point2D(152f, 157f)

        val pulley = Point2D(206f, 52f)
        val handStart = Point2D(176f, 56f)
        val handEnd = Point2D(144f, 52f)
        val hand = Point2D(lerp(handStart.x, handEnd.x, clamped), lerp(handStart.y, handEnd.y, clamped))
        val elbow = Point2D(lerp(154f, 122f, clamped), lerp(64f, 54f, clamped))

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 246f, 22f, 162f), mode = mode, palette = palette) {
            drawCableTower(224f, 26f, 154f, pulley, stackLift = 16f * clamped, palette = palette)
            drawLine(palette.machineFrameAccent, pulley.toOffset(), hand.toOffset(), strokeWidth = 1.8f)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(handStart, handEnd, palette)
            }
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, heel, toe, elbow, hand, true, palette, activation = activation)
            drawStickmanGlowDot(Point2D(shoulder.x - 1f, shoulder.y - 1f), radius = 4.5f, color = palette.primaryMuscle, activation = activation)
            drawStickmanGlowLine(Point2D(shoulder.x - 1f, shoulder.y), Point2D(shoulder.x - 2f, shoulder.y + 10f), 3.6f, palette.secondaryMuscle, activation)
        }
    }

    private fun DrawScope.drawNeckFlexion(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val isCurl = modeType == ShoulderNeckMode.NECK_CURL
        val hip = Point2D(156f, 114f)
        val shoulder = Point2D(120f, 114f)
        val knee = Point2D(186f, 114f)
        val ankle = Point2D(192f, 149f)
        val heel = Point2D(190f, 156f)
        val toe = Point2D(206f, 156f)
        val neckAngle = if (isCurl) lerp(-14f, 48f, clamped) else lerp(-28f, 32f, clamped)
        val head = rotateAround(Point2D(shoulder.x - 12f, shoulder.y), shoulder, Math.toRadians(neckAngle.toDouble()).toFloat())
        val hand = Point2D(head.x + (if (isCurl) 0f else -2f), head.y - 4f)
        val elbow = solveTwoBoneIk(shoulder, hand, 18f, 18f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(72f, 240f, 54f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(124f, 118f), Point2D(184f, 118f), floorY = 158f, palette = palette)
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, heel, toe, elbow, hand, true, palette, activation = activation)
            drawStickmanGlowLine(shoulder, head, width = 4.4f, color = palette.primaryMuscle, activation = activation)
        }
    }
}

internal val shoulderAndNeckIllustrations: List<ExerciseVectorIllustration> = listOf(
    ShoulderNeckSpec("dumbbell_lateral_raise", ShoulderNeckMode.FRONT_LATERAL_RAISE),
    ShoulderNeckSpec("cable_lateral_raise", ShoulderNeckMode.CABLE_LATERAL_RAISE),
    ShoulderNeckSpec("dumbell_front_raise", ShoulderNeckMode.FRONT_RAISE),
    ShoulderNeckSpec("upright_row", ShoulderNeckMode.UPRIGHT_ROW),
    ShoulderNeckSpec("barbell_shrug", ShoulderNeckMode.BARBELL_SHRUG),
    ShoulderNeckSpec("reverse_fly", ShoulderNeckMode.BENT_REVERSE_FLY),
    ShoulderNeckSpec("dumbbell_reverse_fly", ShoulderNeckMode.BENT_REVERSE_FLY),
    ShoulderNeckSpec("cable_rear_delt_fly", ShoulderNeckMode.REAR_CABLE_FLY),
    ShoulderNeckSpec("rope_face_pull", ShoulderNeckMode.FACE_PULL),
    ShoulderNeckSpec("neck_curl", ShoulderNeckMode.NECK_CURL),
    ShoulderNeckSpec("neck_extension", ShoulderNeckMode.NECK_EXTENSION)
)

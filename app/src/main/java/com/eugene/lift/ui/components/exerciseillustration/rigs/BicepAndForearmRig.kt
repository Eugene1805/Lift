package com.eugene.lift.ui.components.exerciseillustration.rigs

import com.eugene.lift.ui.components.exerciseillustration.toOffset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVectorIllustration
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVectorPalette
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVisualMode
import com.eugene.lift.ui.components.exerciseillustration.Point2D
import com.eugene.lift.ui.components.exerciseillustration.SideArmMuscleHighlight
import com.eugene.lift.ui.components.exerciseillustration.ThumbnailBounds
import com.eugene.lift.ui.components.exerciseillustration.concentricFirstRepTempo
import com.eugene.lift.ui.components.exerciseillustration.drawBarbell
import com.eugene.lift.ui.components.exerciseillustration.drawCableTower
import com.eugene.lift.ui.components.exerciseillustration.drawDashedMotionArc
import com.eugene.lift.ui.components.exerciseillustration.drawDumbbell
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.rotateAround
import com.eugene.lift.ui.components.exerciseillustration.smoothStep

private enum class ArmCurlMode {
    STANDING_DUMBBELL,
    STANDING_BARBELL,
    CABLE_CURL,
    INCLINE_CURL,
    PREACHER_CURL,
    WRIST_CURL
}

private data class BicepForearmSpec(
    override val key: String,
    private val curlMode: ArmCurlMode,
    private val forearmAccent: Boolean = false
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
        when (curlMode) {
            ArmCurlMode.INCLINE_CURL -> drawInclineCurl(clamped, activation, palette, mode)
            ArmCurlMode.PREACHER_CURL -> drawPreacherCurl(clamped, activation, palette, mode)
            ArmCurlMode.WRIST_CURL -> drawWristCurl(clamped, activation, palette, mode)
            else -> drawStandingCurl(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawStandingCurl(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(146f, 98f)
        val shoulder = Point2D(146f, 60f)
        val head = Point2D(148f, 47f)
        val knee = Point2D(148f, 126f)
        val ankle = Point2D(146f, 150f)
        val heel = Point2D(143f, 157f)
        val toe = Point2D(158f, 157f)

        val elbow = Point2D(shoulder.x + 2f, shoulder.y + 22f)
        val curlAngle = Math.toRadians(lerp(82f, -46f, clamped).toDouble()).toFloat()
        val hand = rotateAround(Point2D(elbow.x + 21f, elbow.y), elbow, curlAngle)
        val pulley = Point2D(206f, 146f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(88f, 240f, 22f, 162f), mode = mode, palette = palette) {
            if (curlMode == ArmCurlMode.CABLE_CURL) {
                drawCableTower(222f, 32f, 154f, pulley, stackLift = 14f * clamped, palette = palette)
                drawLine(palette.machineFrameAccent, pulley.toOffset(), hand.toOffset(), strokeWidth = 1.6f)
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(elbow, radius = 21f, startAngleDeg = -46f, sweepAngleDeg = 128f, palette = palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                facingRight = true, palette = palette,
                armHighlight = SideArmMuscleHighlight.BICEPS,
                activation = activation
            )
            if (forearmAccent) {
                drawStickmanGlowLine(
                    Point2D(lerp(elbow.x, hand.x, 0.18f), lerp(elbow.y, hand.y, 0.18f)),
                    Point2D(lerp(elbow.x, hand.x, 0.72f), lerp(elbow.y, hand.y, 0.72f)),
                    width = 3.2f, color = palette.secondaryMuscle, activation = activation
                )
            }
            when (curlMode) {
                ArmCurlMode.STANDING_BARBELL -> drawBarbell(hand, plateRadius = 9.5f, palette = palette)
                ArmCurlMode.CABLE_CURL -> drawCircle(palette.machinePad, radius = 3.2f, center = hand.toOffset())
                else -> drawDumbbell(hand, angleRad = 0f, palette = palette, halfSpan = 6.8f)
            }
        }
    }

    private fun DrawScope.drawInclineCurl(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(146f, 112f)
        val shoulder = Point2D(128f, 78f)
        val head = Point2D(122f, 66f)
        val knee = Point2D(180f, 114f)
        val ankle = Point2D(184f, 150f)
        val heel = Point2D(181f, 157f)
        val toe = Point2D(196f, 157f)

        val elbow = Point2D(shoulder.x + 2f, shoulder.y + 22f)
        val curlAngle = Math.toRadians(lerp(86f, -38f, clamped).toDouble()).toFloat()
        val hand = rotateAround(Point2D(elbow.x + 20f, elbow.y), elbow, curlAngle)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(78f, 238f, 36f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(140f, 116f), Point2D(172f, 116f), Point2D(142f, 114f), Point2D(118f, 72f), 158f, palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(elbow, radius = 20f, startAngleDeg = -38f, sweepAngleDeg = 124f, palette = palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                facingRight = true, palette = palette,
                armHighlight = SideArmMuscleHighlight.BICEPS, activation = activation
            )
            drawDumbbell(hand, angleRad = 0f, palette = palette, halfSpan = 6.8f)
        }
    }

    private fun DrawScope.drawPreacherCurl(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(126f, 112f)
        val shoulder = Point2D(132f, 76f)
        val head = Point2D(136f, 63f)
        val knee = Point2D(160f, 118f)
        val ankle = Point2D(162f, 150f)
        val heel = Point2D(159f, 157f)
        val toe = Point2D(174f, 157f)

        val elbow = Point2D(156f, 88f)
        val curlAngle = Math.toRadians(lerp(36f, -54f, clamped).toDouble()).toFloat()
        val hand = rotateAround(Point2D(elbow.x + 21f, elbow.y), elbow, curlAngle)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 238f, 34f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(116f, 116f), Point2D(146f, 116f), floorY = 158f, palette = palette)
            // Preacher pad & post
            drawLine(palette.machineFrame, Offset(152f, 88f), Offset(152f, 154f), strokeWidth = 4.2f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(146f, 74f), Offset(162f, 92f), strokeWidth = 7.4f, cap = StrokeCap.Round)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(elbow, radius = 21f, startAngleDeg = -54f, sweepAngleDeg = 90f, palette = palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                facingRight = true, palette = palette,
                armHighlight = SideArmMuscleHighlight.BICEPS, activation = activation
            )
            drawBarbell(hand, plateRadius = 9.0f, palette = palette)
        }
    }

    private fun DrawScope.drawWristCurl(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(128f, 112f)
        val shoulder = Point2D(138f, 78f)
        val head = Point2D(142f, 65f)
        val knee = Point2D(168f, 114f)
        val ankle = Point2D(172f, 150f)
        val heel = Point2D(169f, 157f)
        val toe = Point2D(184f, 157f)

        val elbow = Point2D(156f, 102f)
        val wrist = Point2D(176f, 108f)
        val barPos = rotateAround(Point2D(wrist.x + 8f, wrist.y), wrist, Math.toRadians(lerp(24f, -38f, clamped).toDouble()).toFloat())

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 238f, 34f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(116f, 116f), Point2D(152f, 116f), floorY = 158f, palette = palette)
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, heel, toe, elbow, wrist, true, palette, activation = activation)
            drawStickmanGlowLine(elbow, wrist, width = 4.2f, color = palette.primaryMuscle, activation = activation)
            drawLine(palette.athleteBody, wrist.toOffset(), barPos.toOffset(), strokeWidth = 3.8f, cap = StrokeCap.Round)
            drawBarbell(barPos, plateRadius = 7.5f, palette = palette)
        }
    }
}

internal val bicepAndForearmIllustrations: List<ExerciseVectorIllustration> = listOf(
    BicepForearmSpec("dumbell_biceps_curl", ArmCurlMode.STANDING_DUMBBELL),
    BicepForearmSpec("hammer_curl", ArmCurlMode.STANDING_DUMBBELL, forearmAccent = true),
    BicepForearmSpec("ez_bar_reverse_curl", ArmCurlMode.STANDING_BARBELL, forearmAccent = true),
    BicepForearmSpec("ez_bar_curl", ArmCurlMode.STANDING_BARBELL),
    BicepForearmSpec("cable_curl", ArmCurlMode.CABLE_CURL),
    BicepForearmSpec("zottman_curl", ArmCurlMode.STANDING_DUMBBELL, forearmAccent = true),
    BicepForearmSpec("incline_curl", ArmCurlMode.INCLINE_CURL),
    BicepForearmSpec("machine_preacher_curl", ArmCurlMode.PREACHER_CURL),
    BicepForearmSpec("wrist_curl", ArmCurlMode.WRIST_CURL, forearmAccent = true),
    BicepForearmSpec("ez_bar_wrist_curl", ArmCurlMode.WRIST_CURL, forearmAccent = true)
)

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
import com.eugene.lift.ui.components.exerciseillustration.SideArmMuscleHighlight
import com.eugene.lift.ui.components.exerciseillustration.ThumbnailBounds
import com.eugene.lift.ui.components.exerciseillustration.concentricFirstRepTempo
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalFrontLegs
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalFrontUpperBody
import com.eugene.lift.ui.components.exerciseillustration.drawCableTower
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawPullUpBarFrame
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.drawVerticalBarbellPlate
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk

private enum class VerticalPullMode {
    PULL_UP,
    WEIGHTED_PULL_UP,
    MUSCLE_UP,
    LAT_PULLDOWN
}

private data class PullUpPulldownSpec(
    override val key: String,
    private val pullMode: VerticalPullMode,
    private val gripSpanX: Float = 26f
) : ExerciseVectorIllustration {
    override val thumbnailProgress: Float = 0.78f
    override val cycleDurationMs: Int = 3600

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        concentricFirstRepTempo(cycleFraction)

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val activation = smoothStep(clamped)
        when (pullMode) {
            VerticalPullMode.LAT_PULLDOWN -> drawLatPulldown(clamped, activation, palette, mode)
            VerticalPullMode.MUSCLE_UP -> drawMuscleUp(clamped, activation, palette, mode)
            VerticalPullMode.PULL_UP,
            VerticalPullMode.WEIGHTED_PULL_UP -> drawFrontPullUp(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawFrontPullUp(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val barY = 26f
        val lift = 28f * clamped
        val leftShoulder = Point2D(146f, 70f - lift)
        val rightShoulder = Point2D(174f, 70f - lift)
        val headCenter = Point2D(160f, 55f - lift)
        val pelvisY = 106f - lift
        val leftHand = Point2D(160f - gripSpanX, barY)
        val rightHand = Point2D(160f + gripSpanX, barY)
        val leftElbow = solveTwoBoneIk(leftShoulder, leftHand, 24f, 23f, bendSign = 1f)
        val rightElbow = solveTwoBoneIk(rightShoulder, rightHand, 24f, 23f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(90f, 230f, 16f, 162f), mode = mode, palette = palette) {
            drawPullUpBarFrame(barY = barY, leftX = 114f, rightX = 206f, floorY = 156f, palette = palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(160f, 55f), Point2D(160f, 27f), palette)
            }
            drawAnatomicalFrontLegs(
                pelvisCenter = Point2D(160f, pelvisY),
                leftHip = Point2D(154f, pelvisY),
                rightHip = Point2D(166f, pelvisY),
                leftKnee = Point2D(152f, pelvisY + 22f),
                rightKnee = Point2D(168f, pelvisY + 22f),
                leftAnkle = Point2D(151f, pelvisY + 42f),
                rightAnkle = Point2D(169f, pelvisY + 42f),
                isSeated = false,
                palette = palette
            )
            drawAnatomicalFrontUpperBody(
                centerX = 160f,
                headCenter = headCenter,
                leftShoulder = leftShoulder,
                rightShoulder = rightShoulder,
                leftElbow = leftElbow,
                rightElbow = rightElbow,
                leftHand = leftHand,
                rightHand = rightHand,
                pelvisY = pelvisY,
                trapPeakY = leftShoulder.y - 3f,
                palette = palette,
                muscleOverlay = FrontUpperBodyMuscleOverlay.UPPER_TRAPS,
                muscleActivation = activation * 0.5f
            )
            // Lat wings along lateral torso
            drawStickmanGlowLine(Point2D(150f, leftShoulder.y + 6f), Point2D(153f, pelvisY - 6f), 4.4f, palette.primaryMuscle, activation)
            drawStickmanGlowLine(Point2D(170f, rightShoulder.y + 6f), Point2D(167f, pelvisY - 6f), 4.4f, palette.primaryMuscle, activation)

            if (pullMode == VerticalPullMode.WEIGHTED_PULL_UP) {
                drawVerticalBarbellPlate(Point2D(160f, pelvisY + 12f), radius = 9.0f, palette = palette)
            }
        }
    }

    private fun DrawScope.drawMuscleUp(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val bar = Point2D(166f, 66f)
        val hip = Point2D(152f, lerp(112f, 62f, clamped))
        val shoulder = Point2D(154f, lerp(78f, 34f, clamped))
        val head = Point2D(shoulder.x + 2f, shoulder.y - 12f)
        val knee = Point2D(hip.x + lerp(4f, 2f, clamped), hip.y + 24f)
        val ankle = Point2D(knee.x - 2f, knee.y + 22f)
        val elbow = solveTwoBoneIk(shoulder, bar, 22f, 20f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(90f, 230f, 16f, 162f), mode = mode, palette = palette) {
            drawPullUpBarFrame(barY = bar.y, leftX = 114f, rightX = 212f, floorY = 156f, palette = palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(154f, 78f), Point2D(154f, 34f), palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, ankle, Point2D(ankle.x + 9f, ankle.y + 3f),
                elbow, bar, facingRight = true, palette = palette,
                armHighlight = SideArmMuscleHighlight.TRICEPS, activation = activation
            )
            drawStickmanGlowLine(Point2D(shoulder.x - 2f, shoulder.y + 8f), Point2D(hip.x - 2f, hip.y - 4f), 4.4f, palette.primaryMuscle, activation)
        }
    }

    private fun DrawScope.drawLatPulldown(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(150f, 108f)
        val shoulder = Point2D(144f, 72f)
        val head = Point2D(146f, 59f)
        val knee = Point2D(180f, 112f)
        val ankle = Point2D(182f, 150f)
        val heel = Point2D(179f, 157f)
        val toe = Point2D(194f, 157f)

        val pulley = Point2D(158f, 24f)
        val barTop = Point2D(156f, 36f)
        val barBottom = Point2D(154f, 68f)
        val hand = Point2D(lerp(barTop.x, barBottom.x, clamped), lerp(barTop.y, barBottom.y, clamped))
        val elbow = solveTwoBoneIk(shoulder, hand, 22f, 20f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(82f, 236f, 18f, 162f), mode = mode, palette = palette) {
            drawCableTower(towerX = 114f, topY = 24f, bottomY = 154f, pulleyPos = pulley, stackLift = 16f * clamped, palette = palette)
            drawLine(palette.machineFrame, Offset(114f, 24f), Offset(164f, 24f), strokeWidth = 4.2f, cap = StrokeCap.Round)
            drawFlatOrAngledBench(Point2D(138f, 112f), Point2D(170f, 114f), floorY = 158f, palette = palette)
            drawLine(palette.machinePad, Offset(172f, 102f), Offset(184f, 102f), strokeWidth = 6.0f, cap = StrokeCap.Round)
            drawLine(palette.machineFrameAccent, pulley.toOffset(), hand.toOffset(), strokeWidth = 1.8f)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(barTop, barBottom, palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                facingRight = true, palette = palette,
                armHighlight = SideArmMuscleHighlight.BICEPS, activation = activation * 0.55f
            )
            drawStickmanGlowLine(Point2D(hip.x - 2f, hip.y - 6f), Point2D(shoulder.x - 2f, shoulder.y + 6f), 4.6f, palette.primaryMuscle, activation)
            drawLine(palette.machineFrameAccent, Offset(hand.x - 10f, hand.y), Offset(hand.x + 10f, hand.y), strokeWidth = 3.2f, cap = StrokeCap.Round)
        }
    }
}

internal val pullUpAndPulldownIllustrations: List<ExerciseVectorIllustration> = listOf(
    PullUpPulldownSpec("pull_up", VerticalPullMode.PULL_UP, gripSpanX = 28f),
    PullUpPulldownSpec("weighted_pull_up", VerticalPullMode.WEIGHTED_PULL_UP, gripSpanX = 28f),
    PullUpPulldownSpec("chin_up", VerticalPullMode.PULL_UP, gripSpanX = 18f),
    PullUpPulldownSpec("neutral_grip_pullup", VerticalPullMode.PULL_UP, gripSpanX = 20f),
    PullUpPulldownSpec("muscle_up", VerticalPullMode.MUSCLE_UP),
    PullUpPulldownSpec("lat_pulldown", VerticalPullMode.LAT_PULLDOWN),
    PullUpPulldownSpec("wide_grip_lat_pulldown", VerticalPullMode.LAT_PULLDOWN, gripSpanX = 30f),
    PullUpPulldownSpec("close_grip_lat_pulldown", VerticalPullMode.LAT_PULLDOWN, gripSpanX = 14f),
    PullUpPulldownSpec("front_lat_pulldown", VerticalPullMode.LAT_PULLDOWN)
)

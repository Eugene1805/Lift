package com.eugene.lift.ui.components.exerciseillustration.rigs

import com.eugene.lift.ui.components.exerciseillustration.toOffset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVectorIllustration
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVectorPalette
import com.eugene.lift.ui.components.exerciseillustration.ExerciseVisualMode
import com.eugene.lift.ui.components.exerciseillustration.Point2D
import com.eugene.lift.ui.components.exerciseillustration.ThumbnailBounds
import com.eugene.lift.ui.components.exerciseillustration.concentricFirstRepTempo
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalFrontUpperBody
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalFrontLegs
import com.eugene.lift.ui.components.exerciseillustration.drawBarbell
import com.eugene.lift.ui.components.exerciseillustration.drawDumbbell
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawPivotHub
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawSmithFrame
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowDot
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk
import com.eugene.lift.ui.components.exerciseillustration.FrontUpperBodyMuscleOverlay

private enum class OverheadStance {
    STANDING,
    SEATED_DUMBBELL,
    SEATED_ARNOLD,
    SEATED_MACHINE,
    SMITH_SEATED,
    UNILATERAL_STANDING,
    LANDMINE_STANDING
}

private data class OverheadPressSpec(
    override val key: String,
    private val stance: OverheadStance,
    private val isBarbell: Boolean = false
) : ExerciseVectorIllustration {
    override val thumbnailProgress: Float = 0.76f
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

        when (stance) {
            OverheadStance.STANDING,
            OverheadStance.SMITH_SEATED,
            OverheadStance.SEATED_MACHINE,
            OverheadStance.LANDMINE_STANDING -> drawSideOverhead(clamped, activation, palette, mode)
            OverheadStance.SEATED_DUMBBELL,
            OverheadStance.SEATED_ARNOLD,
            OverheadStance.UNILATERAL_STANDING -> drawFrontOverhead(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawSideOverhead(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val isSeated = stance == OverheadStance.SMITH_SEATED || stance == OverheadStance.SEATED_MACHINE
        val hip = if (isSeated) Point2D(142f, 108f) else Point2D(148f, 98f)
        val shoulder = if (isSeated) Point2D(138f, 70f) else Point2D(149f, 60f)
        val head = Point2D(shoulder.x - 1f, shoulder.y - 13f)
        val knee = if (isSeated) Point2D(174f, 110f) else Point2D(150f, 126f)
        val ankle = if (isSeated) Point2D(176f, 149f) else Point2D(149f, 151f)
        val heel = Point2D(ankle.x - 3f, 157f)
        val toe = Point2D(ankle.x + 12f, 157f)

        val handStart = when (stance) {
            OverheadStance.LANDMINE_STANDING -> Point2D(shoulder.x + 16f, shoulder.y + 4f)
            else -> Point2D(shoulder.x + 3f, shoulder.y - 2f)
        }
        val handEnd = when (stance) {
            OverheadStance.LANDMINE_STANDING -> Point2D(shoulder.x + 28f, shoulder.y - 30f)
            else -> Point2D(shoulder.x + 2f, shoulder.y - 38f)
        }
        val hand = Point2D(lerp(handStart.x, handEnd.x, clamped), lerp(handStart.y, handEnd.y, clamped))
        val elbow = solveTwoBoneIk(shoulder, hand, 21f, 20f, bendSign = -1f)

        drawVectorExerciseCanvas(
            thumbBounds = ThumbnailBounds(88f, 232f, 18f, 162f),
            mode = mode,
            palette = palette
        ) {
            if (isSeated) {
                drawFlatOrAngledBench(
                    seatStart = Point2D(132f, 112f),
                    seatEnd = Point2D(166f, 114f),
                    backStart = Point2D(130f, 110f),
                    backEnd = Point2D(128f, 64f),
                    floorY = 158f,
                    palette = palette
                )
            }
            if (stance == OverheadStance.SMITH_SEATED) {
                drawSmithFrame(railX = hand.x, topY = 22f, bottomY = 156f, palette = palette)
            }
            if (stance == OverheadStance.SEATED_MACHINE) {
                drawLine(palette.machineFrame, Offset(112f, 34f), Offset(112f, 154f), strokeWidth = 4.6f, cap = StrokeCap.Round)
                drawLine(palette.machineFrameAccent, Offset(112f, 44f), hand.toOffset(), strokeWidth = 3.8f, cap = StrokeCap.Round)
                drawPivotHub(Point2D(112f, 44f), palette, outerRadius = 4.5f, innerRadius = 2.2f)
            }
            if (stance == OverheadStance.LANDMINE_STANDING) {
                val floorAnchor = Point2D(212f, 154f)
                drawLine(palette.machineFrameAccent, floorAnchor.toOffset(), hand.toOffset(), strokeWidth = 3.4f, cap = StrokeCap.Round)
                drawPivotHub(floorAnchor, palette, outerRadius = 4.8f, innerRadius = 2.2f)
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(handStart, handEnd, palette)
            }

            drawSideStickmanBody(
                hip = hip,
                shoulder = shoulder,
                head = head,
                knee = knee,
                ankle = ankle,
                heel = heel,
                toe = toe,
                elbow = elbow,
                hand = hand,
                facingRight = true,
                palette = palette,
                activation = activation
            )

            drawStickmanGlowDot(shoulder, radius = 4.2f, color = palette.primaryMuscle, activation = activation)
            drawStickmanGlowLine(
                Point2D(lerp(shoulder.x, elbow.x, 0.25f), lerp(shoulder.y, elbow.y, 0.25f)),
                Point2D(lerp(shoulder.x, elbow.x, 0.75f), lerp(shoulder.y, elbow.y, 0.75f)),
                width = 3.2f,
                color = palette.secondaryMuscle,
                activation = activation
            )

            when {
                isBarbell -> drawBarbell(hand, plateRadius = 11.5f, palette = palette)
                stance == OverheadStance.LANDMINE_STANDING -> drawBarbell(hand, plateRadius = 10.5f, palette = palette, showSleeve = false)
                else -> drawDumbbell(hand, angleRad = 0f, palette = palette, halfSpan = 7.5f)
            }
        }
    }

    private fun DrawScope.drawFrontOverhead(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val isSeated = stance == OverheadStance.SEATED_DUMBBELL || stance == OverheadStance.SEATED_ARNOLD
        val isUnilateral = stance == OverheadStance.UNILATERAL_STANDING
        val pelvisY = if (isSeated) 102f else 98f
        val leftShoulder = Point2D(146f, 62f)
        val rightShoulder = Point2D(174f, 62f)
        val headCenter = Point2D(160f, 47f)

        val lHandStart = if (stance == OverheadStance.SEATED_ARNOLD) Point2D(150f, 62f) else Point2D(132f, 56f)
        val lHandEnd = Point2D(142f, 24f)
        val rHandStart = when {
            isUnilateral -> Point2D(180f, 94f)
            stance == OverheadStance.SEATED_ARNOLD -> Point2D(170f, 62f)
            else -> Point2D(188f, 56f)
        }
        val rHandEnd = if (isUnilateral) Point2D(180f, 94f) else Point2D(178f, 24f)

        val leftHand = Point2D(lerp(lHandStart.x, lHandEnd.x, clamped), lerp(lHandStart.y, lHandEnd.y, clamped))
        val rightHand = Point2D(lerp(rHandStart.x, rHandEnd.x, clamped), lerp(rHandStart.y, rHandEnd.y, clamped))

        val leftElbow = solveTwoBoneIk(leftShoulder, leftHand, 20f, 19f, bendSign = 1f)
        val rightElbow = if (isUnilateral) {
            Point2D(177f, 78f)
        } else {
            solveTwoBoneIk(rightShoulder, rightHand, 20f, 19f, bendSign = -1f)
        }

        drawVectorExerciseCanvas(
            thumbBounds = ThumbnailBounds(96f, 224f, 18f, 162f),
            mode = mode,
            palette = palette
        ) {
            if (isSeated) {
                drawFlatOrAngledBench(
                    seatStart = Point2D(140f, 102f),
                    seatEnd = Point2D(180f, 102f),
                    backStart = Point2D(152f, 56f),
                    backEnd = Point2D(168f, 102f),
                    floorY = 158f,
                    palette = palette
                )
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(lHandStart, lHandEnd, palette)
                if (!isUnilateral) {
                    drawMotionLineGuide(rHandStart, rHandEnd, palette)
                }
            }

            drawAnatomicalFrontLegs(
                pelvisCenter = Point2D(160f, pelvisY),
                leftHip = Point2D(154f, pelvisY),
                rightHip = Point2D(166f, pelvisY),
                leftKnee = if (isSeated) Point2D(149f, 116f) else Point2D(152f, 125f),
                rightKnee = if (isSeated) Point2D(171f, 116f) else Point2D(168f, 125f),
                leftAnkle = Point2D(149f, 151f),
                rightAnkle = Point2D(171f, 151f),
                isSeated = isSeated,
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
                trapPeakY = 58f,
                palette = palette,
                muscleOverlay = FrontUpperBodyMuscleOverlay.LATERAL_DELTOIDS,
                muscleActivation = activation
            )
            drawDumbbell(leftHand, angleRad = 0f, palette = palette, halfSpan = 7.0f)
            if (!isUnilateral) {
                drawDumbbell(rightHand, angleRad = 0f, palette = palette, halfSpan = 7.0f)
            }
        }
    }
}

internal val overheadPressIllustrations: List<ExerciseVectorIllustration> = listOf(
    OverheadPressSpec("standing_overhead_shoulder_press", OverheadStance.STANDING, isBarbell = true),
    OverheadPressSpec("standing_dumbbell_shoulder_press", OverheadStance.STANDING, isBarbell = false),
    OverheadPressSpec("dumbbell_shoulder_press", OverheadStance.SEATED_DUMBBELL),
    OverheadPressSpec("arnold_press", OverheadStance.SEATED_ARNOLD),
    OverheadPressSpec("machine_shoulder_press", OverheadStance.SEATED_MACHINE, isBarbell = false),
    OverheadPressSpec("smith_machine_shoulder_press", OverheadStance.SMITH_SEATED, isBarbell = true),
    OverheadPressSpec("single_arm_overhead_press", OverheadStance.UNILATERAL_STANDING),
    OverheadPressSpec("landmine_press", OverheadStance.LANDMINE_STANDING)
)

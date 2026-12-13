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
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideArm
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideLeg
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideTorsoAndHead
import com.eugene.lift.ui.components.exerciseillustration.drawBarbell
import com.eugene.lift.ui.components.exerciseillustration.drawDumbbell
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawPivotHub
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawSmithFrame
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk

private enum class FreeRowMode {
    BENT_OVER_BARBELL,
    SMITH_ROW,
    T_BAR_ROW,
    SEAL_ROW,
    BENCH_DUMBBELL_ROW
}

private data class FreeWeightRowSpec(
    override val key: String,
    private val rowMode: FreeRowMode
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
        when (rowMode) {
            FreeRowMode.SEAL_ROW -> drawSealRow(clamped, activation, palette, mode)
            FreeRowMode.BENCH_DUMBBELL_ROW -> drawBenchDumbbellRow(clamped, activation, palette, mode)
            else -> drawStandingBentRow(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawStandingBentRow(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(132f, 96f)
        val shoulder = Point2D(168f, 76f)
        val head = Point2D(179f, 70f)
        val knee = Point2D(146f, 124f)
        val ankle = Point2D(144f, 150f)
        val heel = Point2D(141f, 157f)
        val toe = Point2D(156f, 157f)

        val handStart = Point2D(172f, 118f)
        val handEnd = Point2D(162f, 94f)
        val hand = Point2D(lerp(handStart.x, handEnd.x, clamped), lerp(handStart.y, handEnd.y, clamped))
        val elbow = solveTwoBoneIk(shoulder, hand, 22f, 20f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(82f, 236f, 34f, 162f), mode = mode, palette = palette) {
            if (rowMode == FreeRowMode.SMITH_ROW) {
                drawSmithFrame(railX = hand.x, topY = 36f, bottomY = 156f, palette = palette)
            }
            if (rowMode == FreeRowMode.T_BAR_ROW) {
                val anchor = Point2D(112f, 154f)
                drawLine(palette.machineFrameAccent, anchor.toOffset(), hand.toOffset(), strokeWidth = 3.4f, cap = StrokeCap.Round)
                drawPivotHub(anchor, palette, outerRadius = 4.6f, innerRadius = 2.0f)
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(handStart, handEnd, palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                facingRight = true, palette = palette,
                armHighlight = SideArmMuscleHighlight.BICEPS, activation = activation * 0.5f
            )
            drawStickmanGlowLine(
                Point2D(lerp(hip.x, shoulder.x, 0.28f), lerp(hip.y, shoulder.y, 0.28f) - 2f),
                Point2D(lerp(hip.x, shoulder.x, 0.84f), lerp(hip.y, shoulder.y, 0.84f) - 2f),
                width = 4.6f, color = palette.primaryMuscle, activation = activation
            )
            drawBarbell(hand, plateRadius = 11.5f, palette = palette, showSleeve = rowMode != FreeRowMode.T_BAR_ROW)
        }
    }

    private fun DrawScope.drawSealRow(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(138f, 92f)
        val shoulder = Point2D(176f, 90f)
        val head = Point2D(188f, 88f)
        val knee = Point2D(112f, 94f)
        val ankle = Point2D(90f, 96f)
        val handStart = Point2D(178f, 134f)
        val handEnd = Point2D(176f, 102f)
        val hand = Point2D(lerp(handStart.x, handEnd.x, clamped), lerp(handStart.y, handEnd.y, clamped))
        val elbow = solveTwoBoneIk(shoulder, hand, 22f, 21f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(68f, 236f, 44f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(104f, 98f), Point2D(184f, 96f), floorY = 158f, palette = palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(handStart, handEnd, palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, ankle, Point2D(ankle.x - 4f, ankle.y + 8f),
                elbow, hand, facingRight = true, palette = palette
            )
            drawStickmanGlowLine(Point2D(150f, 87f), Point2D(174f, 86f), 4.6f, palette.primaryMuscle, activation)
            drawBarbell(hand, plateRadius = 11.0f, palette = palette)
        }
    }

    private fun DrawScope.drawBenchDumbbellRow(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(134f, 94f)
        val shoulder = Point2D(172f, 88f)
        val head = Point2D(184f, 86f)
        val benchKnee = Point2D(138f, 118f)
        val benchAnkle = Point2D(116f, 120f)
        val floorKnee = Point2D(144f, 126f)
        val floorAnkle = Point2D(142f, 150f)

        val supportHand = Point2D(178f, 118f)
        val pullStart = Point2D(170f, 126f)
        val pullEnd = Point2D(162f, 98f)
        val pullHand = Point2D(lerp(pullStart.x, pullEnd.x, clamped), lerp(pullStart.y, pullEnd.y, clamped))
        val pullElbow = solveTwoBoneIk(shoulder, pullHand, 21f, 19f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(74f, 236f, 40f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(110f, 122f), Point2D(186f, 122f), floorY = 158f, palette = palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(pullStart, pullEnd, palette)
            }
            drawAnatomicalSideLeg(hip, floorKnee, floorAnkle, Point2D(139f, 157f), Point2D(154f, 157f), true, true, palette)
            drawAnatomicalSideArm(shoulder, Point2D(176f, 103f), supportHand, true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(hip, benchKnee, benchAnkle, benchAnkle, Point2D(benchAnkle.x - 8f, benchAnkle.y + 4f), true, false, palette)
            drawStickmanGlowLine(Point2D(146f, 87f), Point2D(170f, 85f), 4.6f, palette.primaryMuscle, activation)
            drawAnatomicalSideArm(shoulder, pullElbow, pullHand, true, false, palette, SideArmMuscleHighlight.BICEPS, activation * 0.45f)
            drawDumbbell(pullHand, angleRad = 0f, palette = palette, halfSpan = 7.2f)
        }
    }
}

internal val freeWeightRowIllustrations: List<ExerciseVectorIllustration> = listOf(
    FreeWeightRowSpec("barbell_row", FreeRowMode.BENT_OVER_BARBELL),
    FreeWeightRowSpec("underhand_row", FreeRowMode.BENT_OVER_BARBELL),
    FreeWeightRowSpec("smith_machine_row", FreeRowMode.SMITH_ROW),
    FreeWeightRowSpec("t_bar_row", FreeRowMode.T_BAR_ROW),
    FreeWeightRowSpec("seal_row", FreeRowMode.SEAL_ROW),
    FreeWeightRowSpec("dumbbell_row", FreeRowMode.BENCH_DUMBBELL_ROW),
    FreeWeightRowSpec("single_arm_row", FreeRowMode.BENCH_DUMBBELL_ROW)
)

package com.eugene.lift.ui.components.exerciseillustration.rigs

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
import com.eugene.lift.ui.components.exerciseillustration.drawDumbbell
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawPlyoBox
import com.eugene.lift.ui.components.exerciseillustration.drawSmithFrame
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk

private enum class SplitBoxStyle {
    BULGARIAN_DUMBBELL,
    BULGARIAN_SMITH,
    STEP_UP,
    BOX_JUMP
}

private data class SplitBoxSpec(
    override val key: String,
    private val style: SplitBoxStyle
) : ExerciseVectorIllustration {
    override val thumbnailProgress: Float = 0.78f
    override val cycleDurationMs: Int = if (style == SplitBoxStyle.BOX_JUMP) 3000 else 3800

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        when (style) {
            SplitBoxStyle.STEP_UP,
            SplitBoxStyle.BOX_JUMP -> concentricFirstRepTempo(cycleFraction)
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
            SplitBoxStyle.BULGARIAN_DUMBBELL,
            SplitBoxStyle.BULGARIAN_SMITH -> drawBulgarian(clamped, activation, palette, mode)
            SplitBoxStyle.STEP_UP -> drawStepUp(clamped, activation, palette, mode)
            SplitBoxStyle.BOX_JUMP -> drawBoxJump(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawBulgarian(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(154f, lerp(92f, 118f, clamped))
        val shoulder = Point2D(158f, lerp(56f, 84f, clamped))
        val head = Point2D(shoulder.x + 2f, shoulder.y - 13f)

        val frontAnkle = Point2D(186f, 150f)
        val frontKnee = solveTwoBoneIk(hip, frontAnkle, 32f, 30f, bendSign = 1f)
        val rearAnkle = Point2D(112f, 120f)
        val rearKnee = Point2D(lerp(144f, 134f, clamped), lerp(124f, 146f, clamped))

        val isSmith = style == SplitBoxStyle.BULGARIAN_SMITH
        val hand = if (isSmith) Point2D(shoulder.x - 4f, shoulder.y - 1f) else Point2D(hip.x + 4f, hip.y + 8f)
        val elbow = if (isSmith) Point2D(shoulder.x - 10f, shoulder.y + 14f) else Point2D(shoulder.x + 2f, lerp(shoulder.y, hand.y, 0.55f))

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 232f, 24f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(88f, 126f), Point2D(124f, 126f), floorY = 158f, palette = palette)
            if (isSmith) {
                drawSmithFrame(railX = hand.x, topY = 26f, bottomY = 156f, palette = palette)
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(158f, 56f), Point2D(158f, 84f), palette)
            }
            drawAnatomicalSideLeg(hip, rearKnee, rearAnkle, rearAnkle, Point2D(rearAnkle.x - 8f, rearAnkle.y + 4f), true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(
                hip, frontKnee, frontAnkle, Point2D(182f, 157f), Point2D(198f, 157f),
                true, false, palette,
                muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE,
                muscleActivation = activation
            )
            drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
            if (isSmith) {
                drawBarbell(hand, plateRadius = 11.5f, palette = palette)
            } else {
                drawDumbbell(hand, angleRad = 0f, palette = palette, halfSpan = 7.0f)
            }
        }
    }

    private fun DrawScope.drawStepUp(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(lerp(136f, 164f, clamped), lerp(96f, 74f, clamped))
        val shoulder = Point2D(lerp(144f, 166f, clamped), lerp(60f, 40f, clamped))
        val head = Point2D(shoulder.x + 2f, shoulder.y - 13f)

        val leadAnkle = Point2D(172f, 124f)
        val leadKnee = solveTwoBoneIk(hip, leadAnkle, 32f, 30f, bendSign = 1f)
        val trailAnkle = Point2D(lerp(126f, 166f, clamped), lerp(150f, 124f, clamped))
        val trailKnee = solveTwoBoneIk(hip, trailAnkle, 32f, 30f, bendSign = 1f)

        val hand = Point2D(hip.x + 2f, hip.y + 10f)
        val elbow = Point2D(lerp(shoulder.x, hand.x, 0.5f), lerp(shoulder.y, hand.y, 0.5f))

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(86f, 232f, 18f, 162f), mode = mode, palette = palette) {
            drawPlyoBox(left = 156f, top = 128f, width = 46f, height = 28f, palette = palette)
            drawAnatomicalSideLeg(hip, trailKnee, trailAnkle, trailAnkle, Point2D(trailAnkle.x + 10f, trailAnkle.y + 4f), true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(
                hip, leadKnee, leadAnkle, Point2D(168f, 128f), Point2D(184f, 128f),
                true, false, palette,
                muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE,
                muscleActivation = activation
            )
            drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
            drawDumbbell(hand, angleRad = 0f, palette = palette, halfSpan = 6.8f)
        }
    }

    private fun DrawScope.drawBoxJump(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val ankle = Point2D(lerp(116f, 178f, clamped), lerp(150f, 118f, clamped) - kotlin.math.sin(clamped * Math.PI).toFloat() * 18f)
        val hip = Point2D(ankle.x - 10f, ankle.y - 46f)
        val shoulder = Point2D(hip.x + 8f, hip.y - 34f)
        val head = Point2D(shoulder.x + 2f, shoulder.y - 12f)
        val knee = solveTwoBoneIk(hip, ankle, 30f, 29f, bendSign = 1f)
        val hand = Point2D(shoulder.x + lerp(16f, 4f, clamped), shoulder.y + lerp(-6f, 22f, clamped))
        val elbow = Point2D(lerp(shoulder.x, hand.x, 0.5f), lerp(shoulder.y, hand.y, 0.5f) + 4f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 238f, 18f, 162f), mode = mode, palette = palette) {
            drawPlyoBox(left = 160f, top = 122f, width = 52f, height = 34f, palette = palette)
            drawAnatomicalSideLeg(
                Point2D(hip.x + 3f, hip.y - 2f), Point2D(knee.x + 3f, knee.y - 2f), Point2D(ankle.x + 3f, ankle.y - 2f),
                ankle, Point2D(ankle.x + 12f, ankle.y + 5f), true, true, palette
            )
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(
                hip, knee, ankle, Point2D(ankle.x - 3f, ankle.y + 5f), Point2D(ankle.x + 11f, ankle.y + 5f),
                true, false, palette,
                muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE,
                muscleActivation = activation
            )
            drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
        }
    }
}

internal val splitSquatAndBoxIllustrations: List<ExerciseVectorIllustration> = listOf(
    SplitBoxSpec("dumbell_bulgarian_split_squat", SplitBoxStyle.BULGARIAN_DUMBBELL),
    SplitBoxSpec("smith_machine_bulgarian_split_squat", SplitBoxStyle.BULGARIAN_SMITH),
    SplitBoxSpec("step_up", SplitBoxStyle.STEP_UP),
    SplitBoxSpec("box_jump", SplitBoxStyle.BOX_JUMP)
)

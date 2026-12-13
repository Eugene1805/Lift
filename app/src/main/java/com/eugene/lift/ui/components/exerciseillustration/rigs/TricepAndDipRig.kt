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
import com.eugene.lift.ui.components.exerciseillustration.defaultRepTempo
import com.eugene.lift.ui.components.exerciseillustration.drawBarbell
import com.eugene.lift.ui.components.exerciseillustration.drawCableTower
import com.eugene.lift.ui.components.exerciseillustration.drawDashedMotionArc
import com.eugene.lift.ui.components.exerciseillustration.drawDumbbell
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawPullUpBarFrame
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.drawVerticalBarbellPlate
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.rotateAround
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk

private enum class TricepDipMode {
    CABLE_PUSHDOWN,
    OVERHEAD_CABLE,
    OVERHEAD_DUMBBELL,
    OVERHEAD_MACHINE,
    KICKBACK,
    SKULL_CRUSHERS,
    DIPS,
    WEIGHTED_DIPS,
    PUSH_UP
}

private data class TricepDipSpec(
    override val key: String,
    private val triMode: TricepDipMode
) : ExerciseVectorIllustration {
    override val thumbnailProgress: Float = 0.78f
    override val cycleDurationMs: Int = 3400

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        when (triMode) {
            TricepDipMode.SKULL_CRUSHERS,
            TricepDipMode.DIPS,
            TricepDipMode.WEIGHTED_DIPS,
            TricepDipMode.PUSH_UP -> defaultRepTempo(cycleFraction)
            else -> concentricFirstRepTempo(cycleFraction)
        }

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val activation = smoothStep(clamped)
        when (triMode) {
            TricepDipMode.CABLE_PUSHDOWN -> drawCablePushdown(clamped, activation, palette, mode)
            TricepDipMode.OVERHEAD_CABLE,
            TricepDipMode.OVERHEAD_DUMBBELL,
            TricepDipMode.OVERHEAD_MACHINE -> drawOverheadExtension(clamped, activation, palette, mode)
            TricepDipMode.KICKBACK -> drawKickback(clamped, activation, palette, mode)
            TricepDipMode.SKULL_CRUSHERS -> drawSkullCrushers(clamped, activation, palette, mode)
            TricepDipMode.DIPS,
            TricepDipMode.WEIGHTED_DIPS -> drawDips(clamped, activation, palette, mode)
            TricepDipMode.PUSH_UP -> drawPushUp(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawCablePushdown(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(138f, 98f)
        val shoulder = Point2D(142f, 60f)
        val head = Point2D(144f, 47f)
        val knee = Point2D(142f, 125f)
        val ankle = Point2D(140f, 150f)
        val heel = Point2D(137f, 157f)
        val toe = Point2D(152f, 157f)
        val elbow = Point2D(shoulder.x + 6f, shoulder.y + 22f)
        val angleRad = Math.toRadians(lerp(-34f, 68f, clamped).toDouble()).toFloat()
        val hand = rotateAround(Point2D(elbow.x + 20f, elbow.y), elbow, angleRad)
        val pulley = Point2D(206f, 34f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(84f, 246f, 22f, 162f), mode = mode, palette = palette) {
            drawCableTower(222f, 26f, 154f, pulley, stackLift = 16f * clamped, palette = palette)
            drawLine(palette.machineFrameAccent, pulley.toOffset(), hand.toOffset(), strokeWidth = 1.8f)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(elbow, radius = 20f, startAngleDeg = -34f, sweepAngleDeg = 102f, palette = palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                true, palette, armHighlight = SideArmMuscleHighlight.TRICEPS, activation = activation
            )
        }
    }

    private fun DrawScope.drawOverheadExtension(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val isSeated = triMode == TricepDipMode.OVERHEAD_MACHINE
        val hip = if (isSeated) Point2D(136f, 108f) else Point2D(142f, 98f)
        val shoulder = if (isSeated) Point2D(132f, 70f) else Point2D(146f, 60f)
        val head = Point2D(shoulder.x + 2f, shoulder.y - 13f)
        val knee = if (isSeated) Point2D(170f, 110f) else Point2D(150f, 125f)
        val ankle = if (isSeated) Point2D(172f, 149f) else Point2D(148f, 150f)
        val heel = Point2D(ankle.x - 3f, 157f)
        val toe = Point2D(ankle.x + 11f, 157f)

        val elbow = Point2D(shoulder.x + 4f, shoulder.y - 18f)
        val angleRad = Math.toRadians(lerp(-215f, -68f, clamped).toDouble()).toFloat()
        val hand = rotateAround(Point2D(elbow.x + 20f, elbow.y), elbow, angleRad)
        val pulley = Point2D(94f, 62f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(74f, 236f, 18f, 162f), mode = mode, palette = palette) {
            if (triMode == TricepDipMode.OVERHEAD_CABLE) {
                drawCableTower(80f, 34f, 154f, pulley, stackLift = 16f * clamped, palette = palette)
                drawLine(palette.machineFrameAccent, pulley.toOffset(), hand.toOffset(), strokeWidth = 1.8f)
            } else if (isSeated) {
                drawFlatOrAngledBench(Point2D(124f, 112f), Point2D(160f, 114f), Point2D(126f, 110f), Point2D(122f, 66f), 158f, palette)
                drawLine(palette.machineFrameAccent, Offset(110f, 54f), hand.toOffset(), strokeWidth = 2.8f, cap = StrokeCap.Round)
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(elbow, radius = 20f, startAngleDeg = -215f, sweepAngleDeg = 147f, palette = palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                true, palette, armHighlight = SideArmMuscleHighlight.TRICEPS, activation = activation
            )
            if (triMode == TricepDipMode.OVERHEAD_DUMBBELL) {
                drawDumbbell(hand, angleRad = 0f, palette = palette, halfSpan = 6.8f)
            }
        }
    }

    private fun DrawScope.drawKickback(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(134f, 96f)
        val shoulder = Point2D(170f, 78f)
        val head = Point2D(182f, 72f)
        val knee = Point2D(146f, 124f)
        val ankle = Point2D(144f, 150f)
        val heel = Point2D(141f, 157f)
        val toe = Point2D(156f, 157f)

        val elbow = Point2D(shoulder.x - 16f, shoulder.y + 8f)
        val angleRad = Math.toRadians(lerp(94f, 178f, clamped).toDouble()).toFloat()
        val hand = rotateAround(Point2D(elbow.x + 20f, elbow.y), elbow, angleRad)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(80f, 236f, 34f, 162f), mode = mode, palette = palette) {
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(elbow, radius = 20f, startAngleDeg = 94f, sweepAngleDeg = 84f, palette = palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                true, palette, armHighlight = SideArmMuscleHighlight.TRICEPS, activation = activation
            )
            drawDumbbell(hand, angleRad = angleRad, palette = palette, halfSpan = 6.5f)
        }
    }

    private fun DrawScope.drawSkullCrushers(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(154f, 114f)
        val shoulder = Point2D(116f, 114f)
        val head = Point2D(103f, 114f)
        val knee = Point2D(186f, 114f)
        val ankle = Point2D(192f, 149f)
        val heel = Point2D(190f, 156f)
        val toe = Point2D(206f, 156f)

        val elbow = Point2D(shoulder.x + 2f, shoulder.y - 21f)
        val angleRad = Math.toRadians(lerp(-88f, -206f, clamped).toDouble()).toFloat()
        val hand = rotateAround(Point2D(elbow.x + 20f, elbow.y), elbow, angleRad)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(70f, 240f, 44f, 162f), mode = mode, palette = palette) {
            drawFlatOrAngledBench(Point2D(104f, 118f), Point2D(184f, 118f), floorY = 158f, palette = palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(elbow, radius = 20f, startAngleDeg = -206f, sweepAngleDeg = 118f, palette = palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                true, palette, armHighlight = SideArmMuscleHighlight.TRICEPS, activation = activation
            )
            drawBarbell(hand, plateRadius = 9.0f, palette = palette)
        }
    }

    private fun DrawScope.drawDips(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val drop = 20f * clamped
        val hip = Point2D(150f, 92f + drop)
        val shoulder = Point2D(158f, 56f + drop)
        val head = Point2D(161f, 43f + drop)
        val knee = Point2D(148f, 118f + drop * 0.7f)
        val ankle = Point2D(138f, 136f + drop * 0.6f)
        val hand = Point2D(156f, 90f)
        val elbow = solveTwoBoneIk(shoulder, hand, 20f, 19f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(90f, 230f, 22f, 162f), mode = mode, palette = palette) {
            drawPullUpBarFrame(barY = 90f, leftX = 128f, rightX = 186f, floorY = 156f, palette = palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(158f, 56f), Point2D(158f, 76f), palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, ankle, Point2D(ankle.x - 8f, ankle.y + 4f),
                elbow, hand, true, palette,
                armHighlight = SideArmMuscleHighlight.TRICEPS, activation = activation
            )
            drawStickmanGlowLine(Point2D(shoulder.x + 2f, shoulder.y + 6f), Point2D(shoulder.x + 4f, shoulder.y + 16f), 4.0f, palette.secondaryMuscle, activation)
            if (triMode == TricepDipMode.WEIGHTED_DIPS) {
                drawVerticalBarbellPlate(Point2D(hip.x - 2f, hip.y + 14f), radius = 8.5f, palette = palette)
            }
        }
    }

    private fun DrawScope.drawPushUp(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val ankle = Point2D(94f, 148f)
        val heel = Point2D(90f, 140f)
        val toe = Point2D(96f, 155f)
        val hip = Point2D(142f, lerp(124f, 140f, clamped))
        val shoulder = Point2D(186f, lerp(104f, 134f, clamped))
        val head = Point2D(shoulder.x + 12f, shoulder.y - 4f)
        val knee = Point2D(lerp(ankle.x, hip.x, 0.52f), lerp(ankle.y, hip.y, 0.52f))
        val hand = Point2D(192f, 150f)
        val elbow = solveTwoBoneIk(shoulder, hand, 23f, 22f, bendSign = -1f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(68f, 238f, 70f, 162f), mode = mode, palette = palette) {
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(186f, 104f), Point2D(186f, 134f), palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                true, palette, armHighlight = SideArmMuscleHighlight.TRICEPS, activation = activation
            )
            drawStickmanGlowLine(
                Point2D(lerp(hip.x, shoulder.x, 0.70f), lerp(hip.y, shoulder.y, 0.70f) + 3f),
                Point2D(lerp(hip.x, shoulder.x, 0.90f), lerp(hip.y, shoulder.y, 0.90f) + 3f),
                width = 4.2f, color = palette.primaryMuscle, activation = activation
            )
        }
    }
}

internal val tricepAndDipIllustrations: List<ExerciseVectorIllustration> = listOf(
    TricepDipSpec("reverse_grip_tricep_pushdown", TricepDipMode.CABLE_PUSHDOWN),
    TricepDipSpec("single_arm_triceps_extension", TricepDipMode.CABLE_PUSHDOWN),
    TricepDipSpec("tricep_extension", TricepDipMode.OVERHEAD_DUMBBELL),
    TricepDipSpec("overhead_rope_tricep_extension", TricepDipMode.OVERHEAD_CABLE),
    TricepDipSpec("machine_overhead_triceps_extension", TricepDipMode.OVERHEAD_MACHINE),
    TricepDipSpec("tricep_kickback", TricepDipMode.KICKBACK),
    TricepDipSpec("skull_crushers", TricepDipMode.SKULL_CRUSHERS),
    TricepDipSpec("dips", TricepDipMode.DIPS),
    TricepDipSpec("weighted_dips", TricepDipMode.WEIGHTED_DIPS),
    TricepDipSpec("push_up", TricepDipMode.PUSH_UP)
)

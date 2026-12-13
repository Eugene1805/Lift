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
import com.eugene.lift.ui.components.exerciseillustration.defaultRepTempo
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideArm
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideLeg
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideTorsoAndHead
import com.eugene.lift.ui.components.exerciseillustration.drawAngledTrackSled
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk

private data class LegPressSpec(
    override val key: String,
    private val highFoot: Boolean = false,
    private val unilateral: Boolean = false
) : ExerciseVectorIllustration {
    override val thumbnailProgress: Float = 0.72f
    override val cycleDurationMs: Int = 3800

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        defaultRepTempo(cycleFraction)

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val activation = smoothStep(clamped)

        val hip = Point2D(126f, 126f)
        val shoulder = Point2D(98f, 98f)
        val head = Point2D(89f, 89f)
        val hand = Point2D(132f, 134f)
        val elbow = Point2D(112f, 122f)

        val travelX = -26f * clamped
        val travelY = 20f * clamped
        val footTop = Point2D(200f + travelX, 58f + travelY)
        val footBottom = Point2D(212f + travelX, 74f + travelY)
        val anchorFoot = if (highFoot) {
            Point2D(lerp(footTop.x, footBottom.x, 0.25f), lerp(footTop.y, footBottom.y, 0.25f))
        } else {
            Point2D(lerp(footTop.x, footBottom.x, 0.65f), lerp(footTop.y, footBottom.y, 0.65f))
        }
        val ankle = Point2D(anchorFoot.x - 4f, anchorFoot.y + 2f)
        val heel = Point2D(anchorFoot.x - 2f, anchorFoot.y + 6f)
        val toe = Point2D(anchorFoot.x + 5f, anchorFoot.y - 6f)
        val knee = solveTwoBoneIk(hip, ankle, upperLength = 42f, lowerLength = 40f, bendSign = 1f)

        val highlight = if (highFoot) {
            SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE
        } else {
            SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE
        }

        drawVectorExerciseCanvas(
            thumbBounds = ThumbnailBounds(68f, 246f, 34f, 162f),
            mode = mode,
            palette = palette
        ) {
            drawLine(palette.machineFrame, Offset(82f, 154f), Offset(228f, 154f), strokeWidth = 5.0f, cap = StrokeCap.Round)
            drawAngledTrackSled(
                trackStart = Point2D(150f, 108f),
                trackEnd = Point2D(222f, 52f),
                carriageCenter = Point2D(footTop.x + 12f, footTop.y - 4f),
                plateRadius = 11.5f,
                palette = palette
            )
            // Backrest & seat pad
            drawLine(palette.machinePad, Offset(90f, 94f), Offset(124f, 130f), strokeWidth = 8.2f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(124f, 130f), Offset(148f, 132f), strokeWidth = 7.4f, cap = StrokeCap.Round)
            // Footplate
            drawLine(palette.machinePad, footTop.toOffset(), footBottom.toOffset(), strokeWidth = 7.2f, cap = StrokeCap.Round)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(206f, 66f), Point2D(180f, 86f), palette)
            }

            if (unilateral) {
                drawAnatomicalSideLeg(
                    hip = Point2D(hip.x + 3f, hip.y - 2f),
                    knee = Point2D(hip.x + 16f, hip.y + 6f),
                    ankle = Point2D(hip.x + 18f, hip.y + 22f),
                    heel = Point2D(hip.x + 16f, hip.y + 26f),
                    toe = Point2D(hip.x + 26f, hip.y + 26f),
                    facingRight = true,
                    isFarLeg = true,
                    palette = palette
                )
            } else {
                drawAnatomicalSideLeg(
                    Point2D(hip.x + 3f, hip.y - 2f),
                    Point2D(knee.x + 3f, knee.y - 2f),
                    Point2D(ankle.x + 3f, ankle.y - 2f),
                    Point2D(heel.x + 3f, heel.y - 2f),
                    Point2D(toe.x + 3f, toe.y - 2f),
                    facingRight = true,
                    isFarLeg = true,
                    palette = palette
                )
            }
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, facingRight = true, palette = palette)
            drawAnatomicalSideLeg(
                hip = hip, knee = knee, ankle = ankle, heel = heel, toe = toe,
                facingRight = true, isFarLeg = false, palette = palette,
                muscleHighlight = highlight, muscleActivation = activation
            )
            drawAnatomicalSideArm(shoulder, elbow, hand, facingRight = true, isFarArm = false, palette = palette)
        }
    }
}

internal val legPressIllustrations: List<ExerciseVectorIllustration> = listOf(
    LegPressSpec("leg_press"),
    LegPressSpec("narrow_leg_press"),
    LegPressSpec("wide_leg_press"),
    LegPressSpec("high_foot_leg_press", highFoot = true),
    LegPressSpec("single_leg_press", unilateral = true)
)

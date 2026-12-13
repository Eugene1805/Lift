package com.eugene.lift.ui.components.exerciseillustration.rigs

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
import com.eugene.lift.ui.components.exerciseillustration.drawAngledTrackSled
import com.eugene.lift.ui.components.exerciseillustration.drawBarbell
import com.eugene.lift.ui.components.exerciseillustration.drawDumbbell
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawSmithFrame
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk

private enum class SquatStyle {
    BACK_BARBELL,
    FRONT_BARBELL,
    PAUSED_BARBELL,
    GOBLET_DUMBBELL,
    SMITH_BARBELL,
    JUMP_BODYWEIGHT,
    SISSY_SQUAT,
    PISTOL_SQUAT,
    HACK_SQUAT
}

private data class StandingSquatSpec(
    override val key: String,
    private val style: SquatStyle
) : ExerciseVectorIllustration {
    override val thumbnailProgress: Float = if (style == SquatStyle.JUMP_BODYWEIGHT) 0.80f else 0.74f
    override val cycleDurationMs: Int = if (style == SquatStyle.PAUSED_BARBELL) 4400 else 3800

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        when (style) {
            SquatStyle.JUMP_BODYWEIGHT -> concentricFirstRepTempo(cycleFraction)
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
            SquatStyle.HACK_SQUAT -> drawHackSquat(clamped, activation, palette, mode)
            SquatStyle.PISTOL_SQUAT -> drawPistolSquat(clamped, activation, palette, mode)
            SquatStyle.SISSY_SQUAT -> drawSissySquat(clamped, activation, palette, mode)
            else -> drawStandardSquat(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawStandardSquat(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val jumpLift = if (style == SquatStyle.JUMP_BODYWEIGHT) (1f - clamped) * 14f else 0f
        val squatDepth = if (style == SquatStyle.JUMP_BODYWEIGHT) clamped * 0.72f else clamped

        val ankle = Point2D(164f, 150f - jumpLift)
        val heel = Point2D(160f, 157f - jumpLift)
        val toe = Point2D(176f, 157f - jumpLift)
        val hip = Point2D(lerp(156f, 134f, squatDepth), lerp(92f, 118f, squatDepth) - jumpLift)
        val shoulder = Point2D(lerp(158f, 150f, squatDepth), lerp(54f, 82f, squatDepth) - jumpLift)
        val head = Point2D(shoulder.x + 2f, shoulder.y - 13f)
        val knee = solveTwoBoneIk(hip, ankle, upperLength = 32f, lowerLength = 31f, bendSign = 1f)

        val hand = when (style) {
            SquatStyle.FRONT_BARBELL -> Point2D(shoulder.x + 7f, shoulder.y - 1f)
            SquatStyle.GOBLET_DUMBBELL -> Point2D(shoulder.x + 12f, shoulder.y + 8f)
            SquatStyle.JUMP_BODYWEIGHT -> Point2D(lerp(shoulder.x + 4f, shoulder.x + 18f, squatDepth), lerp(shoulder.y + 22f, shoulder.y + 12f, squatDepth))
            else -> Point2D(shoulder.x - 5f, shoulder.y - 2f)
        }
        val elbow = when (style) {
            SquatStyle.FRONT_BARBELL -> Point2D(shoulder.x + 18f, shoulder.y + 2f)
            SquatStyle.GOBLET_DUMBBELL -> Point2D(shoulder.x + 6f, shoulder.y + 16f)
            SquatStyle.JUMP_BODYWEIGHT -> Point2D(shoulder.x - 2f, shoulder.y + 16f)
            else -> Point2D(shoulder.x - 10f, shoulder.y + 14f)
        }

        drawVectorExerciseCanvas(
            thumbBounds = ThumbnailBounds(90f, 230f, 20f, 162f),
            mode = mode,
            palette = palette
        ) {
            if (style == SquatStyle.SMITH_BARBELL) {
                drawSmithFrame(railX = hand.x, topY = 26f, bottomY = 156f, palette = palette)
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(156f, 52f), Point2D(146f, 80f), palette)
            }
            drawSideStickmanBody(
                hip = hip, shoulder = shoulder, head = head,
                knee = knee, ankle = ankle, heel = heel, toe = toe,
                elbow = elbow, hand = hand,
                facingRight = true,
                palette = palette,
                legHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE,
                activation = activation
            )
            when (style) {
                SquatStyle.GOBLET_DUMBBELL -> drawDumbbell(hand, angleRad = 1.57f, palette = palette, halfSpan = 6.5f)
                SquatStyle.JUMP_BODYWEIGHT -> Unit
                else -> drawBarbell(hand, plateRadius = 12.5f, palette = palette)
            }
        }
    }

    private fun DrawScope.drawPistolSquat(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val ankle = Point2D(158f, 150f)
        val heel = Point2D(154f, 157f)
        val toe = Point2D(170f, 157f)
        val hip = Point2D(lerp(156f, 134f, clamped), lerp(94f, 126f, clamped))
        val shoulder = Point2D(lerp(158f, 148f, clamped), lerp(56f, 92f, clamped))
        val head = Point2D(shoulder.x + 2f, shoulder.y - 13f)
        val knee = solveTwoBoneIk(hip, ankle, 32f, 30f, bendSign = 1f)
        val freeKnee = Point2D(hip.x + 26f, hip.y + lerp(26f, 4f, clamped))
        val freeAnkle = Point2D(hip.x + 50f, hip.y + lerp(50f, 6f, clamped))
        val hand = Point2D(shoulder.x + 26f, shoulder.y + 4f)
        val elbow = Point2D(lerp(shoulder.x, hand.x, 0.5f), lerp(shoulder.y, hand.y, 0.5f) + 2f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(88f, 232f, 22f, 162f), mode = mode, palette = palette) {
            drawAnatomicalSideLeg(hip, freeKnee, freeAnkle, freeAnkle, Point2D(freeAnkle.x + 8f, freeAnkle.y), true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(hip, knee, ankle, heel, toe, true, false, palette, muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE, muscleActivation = activation)
            drawAnatomicalSideArm(shoulder, elbow, hand, true, false, palette)
        }
    }

    private fun DrawScope.drawSissySquat(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val ankle = Point2D(152f, 148f)
        val heel = Point2D(146f, 150f - clamped * 6f)
        val toe = Point2D(164f, 157f)
        val knee = Point2D(lerp(156f, 182f, clamped), lerp(118f, 130f, clamped))
        val hip = Point2D(lerp(150f, 144f, clamped), lerp(90f, 108f, clamped))
        val shoulder = Point2D(lerp(150f, 114f, clamped), lerp(54f, 84f, clamped))
        val head = Point2D(lerp(151f, 102f, clamped), lerp(41f, 76f, clamped))
        val hand = Point2D(lerp(154f, 136f, clamped), lerp(82f, 104f, clamped))
        val elbow = Point2D(lerp(shoulder.x, hand.x, 0.5f), lerp(shoulder.y, hand.y, 0.5f) + 4f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(82f, 226f, 22f, 162f), mode = mode, palette = palette) {
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                facingRight = true,
                palette = palette,
                legHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE,
                activation = activation
            )
        }
    }

    private fun DrawScope.drawHackSquat(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val travelX = -22f * clamped
        val travelY = 26f * clamped
        val hip = Point2D(138f + travelX, 88f + travelY)
        val shoulder = Point2D(120f + travelX, 54f + travelY)
        val head = Point2D(116f + travelX, 41f + travelY)
        val ankle = Point2D(186f, 132f)
        val heel = Point2D(184f, 140f)
        val toe = Point2D(196f, 128f)
        val knee = solveTwoBoneIk(hip, ankle, 36f, 34f, bendSign = 1f)
        val hand = Point2D(shoulder.x + 12f, shoulder.y - 2f)
        val elbow = Point2D(shoulder.x + 4f, shoulder.y + 14f)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(68f, 238f, 20f, 162f), mode = mode, palette = palette) {
            drawLine(palette.machineFrame, Offset(74f, 154f), Offset(228f, 154f), strokeWidth = 5.0f, cap = StrokeCap.Round)
            drawAngledTrackSled(
                trackStart = Point2D(92f, 30f),
                trackEnd = Point2D(174f, 154f),
                carriageCenter = Point2D(118f + travelX, 46f + travelY),
                plateRadius = 11.5f,
                palette = palette
            )
            // Footplate
            drawLine(palette.machinePad, Offset(180f, 144f), Offset(202f, 120f), strokeWidth = 7.0f, cap = StrokeCap.Round)
            // Moving back pad
            drawLine(palette.machinePad, Offset(shoulder.x - 6f, shoulder.y), Offset(hip.x - 6f, hip.y), strokeWidth = 8.2f, cap = StrokeCap.Round)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(Point2D(120f, 54f), Point2D(98f, 80f), palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                facingRight = true,
                palette = palette,
                legHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE,
                activation = activation
            )
        }
    }
}

internal val standingSquatIllustrations: List<ExerciseVectorIllustration> = listOf(
    StandingSquatSpec("back_squat", SquatStyle.BACK_BARBELL),
    StandingSquatSpec("front_squat", SquatStyle.FRONT_BARBELL),
    StandingSquatSpec("paused_squat", SquatStyle.PAUSED_BARBELL),
    StandingSquatSpec("goblet_squat", SquatStyle.GOBLET_DUMBBELL),
    StandingSquatSpec("smith_machine_back_squat", SquatStyle.SMITH_BARBELL),
    StandingSquatSpec("jump_squat", SquatStyle.JUMP_BODYWEIGHT),
    StandingSquatSpec("sissy_squat", SquatStyle.SISSY_SQUAT),
    StandingSquatSpec("pistol_squat", SquatStyle.PISTOL_SQUAT),
    StandingSquatSpec("hack_squat", SquatStyle.HACK_SQUAT)
)

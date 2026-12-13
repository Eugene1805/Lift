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
import com.eugene.lift.ui.components.exerciseillustration.drawCableTower
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawMotionLineGuide
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk

private enum class SeatedRowVariant {
    CHEST_SUPPORTED,
    CABLE_SEATED
}

private data class SeatedMachineRowSpec(
    override val key: String,
    private val variant: SeatedRowVariant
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

        val isCable = variant == SeatedRowVariant.CABLE_SEATED
        val hip = if (isCable) Point2D(124f, 128f) else Point2D(128f, 112f)
        val shoulder = if (isCable) Point2D(120f, 92f) else Point2D(134f, 76f)
        val head = Point2D(shoulder.x + 2f, shoulder.y - 13f)
        val knee = if (isCable) Point2D(158f, 134f) else Point2D(164f, 116f)
        val ankle = if (isCable) Point2D(190f, 132f) else Point2D(166f, 150f)
        val heel = Point2D(ankle.x - 2f, ankle.y + 6f)
        val toe = Point2D(ankle.x + 8f, ankle.y + 4f)

        val handStart = Point2D(shoulder.x + 42f, shoulder.y + 10f)
        val handEnd = Point2D(shoulder.x + 14f, shoulder.y + 18f)
        val hand = Point2D(lerp(handStart.x, handEnd.x, clamped), lerp(handStart.y, handEnd.y, clamped))
        val elbow = solveTwoBoneIk(shoulder, hand, 22f, 20f, bendSign = -1f)
        val pulley = Point2D(206f, hand.y)

        drawVectorExerciseCanvas(thumbBounds = ThumbnailBounds(74f, 246f, 26f, 162f), mode = mode, palette = palette) {
            if (isCable) {
                drawCableTower(224f, 34f, 154f, pulley, stackLift = 16f * clamped, palette = palette)
                drawFlatOrAngledBench(Point2D(106f, 134f), Point2D(160f, 134f), floorY = 158f, palette = palette)
                drawLine(palette.machinePad, Offset(190f, 132f), Offset(198f, 146f), strokeWidth = 5.4f, cap = StrokeCap.Round)
                drawLine(palette.machineFrameAccent, pulley.toOffset(), hand.toOffset(), strokeWidth = 1.8f)
            } else {
                drawFlatOrAngledBench(Point2D(114f, 116f), Point2D(148f, 116f), floorY = 158f, palette = palette)
                // Chest support pad & vertical post
                drawLine(palette.machineFrame, Offset(152f, 78f), Offset(152f, 154f), strokeWidth = 4.2f, cap = StrokeCap.Round)
                drawLine(palette.machinePad, Offset(148f, 76f), Offset(144f, 96f), strokeWidth = 7.4f, cap = StrokeCap.Round)
                drawLine(palette.machineFrameAccent, Offset(192f, 88f), hand.toOffset(), strokeWidth = 3.2f, cap = StrokeCap.Round)
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(handStart, handEnd, palette)
            }
            drawSideStickmanBody(
                hip, shoulder, head, knee, ankle, heel, toe, elbow, hand,
                facingRight = true, palette = palette,
                armHighlight = SideArmMuscleHighlight.BICEPS, activation = activation * 0.45f
            )
            drawStickmanGlowLine(
                Point2D(lerp(hip.x, shoulder.x, 0.30f) - 2.5f, lerp(hip.y, shoulder.y, 0.30f)),
                Point2D(lerp(hip.x, shoulder.x, 0.85f) - 2.5f, lerp(hip.y, shoulder.y, 0.85f)),
                width = 4.6f, color = palette.primaryMuscle, activation = activation
            )
        }
    }
}

internal val seatedMachineRowIllustrations: List<ExerciseVectorIllustration> = listOf(
    SeatedMachineRowSpec("chest_supported_row", SeatedRowVariant.CHEST_SUPPORTED),
    SeatedMachineRowSpec("machine_chest_supported_row", SeatedRowVariant.CHEST_SUPPORTED),
    SeatedMachineRowSpec("cable_row", SeatedRowVariant.CABLE_SEATED),
    SeatedMachineRowSpec("wide_grip_row", SeatedRowVariant.CABLE_SEATED)
)

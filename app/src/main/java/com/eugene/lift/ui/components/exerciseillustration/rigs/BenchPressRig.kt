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
import com.eugene.lift.ui.components.exerciseillustration.defaultRepTempo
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
import com.eugene.lift.ui.components.exerciseillustration.rotateAround
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk
import kotlin.math.cos
import kotlin.math.sin

private enum class BenchAngleMode {
    FLAT,
    INCLINE,
    DECLINE
}

private enum class BenchImplement {
    BARBELL,
    DUMBBELL,
    SMITH,
    CLOSE_GRIP_BARBELL
}

private data class BenchPressSpec(
    override val key: String,
    private val angleMode: BenchAngleMode,
    private val implement: BenchImplement
) : ExerciseVectorIllustration {
    override val thumbnailProgress: Float = 0.72f
    override val cycleDurationMs: Int = 3600

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val activation = smoothStep(clamped)
        val benchTiltDeg = when (angleMode) {
            BenchAngleMode.FLAT -> 0f
            BenchAngleMode.INCLINE -> 28f
            BenchAngleMode.DECLINE -> -16f
        }
        val tiltRad = Math.toRadians(benchTiltDeg.toDouble()).toFloat()
        val hip = Point2D(152f, 114f)
        val torsoDir = Point2D(-cos(tiltRad), -sin(tiltRad))
        val upNormal = Point2D(-torsoDir.y, torsoDir.x)
        val shoulder = Point2D(hip.x + torsoDir.x * 38f, hip.y + torsoDir.y * 38f)
        val head = Point2D(shoulder.x + torsoDir.x * 13f, shoulder.y + torsoDir.y * 13f)

        val seatStart = Point2D(146f, 118f)
        val seatEnd = Point2D(176f, 118f)
        val backEnd = Point2D(shoulder.x - torsoDir.x * 4f - upNormal.x * 5f, shoulder.y - torsoDir.y * 4f - upNormal.y * 5f)
        val knee = Point2D(186f, 114f)
        val ankle = Point2D(192f, 149f)
        val heel = Point2D(190f, 156f)
        val toe = Point2D(206f, 156f)

        val pressStart = Point2D(shoulder.x + 1f, shoulder.y - 42f)
        val pressBottom = Point2D(shoulder.x + torsoDir.x * -8f, shoulder.y - 16f)
        val hand = Point2D(lerp(pressStart.x, pressBottom.x, clamped), lerp(pressStart.y, pressBottom.y, clamped))
        val elbow = solveTwoBoneIk(shoulder, hand, 22f, 21f, bendSign = -1f)

        val bounds = ThumbnailBounds(72f, 240f, 38f, 162f)
        drawVectorExerciseCanvas(thumbBounds = bounds, mode = mode, palette = palette) {
            if (implement == BenchImplement.SMITH) {
                drawSmithFrame(railX = hand.x, topY = 30f, bottomY = 156f, palette = palette)
            }
            drawFlatOrAngledBench(
                seatStart = seatStart,
                seatEnd = seatEnd,
                backStart = Point2D(150f, 118f),
                backEnd = backEnd,
                floorY = 158f,
                palette = palette
            )
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(pressStart, pressBottom, palette)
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

            // Chest / triceps glow on pressed upper torso & upper arm
            val chestMidA = Point2D(lerp(hip.x, shoulder.x, 0.78f) + upNormal.x * 3.5f, lerp(hip.y, shoulder.y, 0.78f) + upNormal.y * 3.5f)
            val chestMidB = Point2D(lerp(hip.x, shoulder.x, 0.94f) + upNormal.x * 3.5f, lerp(hip.y, shoulder.y, 0.94f) + upNormal.y * 3.5f)
            val chestColor = if (implement == BenchImplement.CLOSE_GRIP_BARBELL) palette.secondaryMuscle else palette.primaryMuscle
            val armColor = if (implement == BenchImplement.CLOSE_GRIP_BARBELL) palette.primaryMuscle else palette.secondaryMuscle
            drawStickmanGlowLine(chestMidA, chestMidB, width = 4.2f, color = chestColor, activation = activation)
            drawStickmanGlowLine(
                Point2D(lerp(shoulder.x, elbow.x, 0.22f), lerp(shoulder.y, elbow.y, 0.22f)),
                Point2D(lerp(shoulder.x, elbow.x, 0.74f), lerp(shoulder.y, elbow.y, 0.74f)),
                width = 3.2f,
                color = armColor,
                activation = activation
            )

            when (implement) {
                BenchImplement.DUMBBELL -> drawDumbbell(center = hand, angleRad = 0f, palette = palette, halfSpan = 8.5f)
                BenchImplement.BARBELL,
                BenchImplement.CLOSE_GRIP_BARBELL,
                BenchImplement.SMITH -> drawBarbell(barPos = hand, plateRadius = 11.5f, palette = palette)
            }
        }
    }
}

private object SeatedChestPressMachineIllustration : ExerciseVectorIllustration {
    override val key: String = "chest_press_machine"
    override val thumbnailProgress: Float = 0.72f
    override val cycleDurationMs: Int = 3600

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        defaultRepTempo(cycleFraction)

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val pivot = Point2D(126f, 44f)
        val hip = Point2D(138f, 108f)
        val shoulder = Point2D(132f, 70f)
        val head = Point2D(134f, 54f)
        val knee = Point2D(176f, 112f)
        val ankle = Point2D(180f, 149f)
        val heel = Point2D(177f, 156f)
        val toe = Point2D(192f, 156f)

        val handleExtended = Point2D(184f, 74f)
        val handleAngle = Math.toRadians((-18f * clamped).toDouble()).toFloat()
        val handle = rotateAround(handleExtended, pivot, handleAngle)
        val elbow = solveTwoBoneIk(shoulder, handle, 24f, 22f, bendSign = -1f)
        val stackLift = 16f * (1f - clamped)

        drawVectorExerciseCanvas(
            thumbBounds = ThumbnailBounds(80f, 240f, 26f, 162f),
            mode = mode,
            palette = palette
        ) {
            drawLine(palette.machineFrame, Offset(92f, 154f), Offset(214f, 154f), strokeWidth = 5.0f, cap = StrokeCap.Round)
            drawLine(palette.machineFrame, Offset(122f, 36f), Offset(122f, 154f), strokeWidth = 4.6f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(125f, 64f), Offset(132f, 106f), strokeWidth = 8.0f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(132f, 110f), Offset(166f, 114f), strokeWidth = 7.6f, cap = StrokeCap.Round)

            // Moving weight stack in rear column
            for (i in 0..3) {
                drawLine(
                    color = palette.weightPlate,
                    start = Offset(98f, 92f - stackLift + i * 5.2f),
                    end = Offset(114f, 92f - stackLift + i * 5.2f),
                    strokeWidth = 3.8f,
                    cap = StrokeCap.Round
                )
            }
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawMotionLineGuide(handleExtended, rotateAround(handleExtended, pivot, Math.toRadians(-18.0).toFloat()), palette)
            }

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
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, facingRight = true, palette = palette)
            drawAnatomicalSideLeg(hip, knee, ankle, heel, toe, facingRight = true, isFarLeg = false, palette = palette)
            drawLine(palette.machineFrameAccent, pivot.toOffset(), handle.toOffset(), strokeWidth = 4.2f, cap = StrokeCap.Round)
            drawAnatomicalSideArm(
                shoulder = shoulder,
                elbow = elbow,
                hand = handle,
                facingRight = true,
                isFarArm = false,
                palette = palette,
                muscleHighlight = SideArmMuscleHighlight.UPPER_CHEST_AND_ARM,
                muscleActivation = 1f - smoothStep(clamped)
            )
            drawPivotHub(pivot, palette, outerRadius = 5.2f, innerRadius = 2.6f)
        }
    }
}

internal val benchPressIllustrations: List<ExerciseVectorIllustration> = listOf(
    BenchPressSpec("bench_press", BenchAngleMode.FLAT, BenchImplement.BARBELL),
    BenchPressSpec("incline_bench_press", BenchAngleMode.INCLINE, BenchImplement.BARBELL),
    BenchPressSpec("decline_bench", BenchAngleMode.DECLINE, BenchImplement.BARBELL),
    BenchPressSpec("close_grip_bench", BenchAngleMode.FLAT, BenchImplement.CLOSE_GRIP_BARBELL),
    BenchPressSpec("dumbbell_chest_press", BenchAngleMode.FLAT, BenchImplement.DUMBBELL),
    BenchPressSpec("incline_dumbbell_chest_press", BenchAngleMode.INCLINE, BenchImplement.DUMBBELL),
    BenchPressSpec("decline_dumbbell_chest_press", BenchAngleMode.DECLINE, BenchImplement.DUMBBELL),
    BenchPressSpec("smith_machine_flat_chest_press", BenchAngleMode.FLAT, BenchImplement.SMITH),
    BenchPressSpec("smith_machine_incline_chest_press", BenchAngleMode.INCLINE, BenchImplement.SMITH),
    BenchPressSpec("smith_machine_decline_bench", BenchAngleMode.DECLINE, BenchImplement.SMITH),
    SeatedChestPressMachineIllustration
)

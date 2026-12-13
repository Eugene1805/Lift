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
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideArm
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideLeg
import com.eugene.lift.ui.components.exerciseillustration.drawAnatomicalSideTorsoAndHead
import com.eugene.lift.ui.components.exerciseillustration.drawCableTower
import com.eugene.lift.ui.components.exerciseillustration.drawDashedMotionArc
import com.eugene.lift.ui.components.exerciseillustration.drawDumbbell
import com.eugene.lift.ui.components.exerciseillustration.drawFlatOrAngledBench
import com.eugene.lift.ui.components.exerciseillustration.drawPivotHub
import com.eugene.lift.ui.components.exerciseillustration.drawSideStickmanBody
import com.eugene.lift.ui.components.exerciseillustration.drawStickmanGlowLine
import com.eugene.lift.ui.components.exerciseillustration.drawVectorExerciseCanvas
import com.eugene.lift.ui.components.exerciseillustration.lerp
import com.eugene.lift.ui.components.exerciseillustration.rotateAround
import com.eugene.lift.ui.components.exerciseillustration.smoothStep
import com.eugene.lift.ui.components.exerciseillustration.solveTwoBoneIk

private enum class FlyPulloverMode {
    DUMBBELL_FLY,
    DUAL_CABLE_FLY,
    PECTORAL_DECK,
    DUMBBELL_PULLOVER,
    MACHINE_PULLOVER,
    CABLE_PULLOVER
}

private data class FlyPulloverSpec(
    override val key: String,
    private val modeType: FlyPulloverMode,
    private val pulleyY: Float = 72f,
    private val targetY: Float = 84f,
    private val isRopeOrLatFocus: Boolean = false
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
        when (modeType) {
            FlyPulloverMode.DUAL_CABLE_FLY,
            FlyPulloverMode.PECTORAL_DECK -> drawFrontFly(clamped, activation, palette, mode)
            FlyPulloverMode.DUMBBELL_FLY -> drawSupineDumbbellFly(clamped, activation, palette, mode)
            FlyPulloverMode.DUMBBELL_PULLOVER -> drawSupinePullover(clamped, activation, palette, mode)
            FlyPulloverMode.MACHINE_PULLOVER -> drawSeatedMachinePullover(clamped, activation, palette, mode)
            FlyPulloverMode.CABLE_PULLOVER -> drawStandingCablePullover(clamped, activation, palette, mode)
        }
    }

    private fun DrawScope.drawFrontFly(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val isMachine = modeType == FlyPulloverMode.PECTORAL_DECK
        val pelvisY = if (isMachine) 102f else 98f
        val leftShoulder = Point2D(146f, 62f)
        val rightShoulder = Point2D(174f, 62f)
        val headCenter = Point2D(160f, 47f)

        val openLeft = Point2D(114f, 68f)
        val closeLeft = Point2D(156f, targetY)
        val openRight = Point2D(206f, 68f)
        val closeRight = Point2D(164f, targetY)
        val leftHand = Point2D(lerp(openLeft.x, closeLeft.x, clamped), lerp(openLeft.y, closeLeft.y, clamped))
        val rightHand = Point2D(lerp(openRight.x, closeRight.x, clamped), lerp(openRight.y, closeRight.y, clamped))
        val leftElbow = Point2D(lerp(leftShoulder.x, leftHand.x, 0.54f) - 2f, lerp(leftShoulder.y, leftHand.y, 0.54f) + 2f)
        val rightElbow = Point2D(lerp(rightShoulder.x, rightHand.x, 0.54f) + 2f, lerp(rightShoulder.y, rightHand.y, 0.54f) + 2f)

        drawVectorExerciseCanvas(
            thumbBounds = ThumbnailBounds(72f, 248f, 24f, 162f),
            mode = mode,
            palette = palette
        ) {
            if (isMachine) {
                drawFlatOrAngledBench(
                    seatStart = Point2D(140f, 102f),
                    seatEnd = Point2D(180f, 102f),
                    backStart = Point2D(148f, 56f),
                    backEnd = Point2D(172f, 102f),
                    floorY = 158f,
                    palette = palette
                )
            } else {
                drawCableTower(62f, 34f, 154f, Point2D(62f, pulleyY), stackLift = 12f * clamped, palette = palette, stackWidth = 14f)
                drawCableTower(258f, 34f, 154f, Point2D(258f, pulleyY), stackLift = 12f * clamped, palette = palette, stackWidth = 14f)
                drawLine(palette.machineFrameAccent, Offset(62f, pulleyY), leftHand.toOffset(), strokeWidth = 1.6f)
                drawLine(palette.machineFrameAccent, Offset(258f, pulleyY), rightHand.toOffset(), strokeWidth = 1.6f)
            }

            drawAnatomicalFrontLegs(
                pelvisCenter = Point2D(160f, pelvisY),
                leftHip = Point2D(154f, pelvisY),
                rightHip = Point2D(166f, pelvisY),
                leftKnee = if (isMachine) Point2D(149f, 116f) else Point2D(152f, 125f),
                rightKnee = if (isMachine) Point2D(171f, 116f) else Point2D(168f, 125f),
                leftAnkle = Point2D(149f, 151f),
                rightAnkle = Point2D(171f, 151f),
                isSeated = isMachine,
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
                muscleActivation = activation * 0.45f
            )
            // Chest pec glow lines in front of torso
            drawStickmanGlowLine(Point2D(149f, 70f), Point2D(158f, 74f), 4.8f, palette.primaryMuscle, activation)
            drawStickmanGlowLine(Point2D(162f, 74f), Point2D(171f, 70f), 4.8f, palette.primaryMuscle, activation)
        }
    }

    private fun DrawScope.drawSupineDumbbellFly(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(152f, 114f)
        val shoulder = Point2D(114f, 114f)
        val head = Point2D(101f, 114f)
        val knee = Point2D(186f, 114f)
        val ankle = Point2D(192f, 149f)
        val heel = Point2D(190f, 156f)
        val toe = Point2D(206f, 156f)

        val handOpen = Point2D(114f, 102f)
        val handClosed = Point2D(116f, 72f)
        val hand = Point2D(lerp(handOpen.x, handClosed.x, clamped), lerp(handOpen.y, handClosed.y, clamped))
        val elbow = Point2D(lerp(shoulder.x, hand.x, 0.55f) - 4f, lerp(shoulder.y, hand.y, 0.55f) + 3f)

        drawVectorExerciseCanvas(
            thumbBounds = ThumbnailBounds(72f, 240f, 44f, 162f),
            mode = mode,
            palette = palette
        ) {
            drawFlatOrAngledBench(
                seatStart = Point2D(102f, 118f),
                seatEnd = Point2D(182f, 118f),
                floorY = 158f,
                palette = palette
            )
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(shoulder, radius = 36f, startAngleDeg = -96f, sweepAngleDeg = 76f, palette = palette)
            }
            drawSideStickmanBody(
                hip = hip, shoulder = shoulder, head = head,
                knee = knee, ankle = ankle, heel = heel, toe = toe,
                elbow = elbow, hand = hand,
                facingRight = true,
                palette = palette,
                activation = activation
            )
            drawStickmanGlowLine(Point2D(116f, 109f), Point2D(128f, 109f), 4.4f, palette.primaryMuscle, activation)
            drawDumbbell(hand, angleRad = 0f, palette = palette, halfSpan = 8.0f)
        }
    }

    private fun DrawScope.drawSupinePullover(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(158f, 114f)
        val shoulder = Point2D(120f, 114f)
        val head = Point2D(107f, 114f)
        val knee = Point2D(188f, 114f)
        val ankle = Point2D(194f, 149f)
        val heel = Point2D(192f, 156f)
        val toe = Point2D(208f, 156f)

        val angleRad = Math.toRadians(lerp(-85f, -155f, 1f - clamped).toDouble()).toFloat()
        val hand = rotateAround(Point2D(shoulder.x + 38f, shoulder.y), shoulder, angleRad)
        val elbow = Point2D(lerp(shoulder.x, hand.x, 0.52f), lerp(shoulder.y, hand.y, 0.52f) - 2f)

        drawVectorExerciseCanvas(
            thumbBounds = ThumbnailBounds(66f, 240f, 44f, 162f),
            mode = mode,
            palette = palette
        ) {
            drawFlatOrAngledBench(Point2D(108f, 118f), Point2D(184f, 118f), floorY = 158f, palette = palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(shoulder, radius = 38f, startAngleDeg = -155f, sweepAngleDeg = 70f, palette = palette)
            }
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, heel, toe, elbow, hand, true, palette, activation = activation)
            drawStickmanGlowLine(Point2D(124f, 112f), Point2D(142f, 112f), 4.4f, palette.primaryMuscle, activation)
            drawDumbbell(hand, angleRad = 0f, palette = palette, halfSpan = 8.0f)
        }
    }

    private fun DrawScope.drawSeatedMachinePullover(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val pivot = Point2D(122f, 52f)
        val hip = Point2D(138f, 108f)
        val shoulder = Point2D(132f, 70f)
        val head = Point2D(134f, 54f)
        val knee = Point2D(176f, 112f)
        val ankle = Point2D(180f, 149f)
        val heel = Point2D(177f, 156f)
        val toe = Point2D(192f, 156f)

        val sweep = Math.toRadians(lerp(-130f, -15f, clamped).toDouble()).toFloat()
        val armHandle = rotateAround(Point2D(pivot.x + 34f, pivot.y), pivot, sweep)
        val elbow = solveTwoBoneIk(shoulder, armHandle, 22f, 19f, bendSign = -1f)

        drawVectorExerciseCanvas(
            thumbBounds = ThumbnailBounds(80f, 240f, 24f, 162f),
            mode = mode,
            palette = palette
        ) {
            drawLine(palette.machineFrame, Offset(90f, 154f), Offset(214f, 154f), strokeWidth = 5.0f, cap = StrokeCap.Round)
            drawLine(palette.machineFrame, Offset(122f, 36f), Offset(122f, 154f), strokeWidth = 4.6f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(125f, 64f), Offset(132f, 106f), strokeWidth = 8.0f, cap = StrokeCap.Round)
            drawLine(palette.machinePad, Offset(132f, 110f), Offset(166f, 114f), strokeWidth = 7.6f, cap = StrokeCap.Round)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(pivot, radius = 34f, startAngleDeg = -130f, sweepAngleDeg = 115f, palette = palette)
            }
            drawAnatomicalSideLeg(Point2D(hip.x + 3f, hip.y - 2f), Point2D(knee.x + 3f, knee.y - 2f), Point2D(ankle.x + 3f, ankle.y - 2f), heel, toe, true, true, palette)
            drawAnatomicalSideTorsoAndHead(hip, shoulder, head, true, palette)
            drawAnatomicalSideLeg(hip, knee, ankle, heel, toe, true, false, palette)
            drawLine(palette.machineFrameAccent, pivot.toOffset(), armHandle.toOffset(), strokeWidth = 4.2f, cap = StrokeCap.Round)
            drawAnatomicalSideArm(shoulder, elbow, armHandle, true, false, palette, SideArmMuscleHighlight.UPPER_CHEST_AND_ARM, activation)
            drawPivotHub(pivot, palette, outerRadius = 5.0f, innerRadius = 2.5f)
        }
    }

    private fun DrawScope.drawStandingCablePullover(
        clamped: Float,
        activation: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        val hip = Point2D(126f, 96f)
        val shoulder = Point2D(142f, 64f)
        val head = Point2D(150f, 50f)
        val knee = Point2D(130f, 124f)
        val ankle = Point2D(128f, 150f)
        val heel = Point2D(125f, 157f)
        val toe = Point2D(140f, 157f)

        val pulley = Point2D(210f, 36f)
        val angleRad = Math.toRadians(lerp(-18f, 68f, clamped).toDouble()).toFloat()
        val hand = rotateAround(Point2D(shoulder.x + 38f, shoulder.y), shoulder, angleRad)
        val elbow = Point2D(lerp(shoulder.x, hand.x, 0.52f), lerp(shoulder.y, hand.y, 0.52f) + 2f)

        drawVectorExerciseCanvas(
            thumbBounds = ThumbnailBounds(82f, 250f, 22f, 162f),
            mode = mode,
            palette = palette
        ) {
            drawCableTower(towerX = 224f, topY = 26f, bottomY = 154f, pulleyPos = pulley, stackLift = 18f * clamped, palette = palette)
            drawLine(palette.machineFrameAccent, pulley.toOffset(), hand.toOffset(), strokeWidth = 1.8f, cap = StrokeCap.Round)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(shoulder, radius = 38f, startAngleDeg = -18f, sweepAngleDeg = 86f, palette = palette)
            }
            drawSideStickmanBody(hip, shoulder, head, knee, ankle, heel, toe, elbow, hand, true, palette, activation = activation)
            val latStart = Point2D(lerp(hip.x, shoulder.x, 0.25f) - 2f, lerp(hip.y, shoulder.y, 0.25f))
            val latEnd = Point2D(lerp(hip.x, shoulder.x, 0.78f) - 2f, lerp(hip.y, shoulder.y, 0.78f))
            drawStickmanGlowLine(latStart, latEnd, width = 4.6f, color = palette.primaryMuscle, activation = activation)
            if (isRopeOrLatFocus) {
                drawCircle(color = palette.machinePad, radius = 3.2f, center = hand.toOffset())
            }
        }
    }
}

internal val chestFlyAndPulloverIllustrations: List<ExerciseVectorIllustration> = listOf(
    FlyPulloverSpec("dumbell_chest_fly", FlyPulloverMode.DUMBBELL_FLY),
    FlyPulloverSpec("cable_fly", FlyPulloverMode.DUAL_CABLE_FLY, pulleyY = 72f, targetY = 82f),
    FlyPulloverSpec("cable_crossover", FlyPulloverMode.DUAL_CABLE_FLY, pulleyY = 46f, targetY = 88f),
    FlyPulloverSpec("incline_cable_fly", FlyPulloverMode.DUAL_CABLE_FLY, pulleyY = 114f, targetY = 66f),
    FlyPulloverSpec("decline_cable_fly", FlyPulloverMode.DUAL_CABLE_FLY, pulleyY = 42f, targetY = 98f),
    FlyPulloverSpec("low_cable_fly", FlyPulloverMode.DUAL_CABLE_FLY, pulleyY = 132f, targetY = 62f),
    FlyPulloverSpec("high_cable_fly", FlyPulloverMode.DUAL_CABLE_FLY, pulleyY = 40f, targetY = 92f),
    FlyPulloverSpec("chest_peck_fly", FlyPulloverMode.PECTORAL_DECK, targetY = 78f),
    FlyPulloverSpec("dumbbell_pullover", FlyPulloverMode.DUMBBELL_PULLOVER),
    FlyPulloverSpec("machine_pullover", FlyPulloverMode.MACHINE_PULLOVER),
    FlyPulloverSpec("cable_pullover_bar", FlyPulloverMode.CABLE_PULLOVER, isRopeOrLatFocus = false),
    FlyPulloverSpec("cable_pullover_rope", FlyPulloverMode.CABLE_PULLOVER, isRopeOrLatFocus = true),
    FlyPulloverSpec("straight_arm_pulldown", FlyPulloverMode.CABLE_PULLOVER, isRopeOrLatFocus = false)
)

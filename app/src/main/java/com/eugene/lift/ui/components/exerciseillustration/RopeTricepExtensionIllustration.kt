package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import com.eugene.lift.domain.model.AppTheme
import com.eugene.lift.ui.theme.LiftTheme
import kotlin.math.cos
import kotlin.math.sin

object RopeTricepExtensionGeometry {
    const val CANVAS_WIDTH = 320f
    const val CANVAS_HEIGHT = 180f

    internal val THUMB_BOUNDS = ThumbnailBounds(
        minX = 96f,
        maxX = 244f,
        minY = 18f,
        maxY = 162f
    )

    val PULLEY = Point2D(168f, 28f)
    val REAR_PULLEY = Point2D(217f, 28f)

    val SHOULDER = Point2D(133f, 54f)
    val ELBOW = Point2D(136f, 82f)
    val HEAD = Point2D(135f, 36f)
    val HIP = Point2D(125f, 94f)
    val KNEE = Point2D(130f, 124f)
    val ANKLE = Point2D(126f, 150f)
    val HEEL = Point2D(123f, 157f)
    val TOE = Point2D(142f, 157f)

    const val FOREARM_LENGTH = 25f
    const val START_FOREARM_ANGLE_DEG = -28f
    const val END_FOREARM_ANGLE_DEG = 74f
    const val WEIGHT_STACK_TRAVEL = 24f
    const val ROPE_FLARE_START = 3.0f
    const val ROPE_FLARE_END = 9.5f
}

data class RopeTricepExtensionPose(
    val pulley: Point2D,
    val rearPulley: Point2D,
    val shoulder: Point2D,
    val elbow: Point2D,
    val hand: Point2D,
    val carabiner: Point2D,
    val nearRopeEnd: Point2D,
    val farRopeEnd: Point2D,
    val head: Point2D,
    val hip: Point2D,
    val knee: Point2D,
    val ankle: Point2D,
    val heel: Point2D,
    val toe: Point2D,
    val weightStackLift: Float,
    val ropeSpread: Float,
    val muscleActivation: Float
)

object RopeTricepExtensionKinematics {

    fun computePose(progress: Float): RopeTricepExtensionPose {
        val clamped = progress.coerceIn(0f, 1f)
        val angleDeg = lerp(
            RopeTricepExtensionGeometry.START_FOREARM_ANGLE_DEG,
            RopeTricepExtensionGeometry.END_FOREARM_ANGLE_DEG,
            clamped
        )
        val angleRad = Math.toRadians(angleDeg.toDouble()).toFloat()

        val elbow = RopeTricepExtensionGeometry.ELBOW
        val hand = Point2D(
            x = elbow.x + RopeTricepExtensionGeometry.FOREARM_LENGTH * cos(angleRad),
            y = elbow.y + RopeTricepExtensionGeometry.FOREARM_LENGTH * sin(angleRad)
        )
        val carabiner = Point2D(
            x = lerp(hand.x + 5f, RopeTricepExtensionGeometry.PULLEY.x, 0.22f),
            y = hand.y - 12f
        )
        val ropeSpread = lerp(
            RopeTricepExtensionGeometry.ROPE_FLARE_START,
            RopeTricepExtensionGeometry.ROPE_FLARE_END,
            clamped
        )
        val nearRopeEnd = Point2D(hand.x + ropeSpread * 0.35f, hand.y + 4.5f)
        val farRopeEnd = Point2D(hand.x + ropeSpread, hand.y + 2.5f)

        return RopeTricepExtensionPose(
            pulley = RopeTricepExtensionGeometry.PULLEY,
            rearPulley = RopeTricepExtensionGeometry.REAR_PULLEY,
            shoulder = RopeTricepExtensionGeometry.SHOULDER,
            elbow = elbow,
            hand = hand,
            carabiner = carabiner,
            nearRopeEnd = nearRopeEnd,
            farRopeEnd = farRopeEnd,
            head = RopeTricepExtensionGeometry.HEAD,
            hip = RopeTricepExtensionGeometry.HIP,
            knee = RopeTricepExtensionGeometry.KNEE,
            ankle = RopeTricepExtensionGeometry.ANKLE,
            heel = RopeTricepExtensionGeometry.HEEL,
            toe = RopeTricepExtensionGeometry.TOE,
            weightStackLift = RopeTricepExtensionGeometry.WEIGHT_STACK_TRAVEL * clamped,
            ropeSpread = ropeSpread,
            muscleActivation = smoothStep(clamped)
        )
    }
}

object RopeTricepExtensionIllustration : ExerciseVectorIllustration {
    override val key: String = "rope_tricep_extension"
    override val thumbnailProgress: Float = 0.78f
    override val cycleDurationMs: Int = 3600

    override fun repDepthForCycleFraction(cycleFraction: Float): Float =
        concentricFirstRepTempo(cycleFraction)

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        drawRect(color = palette.canvasBackground)
        val pose = RopeTricepExtensionKinematics.computePose(progress)
        val transform = computeViewportTransform(
            canvasSize = size,
            fullWidth = RopeTricepExtensionGeometry.CANVAS_WIDTH,
            fullHeight = RopeTricepExtensionGeometry.CANVAS_HEIGHT,
            thumbBounds = RopeTricepExtensionGeometry.THUMB_BOUNDS,
            mode = mode
        )
        withTransform({
            translate(left = transform.translateX, top = transform.translateY)
            scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero)
        }) {
            val floorStart = if (mode == ExerciseVisualMode.THUMBNAIL) 96f else 56f
            val floorEnd = if (mode == ExerciseVisualMode.THUMBNAIL) 244f else 274f
            drawSceneFloor(palette, startX = floorStart, endX = floorEnd, y = 160f)

            drawCableTowerAndStack(pose, palette)
            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(
                    pivot = pose.elbow,
                    radius = RopeTricepExtensionGeometry.FOREARM_LENGTH,
                    startAngleDeg = RopeTricepExtensionGeometry.START_FOREARM_ANGLE_DEG,
                    sweepAngleDeg = RopeTricepExtensionGeometry.END_FOREARM_ANGLE_DEG -
                        RopeTricepExtensionGeometry.START_FOREARM_ANGLE_DEG,
                    palette = palette
                )
            }
            drawFarLegAndArm(pose, palette)
            drawStandingAthleteBody(pose, palette)
            drawCableAndRope(pose, palette)
            drawNearArmAndTriceps(pose, palette)
            drawPivotHub(pose.pulley, palette, outerRadius = 5.0f, innerRadius = 2.4f)
            drawPivotHub(pose.elbow, palette, outerRadius = 3.2f, innerRadius = 1.6f)
        }
    }
}

private fun DrawScope.drawCableTowerAndStack(
    pose: RopeTricepExtensionPose,
    palette: ExerciseVectorPalette
) {
    // Base foot
    drawLine(palette.machineFrame, Offset(174f, 154f), Offset(246f, 154f), strokeWidth = 5.4f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(170f, 157.5f), Offset(186f, 157.5f), strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(234f, 157.5f), Offset(250f, 157.5f), strokeWidth = 4.2f, cap = StrokeCap.Round)

    // Tall cable tower uprights + cantilevered top boom
    drawLine(palette.machineFrame, Offset(198f, 24f), Offset(198f, 154f), strokeWidth = 4.8f, cap = StrokeCap.Round)
    drawLine(palette.machineFrame, Offset(236f, 24f), Offset(236f, 154f), strokeWidth = 4.8f, cap = StrokeCap.Round)
    drawLine(palette.machineFrame, Offset(166f, 24f), Offset(238f, 24f), strokeWidth = 5.2f, cap = StrokeCap.Round)
    drawLine(palette.machineFrameAccent, Offset(176f, 24f), Offset(198f, 44f), strokeWidth = 3.2f, cap = StrokeCap.Round)

    // Guide rods
    drawLine(palette.machineFrameAccent, Offset(209f, 28f), Offset(209f, 150f), strokeWidth = 1.8f)
    drawLine(palette.machineFrameAccent, Offset(225f, 28f), Offset(225f, 150f), strokeWidth = 1.8f)

    // Active weight plates moving upward as rope is pressed down
    val stackTopY = 92f - pose.weightStackLift
    for (i in 0..3) {
        drawRoundRect(
            color = palette.weightPlate,
            topLeft = Offset(202f, stackTopY + i * 6.5f),
            size = Size(30f, 4.6f),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }
    // Unused lower plates
    for (i in 0..2) {
        drawRoundRect(
            color = palette.machineFrameAccent.copy(alpha = 0.65f),
            topLeft = Offset(202f, 132f + i * 6.5f),
            size = Size(30f, 4.6f),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }

    // Rear pulley
    drawCircle(color = palette.machineFrameAccent, radius = 4.4f, center = pose.rearPulley.toOffset())
}

private fun DrawScope.drawFarLegAndArm(
    pose: RopeTricepExtensionPose,
    palette: ExerciseVectorPalette
) {
    val legShift = Point2D(4.5f, 0f)
    drawAnatomicalSideLeg(
        hip = Point2D(pose.hip.x + legShift.x, pose.hip.y),
        knee = Point2D(pose.knee.x + legShift.x, pose.knee.y),
        ankle = Point2D(pose.ankle.x + legShift.x, pose.ankle.y),
        heel = Point2D(pose.heel.x + legShift.x, pose.heel.y),
        toe = Point2D(pose.toe.x + legShift.x, pose.toe.y),
        facingRight = true,
        isFarLeg = true,
        palette = palette
    )
    drawAnatomicalSideArm(
        shoulder = Point2D(pose.shoulder.x + 3f, pose.shoulder.y - 1.5f),
        elbow = Point2D(pose.elbow.x + 3.5f, pose.elbow.y - 1.5f),
        hand = Point2D(pose.farRopeEnd.x, pose.farRopeEnd.y - 2f),
        facingRight = true,
        isFarArm = true,
        palette = palette
    )
}

private fun DrawScope.drawStandingAthleteBody(
    pose: RopeTricepExtensionPose,
    palette: ExerciseVectorPalette
) {
    drawAnatomicalSideLeg(
        hip = pose.hip,
        knee = pose.knee,
        ankle = pose.ankle,
        heel = pose.heel,
        toe = pose.toe,
        facingRight = true,
        isFarLeg = false,
        palette = palette,
        withShorts = true,
        torsoShoulder = pose.shoulder
    )
    drawAnatomicalSideTorsoAndHead(
        hip = pose.hip,
        shoulder = pose.shoulder,
        head = pose.head,
        facingRight = true,
        palette = palette
    )
}

private fun DrawScope.drawCableAndRope(
    pose: RopeTricepExtensionPose,
    palette: ExerciseVectorPalette
) {
    val stackAttachY = 92f - pose.weightStackLift
    drawLine(
        color = palette.machineFrameAccent,
        start = Offset(217f, stackAttachY),
        end = pose.rearPulley.toOffset(),
        strokeWidth = 1.6f
    )
    drawLine(
        color = palette.machineFrameAccent,
        start = pose.rearPulley.toOffset(),
        end = pose.pulley.toOffset(),
        strokeWidth = 1.6f
    )
    drawLine(
        color = palette.machineFrameAccent,
        start = pose.pulley.toOffset(),
        end = pose.carabiner.toOffset(),
        strokeWidth = 1.7f
    )

    drawLine(
        color = palette.machinePad,
        start = pose.carabiner.toOffset(),
        end = pose.farRopeEnd.toOffset(),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = palette.machinePad,
        start = pose.carabiner.toOffset(),
        end = pose.nearRopeEnd.toOffset(),
        strokeWidth = 3.4f,
        cap = StrokeCap.Round
    )
    drawCircle(color = palette.machinePad, radius = 2.6f, center = pose.farRopeEnd.toOffset())
    drawCircle(color = palette.machinePad, radius = 2.8f, center = pose.nearRopeEnd.toOffset())
    drawCircle(color = palette.machineFrameAccent, radius = 2.0f, center = pose.carabiner.toOffset())
}

private fun DrawScope.drawNearArmAndTriceps(
    pose: RopeTricepExtensionPose,
    palette: ExerciseVectorPalette
) {
    drawAnatomicalSideArm(
        shoulder = pose.shoulder,
        elbow = pose.elbow,
        hand = pose.hand,
        facingRight = true,
        isFarArm = false,
        palette = palette,
        muscleHighlight = SideArmMuscleHighlight.TRICEPS,
        muscleActivation = pose.muscleActivation
    )
}

@Preview(name = "Rope Tricep Extension - Lockout (Light)", showBackground = true)
@Composable
private fun RopeTricepExtensionLightPreview() {
    LiftTheme(appTheme = AppTheme.ORCA, darkTheme = false) {
        val palette = rememberExerciseVectorPalette()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            with(RopeTricepExtensionIllustration) {
                draw(progress = 1f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}

@Preview(name = "Rope Tricep Extension - Top (Dark)", showBackground = true)
@Composable
private fun RopeTricepExtensionDarkPreview() {
    LiftTheme(appTheme = AppTheme.FOX, darkTheme = true) {
        val palette = rememberExerciseVectorPalette()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            with(RopeTricepExtensionIllustration) {
                draw(progress = 0f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}

package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eugene.lift.domain.model.AppTheme
import com.eugene.lift.ui.theme.LiftTheme
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object PendulumSquatGeometry {
    const val CANVAS_WIDTH = 320f
    const val CANVAS_HEIGHT = 180f

    internal val THUMB_BOUNDS = ThumbnailBounds(
        minX = 58f,
        maxX = 250f,
        minY = 16f,
        maxY = 162f
    )

    val TOP_PIVOT = Point2D(102f, 28f)
    val LOWER_PIVOT = Point2D(104f, 84f)
    const val SWING_SWEEP_DEG = 26f

    const val FEMUR_LENGTH = 33f
    const val TIBIA_LENGTH = 31f
    const val TORSO_LENGTH = 36f
    const val HEAD_OFFSET_ALONG_SPINE = 13f
    const val UPPER_ARM_LENGTH = 17f
    const val FOREARM_LENGTH = 16f

    const val SPINE_TOP_ANGLE_DEG = -76f
    const val SPINE_BOTTOM_ANGLE_DEG = -66f
    const val BACK_PAD_OFFSET = 8.5f
    const val CARRIAGE_SPINE_OFFSET = 13f

    val ANKLE = Point2D(152f, 129f)
    val HEEL = Point2D(154f, 137.0f)
    val TOE = Point2D(133f, 123.6f)

    val COUNTERWEIGHT_TOP = Point2D(64f, 38f)
    val YOKE_TOP = Point2D(196f, 36f)
    val WEIGHT_CENTER_TOP = Point2D(228f, 40f)
    val WEIGHT_HORN_END_TOP = Point2D(238f, 41f)

    val YOKE_RADIUS = hypot(YOKE_TOP.x - TOP_PIVOT.x, YOKE_TOP.y - TOP_PIVOT.y)
    val YOKE_START_ANGLE_DEG = Math.toDegrees(
        atan2((YOKE_TOP.y - TOP_PIVOT.y).toDouble(), (YOKE_TOP.x - TOP_PIVOT.x).toDouble())
    ).toFloat()
}

data class PendulumSquatPose(
    val topPivot: Point2D,
    val lowerPivot: Point2D,
    val counterweight: Point2D,
    val yoke: Point2D,
    val weightCenter: Point2D,
    val weightHornEnd: Point2D,
    val carriageLowerJoint: Point2D,
    val backPadBottom: Point2D,
    val backPadTop: Point2D,
    val shoulderPadFront: Point2D,
    val handle: Point2D,
    val hip: Point2D,
    val shoulder: Point2D,
    val head: Point2D,
    val knee: Point2D,
    val ankle: Point2D,
    val heel: Point2D,
    val toe: Point2D,
    val elbow: Point2D,
    val muscleActivation: Float
)

object PendulumSquatKinematics {

    fun computePose(progress: Float): PendulumSquatPose {
        val clamped = progress.coerceIn(0f, 1f)
        val boomDeltaRad = Math.toRadians((PendulumSquatGeometry.SWING_SWEEP_DEG * clamped).toDouble()).toFloat()
        val pivot = PendulumSquatGeometry.TOP_PIVOT

        val counterweight = rotateAround(PendulumSquatGeometry.COUNTERWEIGHT_TOP, pivot, boomDeltaRad)
        val yoke = rotateAround(PendulumSquatGeometry.YOKE_TOP, pivot, boomDeltaRad)
        val weightCenter = rotateAround(PendulumSquatGeometry.WEIGHT_CENTER_TOP, pivot, boomDeltaRad)
        val weightHornEnd = rotateAround(PendulumSquatGeometry.WEIGHT_HORN_END_TOP, pivot, boomDeltaRad)

        val spineAngleDeg = lerp(
            PendulumSquatGeometry.SPINE_TOP_ANGLE_DEG,
            PendulumSquatGeometry.SPINE_BOTTOM_ANGLE_DEG,
            clamped
        )
        val spineRad = Math.toRadians(spineAngleDeg.toDouble()).toFloat()
        val spineUnit = Point2D(cos(spineRad), sin(spineRad))
        // Athlete faces LEFT, so the back pad sits behind them (+x, +y normal)
        val backNormal = Point2D(-spineUnit.y, spineUnit.x)

        val shoulder = Point2D(yoke.x - 4f, yoke.y + 8f)
        val hip = Point2D(
            x = shoulder.x - PendulumSquatGeometry.TORSO_LENGTH * spineUnit.x,
            y = shoulder.y - PendulumSquatGeometry.TORSO_LENGTH * spineUnit.y
        )
        val head = Point2D(
            x = shoulder.x + PendulumSquatGeometry.HEAD_OFFSET_ALONG_SPINE * spineUnit.x,
            y = shoulder.y + PendulumSquatGeometry.HEAD_OFFSET_ALONG_SPINE * spineUnit.y
        )

        val backPadTop = Point2D(
            x = shoulder.x + PendulumSquatGeometry.BACK_PAD_OFFSET * backNormal.x + 2f * spineUnit.x,
            y = shoulder.y + PendulumSquatGeometry.BACK_PAD_OFFSET * backNormal.y + 2f * spineUnit.y
        )
        val backPadBottom = Point2D(
            x = hip.x + PendulumSquatGeometry.BACK_PAD_OFFSET * backNormal.x - 1f * spineUnit.x,
            y = hip.y + PendulumSquatGeometry.BACK_PAD_OFFSET * backNormal.y - 1f * spineUnit.y
        )
        val carriageLowerJoint = Point2D(
            x = hip.x + PendulumSquatGeometry.CARRIAGE_SPINE_OFFSET * backNormal.x - 2f * spineUnit.x,
            y = hip.y + PendulumSquatGeometry.CARRIAGE_SPINE_OFFSET * backNormal.y - 2f * spineUnit.y
        )

        val shoulderPadFront = Point2D(shoulder.x - 10f, shoulder.y - 4f)
        val handle = Point2D(shoulder.x - 16f, shoulder.y + 8f)

        // Left-facing leg & arm IK
        val knee = solveTwoBoneIk(
            root = hip,
            target = PendulumSquatGeometry.ANKLE,
            upperLength = PendulumSquatGeometry.FEMUR_LENGTH,
            lowerLength = PendulumSquatGeometry.TIBIA_LENGTH,
            bendSign = -1f
        )
        val elbow = solveTwoBoneIk(
            root = shoulder,
            target = handle,
            upperLength = PendulumSquatGeometry.UPPER_ARM_LENGTH,
            lowerLength = PendulumSquatGeometry.FOREARM_LENGTH,
            bendSign = 1f
        )

        return PendulumSquatPose(
            topPivot = pivot,
            lowerPivot = PendulumSquatGeometry.LOWER_PIVOT,
            counterweight = counterweight,
            yoke = yoke,
            weightCenter = weightCenter,
            weightHornEnd = weightHornEnd,
            carriageLowerJoint = carriageLowerJoint,
            backPadBottom = backPadBottom,
            backPadTop = backPadTop,
            shoulderPadFront = shoulderPadFront,
            handle = handle,
            hip = hip,
            shoulder = shoulder,
            head = head,
            knee = knee,
            ankle = PendulumSquatGeometry.ANKLE,
            heel = PendulumSquatGeometry.HEEL,
            toe = PendulumSquatGeometry.TOE,
            elbow = elbow,
            muscleActivation = smoothStep(clamped)
        )
    }
}

object PendulumSquatIllustration : ExerciseVectorIllustration {
    override val key: String = "pendulum_squat"
    override val thumbnailProgress: Float = 0.68f
    override val cycleDurationMs: Int = 4200

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        drawRect(color = palette.canvasBackground)
        val pose = PendulumSquatKinematics.computePose(progress)
        val transform = computeViewportTransform(
            canvasSize = size,
            fullWidth = PendulumSquatGeometry.CANVAS_WIDTH,
            fullHeight = PendulumSquatGeometry.CANVAS_HEIGHT,
            thumbBounds = PendulumSquatGeometry.THUMB_BOUNDS,
            mode = mode
        )
        withTransform({
            translate(left = transform.translateX, top = transform.translateY)
            scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero)
        }) {
            val floorStart = if (mode == ExerciseVisualMode.THUMBNAIL) 58f else 36f
            val floorEnd = if (mode == ExerciseVisualMode.THUMBNAIL) 252f else 284f
            drawSceneFloor(palette, startX = floorStart, endX = floorEnd, y = 160f)

            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawDashedMotionArc(
                    pivot = PendulumSquatGeometry.TOP_PIVOT,
                    radius = PendulumSquatGeometry.YOKE_RADIUS,
                    startAngleDeg = PendulumSquatGeometry.YOKE_START_ANGLE_DEG,
                    sweepAngleDeg = PendulumSquatGeometry.SWING_SWEEP_DEG,
                    palette = palette
                )
            }

            drawFrontTowerAndFootplate(palette)
            drawPendulumBoomAndCarriage(pose, palette)
            drawFarLeg(pose, palette)
            drawAthleteTorsoAndHead(pose, palette)
            drawNearLegWithMuscles(pose, palette)
            drawShoulderPadAndNearArm(pose, palette)
            drawPivotHub(pose.topPivot, palette, outerRadius = 6.2f, innerRadius = 3.1f)
            drawPivotHub(pose.lowerPivot, palette, outerRadius = 4.6f, innerRadius = 2.2f)
        }
    }
}

private fun DrawScope.drawFrontTowerAndFootplate(palette: ExerciseVectorPalette) {
    // Base horizontal frame rail + rubber floor caps
    drawLine(palette.machineFrame, Offset(64f, 154f), Offset(248f, 154f), strokeWidth = 5.4f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(60f, 157.5f), Offset(78f, 157.5f), strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(236f, 157.5f), Offset(254f, 157.5f), strokeWidth = 4.2f, cap = StrokeCap.Round)

    // Tall vertical front tower (Matrix / Panatta signature twin-post front stanchion)
    drawLine(palette.machineFrame, Offset(96f, 34f), Offset(96f, 154f), strokeWidth = 5.0f, cap = StrokeCap.Round)
    drawLine(palette.machineFrame, Offset(112f, 26f), Offset(112f, 154f), strokeWidth = 5.2f, cap = StrokeCap.Round)
    drawLine(palette.machineFrame, Offset(96f, 32f), Offset(112f, 26f), strokeWidth = 4.8f, cap = StrokeCap.Round)

    // Crossbars & front plate-storage pins
    listOf(64f, 100f, 134f).forEach { y ->
        drawLine(palette.machineFrameAccent, Offset(96f, y), Offset(112f, y), strokeWidth = 3.2f, cap = StrokeCap.Round)
    }
    listOf(58f, 94f, 128f).forEach { y ->
        drawLine(palette.machineFrameAccent, Offset(84f, y), Offset(95f, y), strokeWidth = 2.8f, cap = StrokeCap.Round)
    }

    // Angled rear stabilizer frame strut
    drawLine(palette.machineFrame, Offset(208f, 154f), Offset(230f, 104f), strokeWidth = 4.8f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(224f, 102f), Offset(234f, 106f), strokeWidth = 4.4f, cap = StrokeCap.Round)

    // Footplate support struts + angled footplate (higher toward front tower, lower toward heel)
    drawLine(palette.machineFrameAccent, Offset(136f, 126f), Offset(130f, 154f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(palette.machineFrameAccent, Offset(160f, 141f), Offset(160f, 154f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawLine(palette.machineFrame, Offset(118f, 114f), Offset(168f, 146f), strokeWidth = 5.4f, cap = StrokeCap.Round)
    drawLine(palette.machinePad, Offset(118f, 112.2f), Offset(168f, 144.2f), strokeWidth = 2.8f, cap = StrokeCap.Round)
}

private fun DrawScope.drawPendulumBoomAndCarriage(
    pose: PendulumSquatPose,
    palette: ExerciseVectorPalette
) {
    // Lower diagonal 4-bar linkage connecting mid-tower pivot to hanging back-pad carriage
    drawLine(
        color = palette.machineFrameAccent,
        start = pose.lowerPivot.toOffset(),
        end = pose.carriageLowerJoint.toOffset(),
        strokeWidth = 3.6f,
        cap = StrokeCap.Round
    )

    // Overhead pendulum boom: front counterbalance arm -> top pivot -> yoke -> rear loading horn
    val boomPath = Path().apply {
        moveTo(pose.counterweight.x, pose.counterweight.y)
        lineTo(pose.topPivot.x, pose.topPivot.y)
        lineTo(pose.yoke.x, pose.yoke.y)
        lineTo(pose.weightHornEnd.x, pose.weightHornEnd.y)
    }
    drawPath(
        path = boomPath,
        color = palette.machineFrame,
        style = Stroke(width = 5.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Chrome counterbalance sleeve on forward tip
    drawLine(
        color = palette.machineFrameAccent,
        start = pose.counterweight.toOffset(),
        end = Offset(
            lerp(pose.counterweight.x, pose.topPivot.x, 0.30f),
            lerp(pose.counterweight.y, pose.topPivot.y, 0.30f)
        ),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round
    )

    // Rear Olympic weight plate on overhead boom loading horn
    drawWeightPlate(center = pose.weightCenter, radius = 15.0f, palette = palette, depthShiftX = 2f)

    // Carriage spine behind back pad
    val spinePath = Path().apply {
        moveTo(pose.yoke.x, pose.yoke.y)
        lineTo(pose.carriageLowerJoint.x, pose.carriageLowerJoint.y)
    }
    drawPath(
        path = spinePath,
        color = palette.machineFrame,
        style = Stroke(width = 4.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Hanging back pad
    drawLine(
        color = palette.machinePad,
        start = pose.backPadBottom.toOffset(),
        end = pose.backPadTop.toOffset(),
        strokeWidth = 8.4f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawFarLeg(pose: PendulumSquatPose, palette: ExerciseVectorPalette) {
    val shift = Point2D(3.5f, -2f)
    drawAnatomicalSideLeg(
        hip = Point2D(pose.hip.x + shift.x, pose.hip.y + shift.y),
        knee = Point2D(pose.knee.x + shift.x, pose.knee.y + shift.y),
        ankle = Point2D(pose.ankle.x + shift.x, pose.ankle.y + shift.y),
        heel = Point2D(pose.heel.x + shift.x, pose.heel.y + shift.y),
        toe = Point2D(pose.toe.x + shift.x, pose.toe.y + shift.y),
        facingRight = false,
        isFarLeg = true,
        palette = palette
    )
}

private fun DrawScope.drawAthleteTorsoAndHead(pose: PendulumSquatPose, palette: ExerciseVectorPalette) {
    drawAnatomicalSideTorsoAndHead(
        hip = pose.hip,
        shoulder = pose.shoulder,
        head = pose.head,
        facingRight = false,
        palette = palette
    )
}

private fun DrawScope.drawNearLegWithMuscles(pose: PendulumSquatPose, palette: ExerciseVectorPalette) {
    drawAnatomicalSideLeg(
        hip = pose.hip,
        knee = pose.knee,
        ankle = pose.ankle,
        heel = pose.heel,
        toe = pose.toe,
        facingRight = false,
        isFarLeg = false,
        palette = palette,
        withShorts = true,
        torsoShoulder = pose.shoulder,
        muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE,
        muscleActivation = pose.muscleActivation
    )
}

private fun DrawScope.drawShoulderPadAndNearArm(
    pose: PendulumSquatPose,
    palette: ExerciseVectorPalette
) {
    val padPath = Path().apply {
        moveTo(pose.yoke.x - 1f, pose.yoke.y + 1f)
        quadraticTo(
            pose.shoulder.x - 2f,
            pose.shoulder.y - 7f,
            pose.shoulderPadFront.x,
            pose.shoulderPadFront.y
        )
    }
    drawPath(
        path = padPath,
        color = palette.machinePad,
        style = Stroke(width = 7.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    drawLine(
        color = palette.machineFrameAccent,
        start = pose.shoulderPadFront.toOffset(),
        end = pose.handle.toOffset(),
        strokeWidth = 3.2f,
        cap = StrokeCap.Round
    )

    drawAnatomicalSideArm(
        shoulder = pose.shoulder,
        elbow = pose.elbow,
        hand = pose.handle,
        facingRight = false,
        isFarArm = false,
        palette = palette
    )
}

@Preview(name = "Matrix Pendulum Squat - Top (Light)", showBackground = true)
@Composable
private fun PendulumSquatTopLightPreview() {
    LiftTheme(appTheme = AppTheme.MAKO, darkTheme = false) {
        val palette = rememberExerciseVectorPalette()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            with(PendulumSquatIllustration) {
                draw(progress = 0f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}

@Preview(name = "Matrix Pendulum Squat - Depth (Dark)", showBackground = true)
@Composable
private fun PendulumSquatBottomDarkPreview() {
    LiftTheme(appTheme = AppTheme.FOX, darkTheme = true) {
        val palette = rememberExerciseVectorPalette()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            with(PendulumSquatIllustration) {
                draw(progress = 1f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}

@Preview(name = "Matrix Pendulum Squat - Thumbnail", showBackground = true)
@Composable
private fun PendulumSquatThumbnailPreview() {
    LiftTheme(appTheme = AppTheme.ORCA, darkTheme = false) {
        val palette = rememberExerciseVectorPalette()
        Canvas(modifier = Modifier.size(56.dp)) {
            with(PendulumSquatIllustration) {
                draw(
                    progress = PendulumSquatIllustration.thumbnailProgress,
                    palette = palette,
                    mode = ExerciseVisualMode.THUMBNAIL
                )
            }
        }
    }
}

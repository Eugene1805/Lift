package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import com.eugene.lift.domain.model.AppTheme
import com.eugene.lift.ui.theme.LiftTheme

object LungesGeometry {
    const val CANVAS_WIDTH = 320f
    const val CANVAS_HEIGHT = 180f

    internal val THUMB_BOUNDS = ThumbnailBounds(
        minX = 96f,
        maxX = 224f,
        minY = 24f,
        maxY = 162f
    )

    val HIP_TOP = Point2D(155f, 94f)
    val HIP_BOTTOM = Point2D(157f, 118f)

    val FRONT_ANKLE = Point2D(186f, 148f)
    val FRONT_HEEL = Point2D(183f, 156f)
    val FRONT_TOE = Point2D(202f, 156f)

    val REAR_ANKLE_TOP = Point2D(124f, 148f)
    val REAR_ANKLE_BOTTOM = Point2D(122f, 144f)
    val REAR_HEEL_TOP = Point2D(121f, 156f)
    val REAR_HEEL_BOTTOM = Point2D(117f, 148f)
    val REAR_TOE = Point2D(132f, 156f)

    const val FEMUR_LENGTH = 33f
    const val TIBIA_LENGTH = 31f
    const val TORSO_LENGTH = 36f
}

data class LungesPose(
    val hip: Point2D,
    val shoulder: Point2D,
    val head: Point2D,
    val frontKnee: Point2D,
    val frontAnkle: Point2D,
    val frontHeel: Point2D,
    val frontToe: Point2D,
    val rearKnee: Point2D,
    val rearAnkle: Point2D,
    val rearHeel: Point2D,
    val rearToe: Point2D,
    val frontHand: Point2D,
    val rearHand: Point2D,
    val muscleActivation: Float
)

object LungesKinematics {

    fun computePose(progress: Float): LungesPose {
        val clamped = progress.coerceIn(0f, 1f)
        val hip = Point2D(
            x = lerp(LungesGeometry.HIP_TOP.x, LungesGeometry.HIP_BOTTOM.x, clamped),
            y = lerp(LungesGeometry.HIP_TOP.y, LungesGeometry.HIP_BOTTOM.y, clamped)
        )
        val shoulder = Point2D(hip.x + 3f, hip.y - LungesGeometry.TORSO_LENGTH)
        val head = Point2D(shoulder.x + 2f, shoulder.y - 13f)

        val rearAnkle = Point2D(
            x = lerp(LungesGeometry.REAR_ANKLE_TOP.x, LungesGeometry.REAR_ANKLE_BOTTOM.x, clamped),
            y = lerp(LungesGeometry.REAR_ANKLE_TOP.y, LungesGeometry.REAR_ANKLE_BOTTOM.y, clamped)
        )
        val rearHeel = Point2D(
            x = lerp(LungesGeometry.REAR_HEEL_TOP.x, LungesGeometry.REAR_HEEL_BOTTOM.x, clamped),
            y = lerp(LungesGeometry.REAR_HEEL_TOP.y, LungesGeometry.REAR_HEEL_BOTTOM.y, clamped)
        )

        val frontKnee = solveTwoBoneIk(
            root = hip,
            target = LungesGeometry.FRONT_ANKLE,
            upperLength = LungesGeometry.FEMUR_LENGTH,
            lowerLength = LungesGeometry.TIBIA_LENGTH,
            bendSign = 1f
        )
        val rearKnee = solveTwoBoneIk(
            root = hip,
            target = rearAnkle,
            upperLength = LungesGeometry.FEMUR_LENGTH,
            lowerLength = LungesGeometry.TIBIA_LENGTH,
            bendSign = 1f
        )

        return LungesPose(
            hip = hip,
            shoulder = shoulder,
            head = head,
            frontKnee = frontKnee,
            frontAnkle = LungesGeometry.FRONT_ANKLE,
            frontHeel = LungesGeometry.FRONT_HEEL,
            frontToe = LungesGeometry.FRONT_TOE,
            rearKnee = rearKnee,
            rearAnkle = rearAnkle,
            rearHeel = rearHeel,
            rearToe = LungesGeometry.REAR_TOE,
            frontHand = Point2D(shoulder.x + 2f, shoulder.y + 34f),
            rearHand = Point2D(shoulder.x - 4f, shoulder.y + 33f),
            muscleActivation = smoothStep(clamped)
        )
    }
}

object LungesIllustration : ExerciseVectorIllustration {
    override val key: String = "lunges"
    override val thumbnailProgress: Float = 0.72f
    override val cycleDurationMs: Int = 4000

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        drawRect(color = palette.canvasBackground)
        val pose = LungesKinematics.computePose(progress)
        val transform = computeViewportTransform(
            canvasSize = size,
            fullWidth = LungesGeometry.CANVAS_WIDTH,
            fullHeight = LungesGeometry.CANVAS_HEIGHT,
            thumbBounds = LungesGeometry.THUMB_BOUNDS,
            mode = mode
        )
        withTransform({
            translate(left = transform.translateX, top = transform.translateY)
            scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero)
        }) {
            val floorStart = if (mode == ExerciseVisualMode.THUMBNAIL) 96f else 56f
            val floorEnd = if (mode == ExerciseVisualMode.THUMBNAIL) 224f else 264f
            drawSceneFloor(palette, startX = floorStart, endX = floorEnd, y = 160f)

            if (mode == ExerciseVisualMode.HERO_ANIMATED) {
                drawLine(
                    color = palette.motionArc,
                    start = LungesGeometry.HIP_TOP.toOffset(),
                    end = LungesGeometry.HIP_BOTTOM.toOffset(),
                    strokeWidth = 1.5f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                )
                drawCircle(color = palette.motionArc, radius = 2.0f, center = LungesGeometry.HIP_TOP.toOffset())
                drawCircle(color = palette.motionArc, radius = 2.0f, center = LungesGeometry.HIP_BOTTOM.toOffset())
            }

            // Rear dumbbell & trailing leg behind
            drawDumbbell(center = pose.rearHand, angleRad = 0f, palette = palette, halfSpan = 6.8f)
            drawAnatomicalSideLeg(
                hip = pose.hip,
                knee = pose.rearKnee,
                ankle = pose.rearAnkle,
                heel = pose.rearHeel,
                toe = pose.rearToe,
                facingRight = true,
                isFarLeg = true,
                palette = palette
            )

            // Torso & head
            drawAnatomicalSideTorsoAndHead(
                hip = pose.hip,
                shoulder = pose.shoulder,
                head = pose.head,
                facingRight = true,
                palette = palette
            )

            // Front working leg with shorts & quad/glute highlights
            drawAnatomicalSideLeg(
                hip = pose.hip,
                knee = pose.frontKnee,
                ankle = pose.frontAnkle,
                heel = pose.frontHeel,
                toe = pose.frontToe,
                facingRight = true,
                isFarLeg = false,
                palette = palette,
                withShorts = true,
                torsoShoulder = pose.shoulder,
                muscleHighlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE,
                muscleActivation = pose.muscleActivation
            )

            // Near arm + dumbbell
            val elbow = Point2D(pose.shoulder.x, lerp(pose.shoulder.y, pose.frontHand.y, 0.5f))
            drawAnatomicalSideArm(
                shoulder = pose.shoulder,
                elbow = elbow,
                hand = pose.frontHand,
                facingRight = true,
                isFarArm = false,
                palette = palette
            )
            drawDumbbell(center = pose.frontHand, angleRad = 0f, palette = palette, halfSpan = 7.2f)
        }
    }
}

@Preview(name = "Walking Lunges - Bottom (Light)", showBackground = true)
@Composable
private fun LungesLightPreview() {
    LiftTheme(appTheme = AppTheme.MAKO, darkTheme = false) {
        val palette = rememberExerciseVectorPalette()
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            with(LungesIllustration) {
                draw(progress = 1f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}

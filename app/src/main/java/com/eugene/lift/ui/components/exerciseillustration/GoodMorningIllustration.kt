package com.eugene.lift.ui.components.exerciseillustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import com.eugene.lift.domain.model.AppTheme
import com.eugene.lift.ui.theme.LiftTheme
import kotlin.math.cos
import kotlin.math.sin

object GoodMorningGeometry {
    const val CANVAS_WIDTH = 320f
    const val CANVAS_HEIGHT = 180f

    internal val THUMB_BOUNDS = ThumbnailBounds(
        minX = 96f,
        maxX = 224f,
        minY = 24f,
        maxY = 162f
    )

    val HIP_TOP = Point2D(154f, 88f)
    val HIP_BOTTOM = Point2D(132f, 94f)

    val ANKLE = Point2D(158f, 150f)
    val HEEL = Point2D(155f, 157f)
    val TOE = Point2D(174f, 157f)

    const val FEMUR_LENGTH = 33f
    const val TIBIA_LENGTH = 31f
    const val TORSO_LENGTH = 39f
    const val HEAD_OFFSET_ALONG_SPINE = 13f
    const val UPPER_ARM_LENGTH = 18f
    const val FOREARM_LENGTH = 17f

    const val SPINE_TOP_ANGLE_DEG = -86f
    const val SPINE_BOTTOM_ANGLE_DEG = -14f
}

data class GoodMorningPose(
    val hip: Point2D,
    val shoulder: Point2D,
    val head: Point2D,
    val knee: Point2D,
    val ankle: Point2D,
    val heel: Point2D,
    val toe: Point2D,
    val barbellCenter: Point2D,
    val elbow: Point2D,
    val muscleActivation: Float
)

object GoodMorningKinematics {

    fun computePose(progress: Float): GoodMorningPose {
        val clamped = progress.coerceIn(0f, 1f)
        val hip = Point2D(
            x = lerp(GoodMorningGeometry.HIP_TOP.x, GoodMorningGeometry.HIP_BOTTOM.x, clamped),
            y = lerp(GoodMorningGeometry.HIP_TOP.y, GoodMorningGeometry.HIP_BOTTOM.y, clamped)
        )
        val spineAngleDeg = lerp(
            GoodMorningGeometry.SPINE_TOP_ANGLE_DEG,
            GoodMorningGeometry.SPINE_BOTTOM_ANGLE_DEG,
            clamped
        )
        val spineRad = Math.toRadians(spineAngleDeg.toDouble()).toFloat()
        val spineUnit = Point2D(cos(spineRad), sin(spineRad))
        // Upper-back normal (away from chest)
        val upperBackNormal = Point2D(spineUnit.y, -spineUnit.x)

        val shoulder = Point2D(
            x = hip.x + GoodMorningGeometry.TORSO_LENGTH * spineUnit.x,
            y = hip.y + GoodMorningGeometry.TORSO_LENGTH * spineUnit.y
        )
        val head = Point2D(
            x = shoulder.x + GoodMorningGeometry.HEAD_OFFSET_ALONG_SPINE * spineUnit.x,
            y = shoulder.y + GoodMorningGeometry.HEAD_OFFSET_ALONG_SPINE * spineUnit.y
        )
        val barbellCenter = Point2D(
            x = lerp(hip.x, shoulder.x, 0.86f) + upperBackNormal.x * 5.8f,
            y = lerp(hip.y, shoulder.y, 0.86f) + upperBackNormal.y * 5.8f
        )

        val knee = solveTwoBoneIk(
            root = hip,
            target = GoodMorningGeometry.ANKLE,
            upperLength = GoodMorningGeometry.FEMUR_LENGTH,
            lowerLength = GoodMorningGeometry.TIBIA_LENGTH,
            bendSign = 1f
        )
        val elbow = solveTwoBoneIk(
            root = shoulder,
            target = barbellCenter,
            upperLength = GoodMorningGeometry.UPPER_ARM_LENGTH,
            lowerLength = GoodMorningGeometry.FOREARM_LENGTH,
            bendSign = 1f
        )

        return GoodMorningPose(
            hip = hip,
            shoulder = shoulder,
            head = head,
            knee = knee,
            ankle = GoodMorningGeometry.ANKLE,
            heel = GoodMorningGeometry.HEEL,
            toe = GoodMorningGeometry.TOE,
            barbellCenter = barbellCenter,
            elbow = elbow,
            muscleActivation = smoothStep(clamped)
        )
    }
}

object GoodMorningIllustration : ExerciseVectorIllustration {
    override val key: String = "good_morning"
    override val thumbnailProgress: Float = 0.72f
    override val cycleDurationMs: Int = 4200

    override fun DrawScope.draw(
        progress: Float,
        palette: ExerciseVectorPalette,
        mode: ExerciseVisualMode
    ) {
        drawRect(color = palette.canvasBackground)
        val pose = GoodMorningKinematics.computePose(progress)
        val transform = computeViewportTransform(
            canvasSize = size,
            fullWidth = GoodMorningGeometry.CANVAS_WIDTH,
            fullHeight = GoodMorningGeometry.CANVAS_HEIGHT,
            thumbBounds = GoodMorningGeometry.THUMB_BOUNDS,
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
                drawDashedMotionArc(
                    pivot = pose.hip,
                    radius = GoodMorningGeometry.TORSO_LENGTH,
                    startAngleDeg = GoodMorningGeometry.SPINE_TOP_ANGLE_DEG,
                    sweepAngleDeg = GoodMorningGeometry.SPINE_BOTTOM_ANGLE_DEG -
                        GoodMorningGeometry.SPINE_TOP_ANGLE_DEG,
                    palette = palette
                )
            }

            // Far leg
            val shift = Point2D(4f, 0f)
            drawAnatomicalSideLeg(
                hip = Point2D(pose.hip.x + shift.x, pose.hip.y),
                knee = Point2D(pose.knee.x + shift.x, pose.knee.y),
                ankle = Point2D(pose.ankle.x + shift.x, pose.ankle.y),
                heel = Point2D(pose.heel.x + shift.x, pose.heel.y),
                toe = Point2D(pose.toe.x + shift.x, pose.toe.y),
                facingRight = true,
                isFarLeg = true,
                palette = palette
            )

            // Torso & head (drawn before near thigh so shorts & hip connect cleanly)
            drawAnatomicalSideTorsoAndHead(
                hip = pose.hip,
                shoulder = pose.shoulder,
                head = pose.head,
                facingRight = true,
                palette = palette,
                lowerBackAccent = pose.muscleActivation
            )

            // Near leg + shorts + posterior chain highlights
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
                torsoShoulder = pose.shoulder,
                muscleHighlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE,
                muscleActivation = pose.muscleActivation
            )

            // Barbell plate on upper back + arm gripping bar
            drawWeightPlate(center = pose.barbellCenter, radius = 13.5f, palette = palette, depthShiftX = -1.8f)
            drawAnatomicalSideArm(
                shoulder = pose.shoulder,
                elbow = pose.elbow,
                hand = pose.barbellCenter,
                facingRight = true,
                isFarArm = false,
                palette = palette
            )
        }
    }
}

@Preview(name = "Good Morning - Hinge (Dark)", showBackground = true)
@Composable
private fun GoodMorningDarkPreview() {
    LiftTheme(appTheme = AppTheme.ORCA, darkTheme = true) {
        val palette = rememberExerciseVectorPalette()
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            with(GoodMorningIllustration) {
                draw(progress = 1f, palette = palette, mode = ExerciseVisualMode.HERO_ANIMATED)
            }
        }
    }
}

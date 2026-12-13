package com.eugene.lift.ui.components.exerciseillustration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class PendulumSquatKinematicsTest {

    private fun distance(a: Point2D, b: Point2D): Float = hypot(a.x - b.x, a.y - b.y)

    private fun assertFinite(label: String, point: Point2D) {
        assertTrue("$label.x is not finite: ${point.x}", point.x.isFinite())
        assertTrue("$label.y is not finite: ${point.y}", point.y.isFinite())
    }

    @Test
    fun `computePose preserves exact IK bone lengths across squat progression`() {
        val samples = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        val tolerance = 0.05f

        samples.forEach { progress ->
            val pose = PendulumSquatKinematics.computePose(progress)
            assertEquals(
                "Femur length mismatch at progress=$progress",
                PendulumSquatGeometry.FEMUR_LENGTH,
                distance(pose.hip, pose.knee),
                tolerance
            )
            assertEquals(
                "Tibia length mismatch at progress=$progress",
                PendulumSquatGeometry.TIBIA_LENGTH,
                distance(pose.knee, pose.ankle),
                tolerance
            )
            assertEquals(
                "Upper arm length mismatch at progress=$progress",
                PendulumSquatGeometry.UPPER_ARM_LENGTH,
                distance(pose.shoulder, pose.elbow),
                tolerance
            )
            assertEquals(
                "Forearm length mismatch at progress=$progress",
                PendulumSquatGeometry.FOREARM_LENGTH,
                distance(pose.elbow, pose.handle),
                tolerance
            )
        }
    }

    @Test
    fun `computePose clamps out of range progress and yields finite coordinates`() {
        listOf(-0.5f, 1.5f).forEach { progress ->
            val pose = PendulumSquatKinematics.computePose(progress)
            listOf(
                "topPivot" to pose.topPivot,
                "lowerPivot" to pose.lowerPivot,
                "counterweight" to pose.counterweight,
                "yoke" to pose.yoke,
                "weightCenter" to pose.weightCenter,
                "weightHornEnd" to pose.weightHornEnd,
                "carriageLowerJoint" to pose.carriageLowerJoint,
                "backPadBottom" to pose.backPadBottom,
                "backPadTop" to pose.backPadTop,
                "shoulderPadFront" to pose.shoulderPadFront,
                "handle" to pose.handle,
                "hip" to pose.hip,
                "shoulder" to pose.shoulder,
                "head" to pose.head,
                "knee" to pose.knee,
                "ankle" to pose.ankle,
                "heel" to pose.heel,
                "toe" to pose.toe,
                "elbow" to pose.elbow
            ).forEach { (name, pt) -> assertFinite(name, pt) }
        }

        val clampedLow = PendulumSquatKinematics.computePose(-0.5f)
        val zero = PendulumSquatKinematics.computePose(0f)
        assertEquals(zero.hip.x, clampedLow.hip.x, 0.001f)
        assertEquals(zero.hip.y, clampedLow.hip.y, 0.001f)

        val clampedHigh = PendulumSquatKinematics.computePose(1.5f)
        val one = PendulumSquatKinematics.computePose(1f)
        assertEquals(one.hip.x, clampedHigh.hip.x, 0.001f)
        assertEquals(one.hip.y, clampedHigh.hip.y, 0.001f)
    }

    @Test
    fun `computePose preserves rigid overhead pendulum boom radii around top pivot`() {
        val topPose = PendulumSquatKinematics.computePose(0f)
        val expectedYokeRadius = distance(topPose.topPivot, topPose.yoke)
        val expectedCounterweightRadius = distance(topPose.topPivot, topPose.counterweight)
        val expectedWeightRadius = distance(topPose.topPivot, topPose.weightCenter)
        val tolerance = 0.05f

        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val pose = PendulumSquatKinematics.computePose(progress)
            assertEquals(expectedYokeRadius, distance(pose.topPivot, pose.yoke), tolerance)
            assertEquals(expectedCounterweightRadius, distance(pose.topPivot, pose.counterweight), tolerance)
            assertEquals(expectedWeightRadius, distance(pose.topPivot, pose.weightCenter), tolerance)
        }
    }

    @Test
    fun `computePose satisfies left-facing Matrix pendulum squat biomechanics`() {
        val samples = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        var previousHipY = Float.NEGATIVE_INFINITY
        var previousYokeY = Float.NEGATIVE_INFINITY
        var previousWeightY = Float.NEGATIVE_INFINITY
        var previousCounterweightY = Float.POSITIVE_INFINITY

        samples.forEach { progress ->
            val pose = PendulumSquatKinematics.computePose(progress)
            assertEquals(PendulumSquatGeometry.ANKLE.x, pose.ankle.x, 0.001f)
            assertEquals(PendulumSquatGeometry.ANKLE.y, pose.ankle.y, 0.001f)
            assertEquals(PendulumSquatGeometry.HEEL.x, pose.heel.x, 0.001f)
            assertEquals(PendulumSquatGeometry.HEEL.y, pose.heel.y, 0.001f)
            assertEquals(PendulumSquatGeometry.TOE.x, pose.toe.x, 0.001f)
            assertEquals(PendulumSquatGeometry.TOE.y, pose.toe.y, 0.001f)

            assertTrue("Hip Y must descend monotonically", pose.hip.y > previousHipY)
            assertTrue("Yoke Y must descend monotonically", pose.yoke.y > previousYokeY)
            assertTrue("Rear weight horn must descend monotonically", pose.weightCenter.y > previousWeightY)
            assertTrue("Front counterweight must rise monotonically", pose.counterweight.y < previousCounterweightY)

            previousHipY = pose.hip.y
            previousYokeY = pose.yoke.y
            previousWeightY = pose.weightCenter.y
            previousCounterweightY = pose.counterweight.y
        }

        val bottom = PendulumSquatKinematics.computePose(1f)
        assertTrue("Hip crease must reach below knee at full depth", bottom.hip.y > bottom.knee.y)
        assertTrue("Knee must track left/forward of hip", bottom.knee.x < bottom.hip.x)
        assertTrue("Knee must track left/forward over toes ahead of ankle", bottom.knee.x < bottom.ankle.x)
        assertTrue("Elbow must stay behind left-facing handle", bottom.elbow.x > bottom.handle.x)
    }

    @Test
    fun `defaultRepTempo maps cycle boundaries and stays within unit interval`() {
        assertEquals(0f, defaultRepTempo(0f), 0.001f)
        assertEquals(1f, defaultRepTempo(0.5f), 0.001f)
        assertEquals(0f, defaultRepTempo(1f), 0.001f)

        for (step in 0..20) {
            val fraction = step / 20f
            val depth = defaultRepTempo(fraction)
            assertTrue("Depth out of [0, 1] at $fraction: $depth", depth in 0f..1f)
        }
    }

    @Test
    fun `ExerciseVectorCatalog resolves pendulum_squat and ignores unknown keys`() {
        assertSame(PendulumSquatIllustration, ExerciseVectorCatalog.get("pendulum_squat"))
        assertTrue(ExerciseVectorCatalog.hasVector("pendulum_squat"))
        assertNull(ExerciseVectorCatalog.get(null))
        assertNull(ExerciseVectorCatalog.get(""))
        assertNull(ExerciseVectorCatalog.get("unknown_exercise_key"))
    }
}

package com.eugene.lift.ui.components.exerciseillustration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class ExerciseVectorIllustrationsKinematicsTest {

    private fun distance(a: Point2D, b: Point2D): Float = hypot(a.x - b.x, a.y - b.y)

    private fun assertFinite(label: String, point: Point2D) {
        assertTrue("$label.x is not finite: ${point.x}", point.x.isFinite())
        assertTrue("$label.y is not finite: ${point.y}", point.y.isFinite())
    }

    @Test
    fun `concentricFirstRepTempo maps cycle boundaries and stays within unit interval`() {
        assertEquals(0f, concentricFirstRepTempo(0f), 0.001f)
        assertEquals(1f, concentricFirstRepTempo(0.4f), 0.001f)
        assertEquals(0f, concentricFirstRepTempo(1f), 0.001f)

        for (step in 0..20) {
            val fraction = step / 20f
            val intensity = concentricFirstRepTempo(fraction)
            assertTrue("Intensity out of [0, 1] at $fraction: $intensity", intensity in 0f..1f)
        }
    }

    @Test
    fun `MachineLateralRaiseKinematics maintains symmetry and lifts arms and stack`() {
        var previousElbowY = Float.POSITIVE_INFINITY
        var previousStackLift = Float.NEGATIVE_INFINITY

        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val pose = MachineLateralRaiseKinematics.computePose(progress)
            assertEquals(pose.leftElbow.y, pose.rightElbow.y, 0.001f)
            assertEquals(pose.leftHand.y, pose.rightHand.y, 0.001f)
            assertEquals(
                abs(MachineLateralRaiseGeometry.CENTER_X - pose.leftElbow.x),
                abs(pose.rightElbow.x - MachineLateralRaiseGeometry.CENTER_X),
                0.001f
            )
            assertEquals(
                MachineLateralRaiseGeometry.UPPER_ARM_LENGTH,
                distance(pose.rightShoulder, pose.rightElbow),
                0.05f
            )
            assertEquals(
                MachineLateralRaiseGeometry.FOREARM_LENGTH,
                distance(pose.rightElbow, pose.rightHand),
                0.05f
            )
            assertTrue("Elbows must rise monotonically", pose.rightElbow.y < previousElbowY)
            assertTrue("Weight stack must lift monotonically", pose.weightStackLift > previousStackLift)
            previousElbowY = pose.rightElbow.y
            previousStackLift = pose.weightStackLift
        }

        listOf(-0.5f, 1.5f).forEach { progress ->
            val pose = MachineLateralRaiseKinematics.computePose(progress)
            listOf(
                "leftElbow" to pose.leftElbow,
                "rightElbow" to pose.rightElbow,
                "leftHand" to pose.leftHand,
                "rightHand" to pose.rightHand
            ).forEach { (name, pt) -> assertFinite(name, pt) }
        }
    }

    @Test
    fun `InclineChestPressKinematics preserves pivot radius and exact IK lengths`() {
        val topPose = InclineChestPressKinematics.computePose(0f)
        val expectedHandleRadius = distance(topPose.pivot, topPose.handle)
        val expectedWeightRadius = distance(topPose.pivot, topPose.weightCenter)
        var previousHandleX = Float.NEGATIVE_INFINITY
        var previousHandleY = Float.POSITIVE_INFINITY

        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val pose = InclineChestPressKinematics.computePose(progress)
            assertEquals(expectedHandleRadius, distance(pose.pivot, pose.handle), 0.05f)
            assertEquals(expectedWeightRadius, distance(pose.pivot, pose.weightCenter), 0.05f)
            assertEquals(
                InclineChestPressGeometry.UPPER_ARM_LENGTH,
                distance(pose.shoulder, pose.elbow),
                0.05f
            )
            assertEquals(
                InclineChestPressGeometry.FOREARM_LENGTH,
                distance(pose.elbow, pose.handle),
                0.05f
            )
            assertTrue("Handle must press forward", pose.handle.x > previousHandleX)
            assertTrue("Handle must press upward along incline", pose.handle.y < previousHandleY)
            previousHandleX = pose.handle.x
            previousHandleY = pose.handle.y
        }

        listOf(-0.5f, 1.5f).forEach { progress ->
            val pose = InclineChestPressKinematics.computePose(progress)
            assertFinite("handle", pose.handle)
            assertFinite("elbow", pose.elbow)
            assertFinite("weightCenter", pose.weightCenter)
        }
    }

    @Test
    fun `RopeTricepExtensionKinematics keeps elbow stationary and extends forearm downward`() {
        var previousHandY = Float.NEGATIVE_INFINITY
        var previousStackLift = Float.NEGATIVE_INFINITY
        var previousRopeSpread = Float.NEGATIVE_INFINITY

        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val pose = RopeTricepExtensionKinematics.computePose(progress)
            assertEquals(RopeTricepExtensionGeometry.SHOULDER.x, pose.shoulder.x, 0.001f)
            assertEquals(RopeTricepExtensionGeometry.SHOULDER.y, pose.shoulder.y, 0.001f)
            assertEquals(RopeTricepExtensionGeometry.ELBOW.x, pose.elbow.x, 0.001f)
            assertEquals(RopeTricepExtensionGeometry.ELBOW.y, pose.elbow.y, 0.001f)
            assertEquals(
                RopeTricepExtensionGeometry.FOREARM_LENGTH,
                distance(pose.elbow, pose.hand),
                0.05f
            )
            assertTrue("Hand must descend as triceps extend", pose.hand.y > previousHandY)
            assertTrue("Weight stack must rise monotonically", pose.weightStackLift > previousStackLift)
            assertTrue("Rope flare must widen monotonically", pose.ropeSpread > previousRopeSpread)
            previousHandY = pose.hand.y
            previousStackLift = pose.weightStackLift
            previousRopeSpread = pose.ropeSpread
        }

        listOf(-0.5f, 1.5f).forEach { progress ->
            val pose = RopeTricepExtensionKinematics.computePose(progress)
            assertFinite("hand", pose.hand)
            assertFinite("carabiner", pose.carabiner)
            assertFinite("nearRopeEnd", pose.nearRopeEnd)
            assertFinite("farRopeEnd", pose.farRopeEnd)
        }
    }

    @Test
    fun `LungesKinematics maintains exact femur and tibia IK lengths while hip descends`() {
        var previousHipY = Float.NEGATIVE_INFINITY

        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val pose = LungesKinematics.computePose(progress)
            assertEquals(LungesGeometry.FEMUR_LENGTH, distance(pose.hip, pose.frontKnee), 0.05f)
            assertEquals(LungesGeometry.TIBIA_LENGTH, distance(pose.frontKnee, pose.frontAnkle), 0.05f)
            assertEquals(LungesGeometry.FEMUR_LENGTH, distance(pose.hip, pose.rearKnee), 0.05f)
            assertEquals(LungesGeometry.TIBIA_LENGTH, distance(pose.rearKnee, pose.rearAnkle), 0.05f)
            assertTrue("Hip must descend monotonically", pose.hip.y > previousHipY)
            previousHipY = pose.hip.y
        }

        val bottom = LungesKinematics.computePose(1f)
        assertTrue("Front knee must track forward of hip", bottom.frontKnee.x > bottom.hip.x)
        assertTrue("Rear knee must stay below hip", bottom.rearKnee.y > bottom.hip.y)

        listOf(-0.5f, 1.5f).forEach { progress ->
            val pose = LungesKinematics.computePose(progress)
            assertFinite("frontKnee", pose.frontKnee)
            assertFinite("rearKnee", pose.rearKnee)
        }
    }

    @Test
    fun `ConcentrationCurlKinematics preserves forearm radius and curls upward`() {
        var previousHandY = Float.POSITIVE_INFINITY

        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val pose = ConcentrationCurlKinematics.computePose(progress)
            assertEquals(
                ConcentrationCurlGeometry.FOREARM_LENGTH,
                distance(pose.elbow, pose.hand),
                0.05f
            )
            assertTrue("Hand must curl upward monotonically", pose.hand.y < previousHandY)
            previousHandY = pose.hand.y
        }

        listOf(-0.5f, 1.5f).forEach { progress ->
            val pose = ConcentrationCurlKinematics.computePose(progress)
            assertFinite("hand", pose.hand)
        }
    }

    @Test
    fun `ShrugsKinematics elevates shoulders symmetrically with finite coordinates`() {
        var previousShoulderY = Float.POSITIVE_INFINITY

        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val pose = ShrugsKinematics.computePose(progress)
            assertEquals(pose.leftShoulder.y, pose.rightShoulder.y, 0.001f)
            assertEquals(pose.leftHand.y, pose.rightHand.y, 0.001f)
            assertTrue("Shoulders must elevate monotonically", pose.leftShoulder.y < previousShoulderY)
            previousShoulderY = pose.leftShoulder.y
        }

        listOf(-0.5f, 1.5f).forEach { progress ->
            val pose = ShrugsKinematics.computePose(progress)
            assertFinite("leftShoulder", pose.leftShoulder)
            assertFinite("rightHand", pose.rightHand)
        }
    }

    @Test
    fun `DeclineChestPressKinematics preserves pivot radius and exact IK lengths`() {
        val startPose = DeclineChestPressKinematics.computePose(0f)
        val expectedHandleRadius = distance(startPose.pivot, startPose.handle)
        val expectedWeightRadius = distance(startPose.pivot, startPose.weightCenter)
        var previousHandleX = Float.NEGATIVE_INFINITY
        var previousHandleY = Float.NEGATIVE_INFINITY
        var previousWeightY = Float.POSITIVE_INFINITY

        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val pose = DeclineChestPressKinematics.computePose(progress)
            assertEquals(expectedHandleRadius, distance(pose.pivot, pose.handle), 0.05f)
            assertEquals(expectedWeightRadius, distance(pose.pivot, pose.weightCenter), 0.05f)
            assertEquals(DeclineChestPressGeometry.UPPER_ARM_LENGTH, distance(pose.shoulder, pose.elbow), 0.05f)
            assertEquals(DeclineChestPressGeometry.FOREARM_LENGTH, distance(pose.elbow, pose.handle), 0.05f)
            assertTrue("Handle must press forward", pose.handle.x > previousHandleX)
            assertTrue("Handle must press downward along decline", pose.handle.y > previousHandleY)
            assertTrue("Counterweight plate must rise", pose.weightCenter.y < previousWeightY)
            previousHandleX = pose.handle.x
            previousHandleY = pose.handle.y
            previousWeightY = pose.weightCenter.y
        }

        listOf(-0.5f, 1.5f).forEach { progress ->
            val pose = DeclineChestPressKinematics.computePose(progress)
            assertFinite("handle", pose.handle)
            assertFinite("elbow", pose.elbow)
        }
    }

    @Test
    fun `SeatedCalfRaiseKinematics maintains femur and tibia IK lengths while knee and heel lift`() {
        var previousHeelY = Float.POSITIVE_INFINITY
        var previousKneeY = Float.POSITIVE_INFINITY

        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val pose = SeatedCalfRaiseKinematics.computePose(progress)
            assertEquals(SeatedCalfRaiseGeometry.FEMUR_LENGTH, distance(pose.hip, pose.knee), 0.05f)
            assertEquals(SeatedCalfRaiseGeometry.TIBIA_LENGTH, distance(pose.knee, pose.ankle), 0.05f)
            assertTrue("Heel must rise monotonically", pose.heel.y < previousHeelY)
            assertTrue("Knee must lift lever pad monotonically", pose.knee.y < previousKneeY)
            previousHeelY = pose.heel.y
            previousKneeY = pose.knee.y
        }

        listOf(-0.5f, 1.5f).forEach { progress ->
            val pose = SeatedCalfRaiseKinematics.computePose(progress)
            assertFinite("knee", pose.knee)
            assertFinite("weightCenter", pose.weightCenter)
        }
    }

    @Test
    fun `GoodMorningKinematics maintains exact IK lengths and hinges torso forward`() {
        var previousHipX = Float.POSITIVE_INFINITY
        var previousShoulderY = Float.NEGATIVE_INFINITY

        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val pose = GoodMorningKinematics.computePose(progress)
            assertEquals(GoodMorningGeometry.FEMUR_LENGTH, distance(pose.hip, pose.knee), 0.05f)
            assertEquals(GoodMorningGeometry.TIBIA_LENGTH, distance(pose.knee, pose.ankle), 0.05f)
            assertEquals(GoodMorningGeometry.UPPER_ARM_LENGTH, distance(pose.shoulder, pose.elbow), 0.05f)
            assertEquals(GoodMorningGeometry.FOREARM_LENGTH, distance(pose.elbow, pose.barbellCenter), 0.05f)
            assertTrue("Hips must hinge backward", pose.hip.x < previousHipX)
            assertTrue("Shoulders must hinge forward-down", pose.shoulder.y > previousShoulderY)
            previousHipX = pose.hip.x
            previousShoulderY = pose.shoulder.y
        }

        listOf(-0.5f, 1.5f).forEach { progress ->
            val pose = GoodMorningKinematics.computePose(progress)
            assertFinite("knee", pose.knee)
            assertFinite("barbellCenter", pose.barbellCenter)
        }
    }

    @Test
    fun `ExerciseVectorCatalog resolves all 10 registered vector illustrations`() {
        assertSame(PendulumSquatIllustration, ExerciseVectorCatalog.get("pendulum_squat"))
        assertSame(MachineLateralRaiseIllustration, ExerciseVectorCatalog.get("machine_lateral_raise"))
        assertSame(InclineChestPressMachineIllustration, ExerciseVectorCatalog.get("incline_chest_press_machine"))
        assertSame(RopeTricepExtensionIllustration, ExerciseVectorCatalog.get("rope_tricep_extension"))
        assertSame(LungesIllustration, ExerciseVectorCatalog.get("lunges"))
        assertSame(ConcentrationCurlIllustration, ExerciseVectorCatalog.get("concentration_curl"))
        assertSame(ShrugsIllustration, ExerciseVectorCatalog.get("shrugs"))
        assertSame(DeclineChestPressMachineIllustration, ExerciseVectorCatalog.get("decline_chest_press_machine"))
        assertSame(SeatedCalfRaiseIllustration, ExerciseVectorCatalog.get("seated_calf_raise"))
        assertSame(GoodMorningIllustration, ExerciseVectorCatalog.get("good_morning"))
    }
}

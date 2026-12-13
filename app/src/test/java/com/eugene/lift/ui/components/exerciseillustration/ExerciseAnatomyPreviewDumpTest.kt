package com.eugene.lift.ui.components.exerciseillustration

import org.junit.Test
import java.io.File
import java.util.Locale
import kotlin.math.hypot

/**
 * Pure-Kotlin JVM visual verification dumper that renders the minimalist stickman
 * geometry and kinematics poses as SVG + HTML contact sheet. Dormant unless
 * `LIFT_RENDER_PREVIEW_DIR` or `-Dlift.renderPreviewDir=<path>` is provided.
 */
class ExerciseAnatomyPreviewDumpTest {

    private data class SvgPalette(
        val bg: String,
        val floor: String,
        val frame: String,
        val frameAccent: String,
        val pad: String,
        val plate: String,
        val body: String,
        val farLimb: String,
        val seam: String,
        val primaryMuscle: String,
        val primaryGlow: String,
        val secondaryMuscle: String,
        val secondaryGlow: String
    )

    private fun lightPalette() = SvgPalette(
        bg = "#F1ECF4",
        floor = "#CAC4CF",
        frame = "#928E98",
        frameAccent = "#9F9BA4",
        pad = "#6B7280",
        plate = "#4B5563",
        body = "#1C1B20",
        farLimb = "#A4A0AC",
        seam = "#F1ECF4",
        primaryMuscle = "#625690",
        primaryGlow = "#CFC5EA",
        secondaryMuscle = "#7D5262",
        secondaryGlow = "#D9C5D0"
    )

    private fun darkPalette() = SvgPalette(
        bg = "#171C24",
        floor = "#414B57",
        frame = "#656D7A",
        frameAccent = "#5A6270",
        pad = "#323A46",
        plate = "#454E5C",
        body = "#EEF2F7",
        farLimb = "#6B7280",
        seam = "#171C24",
        primaryMuscle = "#CCBEFF",
        primaryGlow = "#494764",
        secondaryMuscle = "#EFB8C8",
        secondaryGlow = "#534452"
    )

    private fun f(v: Float): String = String.format(Locale.US, "%.2f", v)

    private fun unitDir(a: Point2D, b: Point2D): Point2D {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len = hypot(dx, dy).coerceAtLeast(0.001f)
        return Point2D(dx / len, dy / len)
    }

    private fun sideLimbAnterior(u: Point2D, facingRight: Boolean): Point2D =
        if (facingRight) Point2D(u.y, -u.x) else Point2D(-u.y, u.x)

    private fun sideTorsoAnterior(u: Point2D, facingRight: Boolean): Point2D =
        if (facingRight) Point2D(-u.y, u.x) else Point2D(u.y, -u.x)

    private fun lerpPoint(a: Point2D, b: Point2D, t: Float, normal: Point2D = Point2D(0f, 0f), offset: Float = 0f) =
        Point2D(lerp(a.x, b.x, t) + normal.x * offset, lerp(a.y, b.y, t) + normal.y * offset)

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: String, w: Float): String =
        """<line x1="${f(x1)}" y1="${f(y1)}" x2="${f(x2)}" y2="${f(y2)}" stroke="$color" stroke-width="${f(w)}" stroke-linecap="round"/>"""

    private fun polyline(pts: List<Point2D>, color: String, w: Float): String {
        val d = pts.mapIndexed { idx, pt ->
            val cmd = if (idx == 0) "M" else "L"
            "$cmd${f(pt.x)},${f(pt.y)}"
        }.joinToString(" ")
        return """<path d="$d" fill="none" stroke="$color" stroke-width="${f(w)}" stroke-linecap="round" stroke-linejoin="round"/>"""
    }

    private fun StringBuilder.appendMuscleGlowLine(
        start: Point2D,
        end: Point2D,
        width: Float,
        glowColor: String,
        coreColor: String
    ) {
        append(line(start.x, start.y, end.x, end.y, glowColor, width + 2.6f))
        append(line(start.x, start.y, end.x, end.y, coreColor, width))
    }

    private fun StringBuilder.appendSideTorsoAndHead(
        hip: Point2D,
        shoulder: Point2D,
        head: Point2D,
        facingRight: Boolean,
        p: SvgPalette,
        lowerBackAccent: Boolean = false
    ) {
        val neckDist = hypot(head.x - shoulder.x, head.y - shoulder.y)
        val visualHead = if (neckDist > 12.6f) {
            val neckU = unitDir(shoulder, head)
            Point2D(shoulder.x + neckU.x * 12.6f, shoulder.y + neckU.y * 12.6f)
        } else {
            head
        }
        append(line(hip.x, hip.y, shoulder.x, shoulder.y, p.seam, 11.0f))
        append(line(hip.x, hip.y, shoulder.x, shoulder.y, p.body, 8.4f))
        append(line(shoulder.x, shoulder.y, visualHead.x, visualHead.y, p.body, 4.0f))
        append("""<circle cx="${f(visualHead.x)}" cy="${f(visualHead.y)}" r="6.60" fill="${p.body}"/>""")
        if (lowerBackAccent) {
            val spineU = unitDir(hip, shoulder)
            val ant = sideTorsoAnterior(spineU, facingRight)
            val post = Point2D(-ant.x, -ant.y)
            appendMuscleGlowLine(
                start = lerpPoint(hip, shoulder, 0.14f, post, 0.8f),
                end = lerpPoint(hip, shoulder, 0.44f, post, 0.8f),
                width = 4.0f,
                glowColor = p.secondaryGlow,
                coreColor = p.secondaryMuscle
            )
        }
    }

    private fun StringBuilder.appendSideLeg(
        hip: Point2D,
        knee: Point2D,
        ankle: Point2D,
        heel: Point2D,
        toe: Point2D,
        facingRight: Boolean,
        isFar: Boolean,
        p: SvgPalette,
        highlight: SideLegMuscleHighlight = SideLegMuscleHighlight.NONE
    ) {
        val fill = if (isFar) p.farLimb else p.body
        if (!isFar) {
            append(line(hip.x, hip.y, knee.x, knee.y, p.seam, 10.8f))
            append(line(knee.x, knee.y, ankle.x, ankle.y, p.seam, 7.8f))
        }
        append(line(hip.x, hip.y, knee.x, knee.y, fill, 8.2f))
        append(line(knee.x, knee.y, ankle.x, ankle.y, fill, 5.2f))
        val footMid = Point2D((heel.x + toe.x) * 0.5f, (heel.y + toe.y) * 0.5f)
        append(line(ankle.x, ankle.y, footMid.x, footMid.y, fill, 4.2f))
        append(line(heel.x, heel.y, toe.x, toe.y, fill, 4.2f))

        if (!isFar && highlight != SideLegMuscleHighlight.NONE) {
            val dir = if (facingRight) 1f else -1f
            when (highlight) {
                SideLegMuscleHighlight.NONE -> Unit
                SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE -> {
                    val ant = sideLimbAnterior(unitDir(hip, knee), facingRight)
                    appendMuscleGlowLine(
                        start = lerpPoint(hip, knee, 0.16f, ant, 0.5f),
                        end = lerpPoint(hip, knee, 0.82f, ant, 0.5f),
                        width = 4.6f,
                        glowColor = p.primaryGlow,
                        coreColor = p.primaryMuscle
                    )
                    append("""<circle cx="${f(hip.x - dir * 1.8f)}" cy="${f(hip.y)}" r="4.60" fill="${p.secondaryGlow}"/>""")
                    append("""<circle cx="${f(hip.x - dir * 1.8f)}" cy="${f(hip.y)}" r="3.40" fill="${p.secondaryMuscle}"/>""")
                }
                SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE -> {
                    val ant = sideLimbAnterior(unitDir(hip, knee), facingRight)
                    val post = Point2D(-ant.x, -ant.y)
                    appendMuscleGlowLine(
                        start = lerpPoint(hip, knee, 0.16f, post, 0.5f),
                        end = lerpPoint(hip, knee, 0.82f, post, 0.5f),
                        width = 4.6f,
                        glowColor = p.primaryGlow,
                        coreColor = p.primaryMuscle
                    )
                    append("""<circle cx="${f(hip.x - dir * 1.8f)}" cy="${f(hip.y)}" r="4.60" fill="${p.secondaryGlow}"/>""")
                    append("""<circle cx="${f(hip.x - dir * 1.8f)}" cy="${f(hip.y)}" r="3.40" fill="${p.secondaryMuscle}"/>""")
                }
                SideLegMuscleHighlight.CALVES -> {
                    val ant = sideLimbAnterior(unitDir(knee, ankle), facingRight)
                    val post = Point2D(-ant.x, -ant.y)
                    appendMuscleGlowLine(
                        start = lerpPoint(knee, ankle, 0.14f, post, 0.5f),
                        end = lerpPoint(knee, ankle, 0.68f, post, 0.5f),
                        width = 3.4f,
                        glowColor = p.primaryGlow,
                        coreColor = p.primaryMuscle
                    )
                }
            }
        }
    }

    private fun StringBuilder.appendSideArm(
        shoulder: Point2D,
        elbow: Point2D,
        hand: Point2D,
        facingRight: Boolean,
        isFar: Boolean,
        p: SvgPalette,
        highlight: SideArmMuscleHighlight = SideArmMuscleHighlight.NONE,
        isDeclineChest: Boolean = false
    ) {
        val fill = if (isFar) p.farLimb else p.body
        if (!isFar) {
            append(line(shoulder.x, shoulder.y, elbow.x, elbow.y, p.seam, 7.8f))
            append(line(elbow.x, elbow.y, hand.x, hand.y, p.seam, 6.8f))
        }
        append(line(shoulder.x, shoulder.y, elbow.x, elbow.y, fill, 5.4f))
        append(line(elbow.x, elbow.y, hand.x, hand.y, fill, 4.4f))

        if (!isFar && highlight != SideArmMuscleHighlight.NONE) {
            val dir = if (facingRight) 1f else -1f
            val ant = sideLimbAnterior(unitDir(shoulder, elbow), facingRight)
            val post = Point2D(-ant.x, -ant.y)
            when (highlight) {
                SideArmMuscleHighlight.NONE -> Unit
                SideArmMuscleHighlight.BICEPS -> {
                    appendMuscleGlowLine(
                        start = lerpPoint(shoulder, elbow, 0.16f, ant, 0.4f),
                        end = lerpPoint(shoulder, elbow, 0.80f, ant, 0.4f),
                        width = 3.6f,
                        glowColor = p.primaryGlow,
                        coreColor = p.primaryMuscle
                    )
                }
                SideArmMuscleHighlight.TRICEPS -> {
                    appendMuscleGlowLine(
                        start = lerpPoint(shoulder, elbow, 0.16f, post, 0.4f),
                        end = lerpPoint(shoulder, elbow, 0.80f, post, 0.4f),
                        width = 3.6f,
                        glowColor = p.primaryGlow,
                        coreColor = p.primaryMuscle
                    )
                }
                SideArmMuscleHighlight.UPPER_CHEST_AND_ARM -> {
                    appendMuscleGlowLine(
                        start = Point2D(shoulder.x + dir * 2.8f, shoulder.y + if (isDeclineChest) 8f else 2f),
                        end = Point2D(shoulder.x + dir * 4.5f, shoulder.y + if (isDeclineChest) 17f else 11f),
                        width = 4.0f,
                        glowColor = p.primaryGlow,
                        coreColor = p.primaryMuscle
                    )
                    appendMuscleGlowLine(
                        start = lerpPoint(shoulder, elbow, 0.22f),
                        end = lerpPoint(shoulder, elbow, 0.72f),
                        width = 3.0f,
                        glowColor = p.secondaryGlow,
                        coreColor = p.secondaryMuscle
                    )
                }
            }
        }
    }

    private fun StringBuilder.appendFrontUpperAndLegs(
        centerX: Float,
        headCenter: Point2D,
        leftShoulder: Point2D,
        rightShoulder: Point2D,
        leftElbow: Point2D,
        rightElbow: Point2D,
        leftHand: Point2D,
        rightHand: Point2D,
        pelvisY: Float,
        trapPeakY: Float,
        lHip: Point2D,
        rHip: Point2D,
        lKnee: Point2D,
        rKnee: Point2D,
        lAnk: Point2D,
        rAnk: Point2D,
        isSeated: Boolean,
        overlay: FrontUpperBodyMuscleOverlay,
        p: SvgPalette
    ) {
        listOf(Triple(lHip, lKnee, lAnk), Triple(rHip, rKnee, rAnk)).forEach { (h, k, a) ->
            if (isSeated) {
                append(line(h.x, h.y, k.x, k.y, p.farLimb, 8.2f))
                append(line(k.x, k.y, a.x, a.y, p.seam, 7.6f))
                append(line(k.x, k.y, a.x, a.y, p.body, 5.2f))
            } else {
                append(line(h.x, h.y, k.x, k.y, p.body, 8.2f))
                append(line(k.x, k.y, a.x, a.y, p.body, 5.2f))
            }
            append(line(a.x - 4.0f, a.y + 1.5f, a.x + 4.0f, a.y + 1.5f, p.body, 4.2f))
        }

        val torsoD = "M${f(leftShoulder.x + 2.5f)},${f(leftShoulder.y + 1.5f)} " +
            "L${f(rightShoulder.x - 2.5f)},${f(rightShoulder.y + 1.5f)} " +
            "L${f(centerX + 5.8f)},${f(pelvisY)} " +
            "L${f(centerX - 5.8f)},${f(pelvisY)} Z"
        append("""<path d="$torsoD" fill="${p.body}" stroke="${p.body}" stroke-width="5.2"/>""")
        append(line(leftShoulder.x, leftShoulder.y, rightShoulder.x, rightShoulder.y, p.body, 5.2f))
        val shoulderMidY = (leftShoulder.y + rightShoulder.y) * 0.5f
        append(line(centerX, shoulderMidY, headCenter.x, headCenter.y, p.body, 4.0f))
        append("""<circle cx="${f(headCenter.x)}" cy="${f(headCenter.y)}" r="6.80" fill="${p.body}"/>""")
        append(line(leftShoulder.x, leftShoulder.y, leftElbow.x, leftElbow.y, p.body, 5.4f))
        append(line(leftElbow.x, leftElbow.y, leftHand.x, leftHand.y, p.body, 4.4f))
        append(line(rightShoulder.x, rightShoulder.y, rightElbow.x, rightElbow.y, p.body, 5.4f))
        append(line(rightElbow.x, rightElbow.y, rightHand.x, rightHand.y, p.body, 4.4f))

        when (overlay) {
            FrontUpperBodyMuscleOverlay.LATERAL_DELTOIDS -> {
                listOf(leftShoulder to leftElbow, rightShoulder to rightElbow).forEach { (sh, el) ->
                    appendMuscleGlowLine(sh, lerpPoint(sh, el, 0.44f), 4.6f, p.primaryGlow, p.primaryMuscle)
                }
            }
            FrontUpperBodyMuscleOverlay.UPPER_TRAPS -> {
                listOf(leftShoulder to -1f, rightShoulder to 1f).forEach { (sh, sign) ->
                    appendMuscleGlowLine(
                        Point2D(centerX + sign * 2.4f, trapPeakY + 1.5f),
                        Point2D(sh.x - sign * 1.5f, sh.y - 0.5f),
                        4.0f,
                        p.primaryGlow,
                        p.primaryMuscle
                    )
                }
            }
        }
    }

    private fun svgCard(title: String, p: SvgPalette, body: StringBuilder.() -> Unit): String {
        val sb = StringBuilder()
        sb.append("""<div class="card"><div class="label">$title</div><svg viewBox="0 0 320 180" width="440" height="247">""")
        sb.append("""<rect width="320" height="180" fill="${p.bg}"/>""")
        sb.append(line(36f, 160f, 284f, 160f, p.floor, 1.6f))
        sb.body()
        sb.append("</svg></div>")
        return sb.toString()
    }

    @Test
    fun renderVisualPreviewsWhenRequested() {
        val dirPath = System.getenv("LIFT_RENDER_PREVIEW_DIR")
            ?: System.getProperty("lift.renderPreviewDir")
            ?: return
        val dir = File(dirPath).apply { mkdirs() }

        val cards = mutableListOf<String>()

        // 1 & 2: Pendulum Squat Light & Dark
        listOf("Pendulum Squat (Light)" to lightPalette(), "Pendulum Squat (Dark)" to darkPalette()).forEach { (title, p) ->
            val pose = PendulumSquatKinematics.computePose(0.68f)
            cards += svgCard(title, p) {
                append(line(64f, 154f, 248f, 154f, p.frame, 5.4f))
                append(line(96f, 34f, 96f, 154f, p.frame, 5.0f))
                append(line(112f, 26f, 112f, 154f, p.frame, 5.2f))
                append(line(118f, 114f, 168f, 146f, p.frame, 5.4f))
                append(line(208f, 154f, 230f, 104f, p.frame, 4.8f))
                append(line(pose.counterweight.x, pose.counterweight.y, pose.topPivot.x, pose.topPivot.y, p.frame, 5.2f))
                append(line(pose.topPivot.x, pose.topPivot.y, pose.yoke.x, pose.yoke.y, p.frame, 5.2f))
                append(line(pose.yoke.x, pose.yoke.y, pose.weightHornEnd.x, pose.weightHornEnd.y, p.frame, 5.2f))
                append("""<circle cx="${f(pose.weightCenter.x)}" cy="${f(pose.weightCenter.y)}" r="15" fill="${p.plate}"/>""")
                append(line(pose.backPadBottom.x, pose.backPadBottom.y, pose.backPadTop.x, pose.backPadTop.y, p.pad, 8.4f))
                appendSideLeg(
                    Point2D(pose.hip.x + 3.5f, pose.hip.y - 2f),
                    Point2D(pose.knee.x + 3.5f, pose.knee.y - 2f),
                    Point2D(pose.ankle.x + 3.5f, pose.ankle.y - 2f),
                    Point2D(pose.heel.x + 3.5f, pose.heel.y - 2f),
                    Point2D(pose.toe.x + 3.5f, pose.toe.y - 2f),
                    facingRight = false,
                    isFar = true,
                    p = p
                )
                appendSideTorsoAndHead(pose.hip, pose.shoulder, pose.head, facingRight = false, p = p)
                appendSideLeg(
                    pose.hip, pose.knee, pose.ankle, pose.heel, pose.toe,
                    facingRight = false, isFar = false, p = p,
                    highlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE
                )
                appendSideArm(pose.shoulder, pose.elbow, pose.handle, facingRight = false, isFar = false, p = p)
            }
        }

        // 3 & 4: Machine Lateral Raise Light & Dark
        val lr = MachineLateralRaiseKinematics.computePose(0.82f)
        listOf("Lateral Raise (Light)" to lightPalette(), "Lateral Raise (Dark)" to darkPalette()).forEach { (title, p) ->
            cards += svgCard(title, p) {
                append("""<rect x="148" y="56" width="24" height="46" rx="6" fill="${p.pad}"/>""")
                append("""<rect x="140" y="102" width="40" height="8" rx="4" fill="${p.pad}"/>""")
                appendFrontUpperAndLegs(
                    centerX = 160f,
                    headCenter = MachineLateralRaiseGeometry.HEAD_CENTER,
                    leftShoulder = lr.leftShoulder,
                    rightShoulder = lr.rightShoulder,
                    leftElbow = lr.leftElbow,
                    rightElbow = lr.rightElbow,
                    leftHand = lr.leftHand,
                    rightHand = lr.rightHand,
                    pelvisY = 100f,
                    trapPeakY = 48f,
                    lHip = Point2D(154f, 102f),
                    rHip = Point2D(166f, 102f),
                    lKnee = Point2D(149f, 116f),
                    rKnee = Point2D(171f, 116f),
                    lAnk = Point2D(148f, 150f),
                    rAnk = Point2D(172f, 150f),
                    isSeated = true,
                    overlay = FrontUpperBodyMuscleOverlay.LATERAL_DELTOIDS,
                    p = p
                )
            }
        }

        // 5: Shrugs
        val shrug = ShrugsKinematics.computePose(0.85f)
        cards += svgCard("Shrugs (Light)", lightPalette()) {
            val p = lightPalette()
            val trapY = 56f - shrug.shrugLift * 0.85f
            appendFrontUpperAndLegs(
                centerX = 160f,
                headCenter = ShrugsGeometry.HEAD_CENTER,
                leftShoulder = shrug.leftShoulder,
                rightShoulder = shrug.rightShoulder,
                leftElbow = shrug.leftElbow,
                rightElbow = shrug.rightElbow,
                leftHand = shrug.leftHand,
                rightHand = shrug.rightHand,
                pelvisY = 96f,
                trapPeakY = trapY,
                lHip = Point2D(154f, 96f),
                rHip = Point2D(166f, 96f),
                lKnee = Point2D(152f, 125f),
                rKnee = Point2D(168f, 125f),
                lAnk = Point2D(151f, 152f),
                rAnk = Point2D(169f, 152f),
                isSeated = false,
                overlay = FrontUpperBodyMuscleOverlay.UPPER_TRAPS,
                p = p
            )
        }

        // 6: Rope Triceps Extension
        val tri = RopeTricepExtensionKinematics.computePose(0.85f)
        cards += svgCard("Rope Triceps Extension", lightPalette()) {
            val p = lightPalette()
            appendSideLeg(tri.hip, tri.knee, tri.ankle, tri.heel, tri.toe, true, false, p)
            appendSideTorsoAndHead(tri.hip, tri.shoulder, tri.head, true, p)
            appendSideArm(tri.shoulder, tri.elbow, tri.hand, true, false, p, highlight = SideArmMuscleHighlight.TRICEPS)
        }

        // 7: Lunges
        val lunge = LungesKinematics.computePose(0.85f)
        cards += svgCard("Walking Lunges", lightPalette()) {
            val p = lightPalette()
            appendSideLeg(lunge.hip, lunge.rearKnee, lunge.rearAnkle, lunge.rearHeel, lunge.rearToe, true, true, p)
            appendSideTorsoAndHead(lunge.hip, lunge.shoulder, lunge.head, true, p)
            appendSideLeg(
                lunge.hip, lunge.frontKnee, lunge.frontAnkle, lunge.frontHeel, lunge.frontToe,
                true, false, p, highlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE
            )
            appendSideArm(
                lunge.shoulder,
                Point2D(lunge.shoulder.x, lerp(lunge.shoulder.y, lunge.frontHand.y, 0.5f)),
                lunge.frontHand,
                true,
                false,
                p
            )
        }

        // 8: Concentration Curl
        val curl = ConcentrationCurlKinematics.computePose(0.85f)
        cards += svgCard("Concentration Curl", lightPalette()) {
            val p = lightPalette()
            appendSideTorsoAndHead(curl.hip, curl.shoulder, curl.head, true, p)
            appendSideLeg(curl.hip, curl.knee, curl.ankle, curl.heel, curl.toe, true, false, p)
            appendSideArm(curl.shoulder, curl.elbow, curl.hand, true, false, p, highlight = SideArmMuscleHighlight.BICEPS)
        }

        // 9: Incline Chest Press
        val inc = InclineChestPressKinematics.computePose(0.75f)
        cards += svgCard("Incline Chest Press", lightPalette()) {
            val p = lightPalette()
            append(line(120f, 66f, 138f, 102f, p.pad, 8.4f))
            append(line(140f, 106f, 172f, 114f, p.pad, 7.6f))
            appendSideLeg(
                Point2D(inc.hip.x + 3.5f, inc.hip.y - 2.5f),
                Point2D(inc.knee.x + 3.5f, inc.knee.y - 2.5f),
                Point2D(inc.ankle.x + 3.5f, inc.ankle.y - 2.5f),
                Point2D(inc.heel.x + 3.5f, inc.heel.y - 2.5f),
                Point2D(inc.toe.x + 3.5f, inc.toe.y - 2.5f),
                true, true, p
            )
            appendSideTorsoAndHead(inc.hip, inc.shoulder, inc.head, true, p)
            appendSideLeg(inc.hip, inc.knee, inc.ankle, inc.heel, inc.toe, true, false, p)
            appendSideArm(
                inc.shoulder, inc.elbow, inc.handle, true, false, p,
                highlight = SideArmMuscleHighlight.UPPER_CHEST_AND_ARM
            )
        }

        // 10: Decline Chest Press
        val dec = DeclineChestPressKinematics.computePose(0.75f)
        cards += svgCard("Decline Chest Press", lightPalette()) {
            val p = lightPalette()
            append(line(121f, 60f, 129f, 100f, p.pad, 8.4f))
            append(line(132f, 104f, 168f, 110f, p.pad, 7.6f))
            appendSideLeg(
                Point2D(dec.hip.x + 3.5f, dec.hip.y - 2.5f),
                Point2D(dec.knee.x + 3.5f, dec.knee.y - 2.5f),
                Point2D(dec.ankle.x + 3.5f, dec.ankle.y - 2.5f),
                Point2D(dec.heel.x + 3.5f, dec.heel.y - 2.5f),
                Point2D(dec.toe.x + 3.5f, dec.toe.y - 2.5f),
                true, true, p
            )
            appendSideTorsoAndHead(dec.hip, dec.shoulder, dec.head, true, p)
            appendSideLeg(dec.hip, dec.knee, dec.ankle, dec.heel, dec.toe, true, false, p)
            appendSideArm(
                dec.shoulder, dec.elbow, dec.handle, true, false, p,
                highlight = SideArmMuscleHighlight.UPPER_CHEST_AND_ARM, isDeclineChest = true
            )
        }

        // 11: Seated Calf Raise
        val calfPose = SeatedCalfRaiseKinematics.computePose(0.85f)
        cards += svgCard("Seated Calf Raise", lightPalette()) {
            val p = lightPalette()
            append("""<rect x="116" y="106" width="38" height="8" rx="4" fill="${p.pad}"/>""")
            appendSideLeg(
                Point2D(calfPose.hip.x + 3.5f, calfPose.hip.y - 2f),
                Point2D(calfPose.knee.x + 3.5f, calfPose.knee.y - 2f),
                Point2D(calfPose.ankle.x + 3.5f, calfPose.ankle.y - 2f),
                Point2D(calfPose.heel.x + 3.5f, calfPose.heel.y - 2f),
                Point2D(calfPose.toe.x + 3.5f, calfPose.toe.y - 2f),
                true, true, p
            )
            appendSideTorsoAndHead(calfPose.hip, calfPose.shoulder, calfPose.head, true, p)
            appendSideLeg(
                calfPose.hip, calfPose.knee, calfPose.ankle, calfPose.heel, calfPose.toe,
                true, false, p, highlight = SideLegMuscleHighlight.CALVES
            )
            val handleGrip = Point2D(calfPose.kneePad.x - 4f, calfPose.kneePad.y - 6f)
            val calfElbow = solveTwoBoneIk(calfPose.shoulder, handleGrip, 22f, 20f, bendSign = -1f)
            appendSideArm(calfPose.shoulder, calfElbow, handleGrip, true, false, p)
        }

        // 12: Good Morning
        val gm = GoodMorningKinematics.computePose(0.82f)
        cards += svgCard("Good Morning", lightPalette()) {
            val p = lightPalette()
            appendSideLeg(
                Point2D(gm.hip.x + 3.5f, gm.hip.y - 2f),
                Point2D(gm.knee.x + 3.5f, gm.knee.y - 2f),
                Point2D(gm.ankle.x + 3.5f, gm.ankle.y - 2f),
                Point2D(gm.heel.x + 3.5f, gm.heel.y - 2f),
                Point2D(gm.toe.x + 3.5f, gm.toe.y - 2f),
                true, true, p
            )
            appendSideTorsoAndHead(gm.hip, gm.shoulder, gm.head, true, p, lowerBackAccent = true)
            appendSideLeg(
                gm.hip, gm.knee, gm.ankle, gm.heel, gm.toe,
                true, false, p, highlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE
            )
            appendSideArm(gm.shoulder, gm.elbow, gm.barbellCenter, true, false, p)
        }

        val html = """
            <!doctype html>
            <html>
            <head>
            <style>
              body { margin: 16px; background: #111; font-family: sans-serif; color: #eee; }
              .grid { display: grid; grid-template-columns: repeat(2, 440px); gap: 12px; }
              .card { background: #1e1e1e; border-radius: 8px; overflow: hidden; }
              .label { padding: 6px 10px; font-size: 13px; font-weight: bold; }
              svg { display: block; }
            </style>
            </head>
            <body><div class="grid">${cards.joinToString("\n")}</div></body>
            </html>
        """.trimIndent()
        File(dir, "preview_sheet.html").writeText(html)
        File(dir, "preview_rigs_sheet.html").writeText(buildRigsSheetHtml())
        File(dir, "preview_audit_sheet.html").writeText(buildAuditSheetHtml())
    }

    private fun buildRigsSheetHtml(): String {
        val rigCards = mutableListOf<String>()
        val p = lightPalette()
        val pd = darkPalette()

        // 1: Bench Press (Barbell Flat, Light)
        rigCards += svgCard("Bench Press (Flat)", p) {
            val hip = Point2D(152f, 114f)
            val sh = Point2D(114f, 114f)
            val head = Point2D(101f, 114f)
            val hand = Point2D(119f, 84f)
            val el = solveTwoBoneIk(sh, hand, 22f, 21f, -1f)
            append(line(106f, 118f, 182f, 118f, p.pad, 6.8f))
            append(line(122f, 120f, 122f, 155f, p.frame, 3.8f))
            append(line(168f, 120f, 168f, 155f, p.frame, 3.8f))
            appendSideTorsoAndHead(hip, sh, head, true, p)
            appendSideLeg(hip, Point2D(186f, 114f), Point2D(192f, 149f), Point2D(190f, 156f), Point2D(206f, 156f), true, false, p)
            appendSideArm(sh, el, hand, true, false, p)
            appendMuscleGlowLine(Point2D(120f, 108f), Point2D(132f, 108f), 4.2f, p.primaryGlow, p.primaryMuscle)
            append("""<circle cx="${f(hand.x)}" cy="${f(hand.y)}" r="11.5" fill="${p.plate}"/>""")
        }

        // 2: Overhead Press (Barbell, Dark)
        rigCards += svgCard("Overhead Press (Dark)", pd) {
            val hip = Point2D(148f, 98f)
            val sh = Point2D(149f, 60f)
            val head = Point2D(148f, 47f)
            val hand = Point2D(151f, 29f)
            val el = solveTwoBoneIk(sh, hand, 21f, 20f, -1f)
            appendSideTorsoAndHead(hip, sh, head, true, pd)
            appendSideLeg(hip, Point2D(150f, 126f), Point2D(149f, 151f), Point2D(146f, 157f), Point2D(161f, 157f), true, false, pd)
            appendSideArm(sh, el, hand, true, false, pd)
            append("""<circle cx="${f(sh.x)}" cy="${f(sh.y)}" r="4.2" fill="${pd.primaryMuscle}"/>""")
            append("""<circle cx="${f(hand.x)}" cy="${f(hand.y)}" r="11.5" fill="${pd.plate}"/>""")
        }

        // 3: Back Squat (Depth)
        rigCards += svgCard("Back Squat", p) {
            val depth = 0.8f
            val hip = Point2D(lerp(156f, 134f, depth), lerp(92f, 118f, depth))
            val sh = Point2D(lerp(158f, 150f, depth), lerp(54f, 82f, depth))
            val ankle = Point2D(164f, 150f)
            val knee = solveTwoBoneIk(hip, ankle, 32f, 31f, 1f)
            val hand = Point2D(sh.x - 5f, sh.y - 2f)
            appendSideTorsoAndHead(hip, sh, Point2D(sh.x + 2f, sh.y - 13f), true, p)
            appendSideLeg(hip, knee, ankle, Point2D(160f, 157f), Point2D(176f, 157f), true, false, p, highlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE)
            appendSideArm(sh, Point2D(sh.x - 10f, sh.y + 14f), hand, true, false, p)
            append("""<circle cx="${f(hand.x)}" cy="${f(hand.y)}" r="12.5" fill="${p.plate}"/>""")
        }

        // 4: Deadlift (Pull)
        rigCards += svgCard("Deadlift", p) {
            val hF = 0.72f
            val hip = Point2D(lerp(156f, 134f, hF), lerp(92f, 102f, hF))
            val rad = Math.toRadians(lerp(-84f, -22f, hF).toDouble()).toFloat()
            val sh = Point2D(hip.x + kotlin.math.cos(rad) * 38f, hip.y + kotlin.math.sin(rad) * 38f)
            val ankle = Point2D(162f, 150f)
            val knee = solveTwoBoneIk(hip, ankle, 32f, 31f, 1f)
            val hand = Point2D(sh.x + 6f, 132f)
            val el = Point2D(lerp(sh.x, hand.x, 0.5f), lerp(sh.y, hand.y, 0.5f))
            appendSideTorsoAndHead(hip, sh, Point2D(sh.x + 11f, sh.y - 4f), true, p, lowerBackAccent = true)
            appendSideLeg(hip, knee, ankle, Point2D(158f, 157f), Point2D(174f, 157f), true, false, p, highlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE)
            appendSideArm(sh, el, hand, true, false, p)
            append("""<circle cx="${f(hand.x)}" cy="${f(hand.y)}" r="13.0" fill="${p.plate}"/>""")
        }

        // 5: Pull-Up (Front)
        rigCards += svgCard("Pull-Up (Front)", p) {
            val lift = 22f
            val lSh = Point2D(146f, 70f - lift)
            val rSh = Point2D(174f, 70f - lift)
            val pY = 106f - lift
            val lHand = Point2D(132f, 26f)
            val rHand = Point2D(188f, 26f)
            append(line(114f, 26f, 114f, 156f, p.frame, 4.2f))
            append(line(206f, 26f, 206f, 156f, p.frame, 4.2f))
            append(line(110f, 26f, 210f, 26f, p.frameAccent, 4.6f))
            appendFrontUpperAndLegs(
                160f, Point2D(160f, 55f - lift), lSh, rSh,
                solveTwoBoneIk(lSh, lHand, 24f, 23f, 1f),
                solveTwoBoneIk(rSh, rHand, 24f, 23f, -1f),
                lHand, rHand, pY, lSh.y - 3f,
                Point2D(154f, pY), Point2D(166f, pY),
                Point2D(152f, pY + 22f), Point2D(168f, pY + 22f),
                Point2D(151f, pY + 42f), Point2D(169f, pY + 42f),
                false, FrontUpperBodyMuscleOverlay.UPPER_TRAPS, p
            )
            appendMuscleGlowLine(Point2D(150f, lSh.y + 6f), Point2D(153f, pY - 6f), 4.4f, p.primaryGlow, p.primaryMuscle)
            appendMuscleGlowLine(Point2D(170f, rSh.y + 6f), Point2D(167f, pY - 6f), 4.4f, p.primaryGlow, p.primaryMuscle)
        }

        // 6: Lat Pulldown
        rigCards += svgCard("Lat Pulldown", p) {
            val hip = Point2D(150f, 108f)
            val sh = Point2D(144f, 72f)
            val hand = Point2D(154f, 62f)
            val el = solveTwoBoneIk(sh, hand, 22f, 20f, -1f)
            append(line(114f, 24f, 114f, 154f, p.frame, 3.8f))
            append(line(114f, 24f, 164f, 24f, p.frame, 4.2f))
            append(line(138f, 112f, 170f, 114f, p.pad, 6.8f))
            append(line(158f, 24f, hand.x, hand.y, p.frameAccent, 1.8f))
            appendSideTorsoAndHead(hip, sh, Point2D(146f, 59f), true, p)
            appendSideLeg(hip, Point2D(180f, 112f), Point2D(182f, 150f), Point2D(179f, 157f), Point2D(194f, 157f), true, false, p)
            appendSideArm(sh, el, hand, true, false, p, highlight = SideArmMuscleHighlight.BICEPS)
            appendMuscleGlowLine(Point2D(148f, 102f), Point2D(142f, 78f), 4.6f, p.primaryGlow, p.primaryMuscle)
        }

        // 7: Barbell Row
        rigCards += svgCard("Barbell Row", p) {
            val hip = Point2D(132f, 96f)
            val sh = Point2D(168f, 76f)
            val hand = Point2D(164f, 98f)
            val el = solveTwoBoneIk(sh, hand, 22f, 20f, -1f)
            appendSideTorsoAndHead(hip, sh, Point2D(179f, 70f), true, p)
            appendSideLeg(hip, Point2D(146f, 124f), Point2D(144f, 150f), Point2D(141f, 157f), Point2D(156f, 157f), true, false, p)
            appendSideArm(sh, el, hand, true, false, p)
            appendMuscleGlowLine(Point2D(142f, 88f), Point2D(162f, 78f), 4.6f, p.primaryGlow, p.primaryMuscle)
            append("""<circle cx="${f(hand.x)}" cy="${f(hand.y)}" r="11.5" fill="${p.plate}"/>""")
        }

        // 8: Leg Press (Dark)
        rigCards += svgCard("Leg Press (Dark)", pd) {
            val hip = Point2D(126f, 126f)
            val ankle = Point2D(184f, 80f)
            val knee = solveTwoBoneIk(hip, ankle, 42f, 40f, 1f)
            append(line(90f, 94f, 124f, 130f, pd.pad, 8.2f))
            append(line(124f, 130f, 148f, 132f, pd.pad, 7.4f))
            append(line(150f, 108f, 222f, 52f, pd.frame, 4.2f))
            append(line(180f, 72f, 192f, 88f, pd.pad, 7.2f))
            append("""<circle cx="192" cy="68" r="11.5" fill="${pd.plate}"/>""")
            appendSideTorsoAndHead(hip, Point2D(98f, 98f), Point2D(89f, 89f), true, pd)
            appendSideLeg(hip, knee, ankle, Point2D(186f, 84f), Point2D(193f, 72f), true, false, pd, highlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE)
            appendSideArm(Point2D(98f, 98f), Point2D(112f, 122f), Point2D(132f, 134f), true, false, pd)
        }

        // 9: Hip Thrust
        rigCards += svgCard("Hip Thrust", p) {
            val hip = Point2D(146f, 114f)
            val sh = Point2D(114f, 114f)
            val hand = Point2D(148f, 111f)
            val el = solveTwoBoneIk(sh, hand, 18f, 17f, -1f)
            append(line(84f, 118f, 120f, 118f, p.pad, 6.8f))
            append(line(102f, 120f, 102f, 155f, p.frame, 3.8f))
            appendSideTorsoAndHead(hip, sh, Point2D(102f, 112f), true, p)
            appendSideLeg(hip, Point2D(176f, 114f), Point2D(184f, 150f), Point2D(181f, 157f), Point2D(196f, 157f), true, false, p, highlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE)
            appendSideArm(sh, el, hand, true, false, p)
            append("""<circle cx="${f(hip.x)}" cy="${f(hip.y)}" r="12.5" fill="${p.plate}"/>""")
        }

        // 10: Leg Extension
        rigCards += svgCard("Leg Extension", p) {
            val hip = Point2D(130f, 108f)
            val sh = Point2D(122f, 70f)
            val knee = Point2D(168f, 108f)
            val ankle = rotateAround(Point2D(168f, 146f), knee, Math.toRadians(-72.0).toFloat())
            append(line(120f, 112f, 164f, 112f, p.pad, 6.8f))
            append(line(124f, 110f, 116f, 68f, p.pad, 6.8f))
            appendSideTorsoAndHead(hip, sh, Point2D(124f, 54f), true, p)
            appendSideLeg(hip, knee, ankle, ankle, Point2D(ankle.x + 8f, ankle.y - 4f), true, false, p, highlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE)
            appendSideArm(sh, Point2D(128f, 94f), Point2D(138f, 108f), true, false, p)
        }

        // 11: Dips
        rigCards += svgCard("Dips", p) {
            val hip = Point2D(150f, 106f)
            val sh = Point2D(158f, 70f)
            val hand = Point2D(156f, 90f)
            val el = solveTwoBoneIk(sh, hand, 20f, 19f, -1f)
            append(line(128f, 90f, 128f, 156f, p.frame, 4.2f))
            append(line(186f, 90f, 186f, 156f, p.frame, 4.2f))
            append(line(124f, 90f, 190f, 90f, p.frameAccent, 4.6f))
            appendSideTorsoAndHead(hip, sh, Point2D(161f, 57f), true, p)
            appendSideLeg(hip, Point2D(148f, 130f), Point2D(138f, 146f), Point2D(138f, 146f), Point2D(130f, 150f), true, false, p)
            appendSideArm(sh, el, hand, true, false, p, highlight = SideArmMuscleHighlight.TRICEPS)
        }

        // 12: Rowing Machine
        rigCards += svgCard("Rowing Machine", p) {
            val hip = Point2D(132f, 126f)
            val sh = Point2D(126f, 92f)
            val ankle = Point2D(190f, 134f)
            val knee = solveTwoBoneIk(hip, ankle, 30f, 28f, 1f)
            val hand = Point2D(144f, 110f)
            val el = solveTwoBoneIk(sh, hand, 20f, 18f, -1f)
            append(line(106f, 134f, 196f, 134f, p.pad, 6.4f))
            append(line(196f, 108f, 196f, 154f, p.frame, 4.6f))
            append(line(196f, 114f, hand.x, hand.y, p.frameAccent, 1.8f))
            appendSideTorsoAndHead(hip, sh, Point2D(128f, 80f), true, p)
            appendSideLeg(hip, knee, ankle, ankle, Point2D(194f, 128f), true, false, p, highlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE)
            appendSideArm(sh, el, hand, true, false, p)
        }

        return wrapGridHtml(rigCards)
    }

    private fun wrapGridHtml(cardList: List<String>): String = """
        <!doctype html>
        <html>
        <head>
        <style>
          body { margin: 16px; background: #111; font-family: sans-serif; color: #eee; }
          .grid { display: grid; grid-template-columns: repeat(2, 440px); gap: 12px; }
          .card { background: #1e1e1e; border-radius: 8px; overflow: hidden; }
          .label { padding: 6px 10px; font-size: 13px; font-weight: bold; }
          svg { display: block; }
        </style>
        </head>
        <body><div class="grid">${cardList.joinToString("\n")}</div></body>
        </html>
    """.trimIndent()

    private fun buildAuditSheetHtml(): String {
        val auditCards = mutableListOf<String>()
        val p = lightPalette()
        val pd = darkPalette()

        // 1: Incline Bench Press
        auditCards += svgCard("Incline Bench Press", p) {
            val tiltRad = Math.toRadians(28.0).toFloat()
            val hip = Point2D(152f, 114f)
            val td = Point2D(-kotlin.math.cos(tiltRad), -kotlin.math.sin(tiltRad))
            val up = Point2D(-td.y, td.x)
            val sh = Point2D(hip.x + td.x * 38f, hip.y + td.y * 38f)
            val head = Point2D(sh.x + td.x * 13f, sh.y + td.y * 13f)
            val backEnd = Point2D(sh.x - td.x * 4f - up.x * 5f, sh.y - td.y * 4f - up.y * 5f)
            val hand = Point2D(sh.x + 1f, sh.y - 24f)
            val el = solveTwoBoneIk(sh, hand, 22f, 21f, -1f)
            append(line(146f, 118f, 176f, 118f, p.pad, 6.8f))
            append(line(150f, 118f, backEnd.x, backEnd.y, p.pad, 6.8f))
            appendSideTorsoAndHead(hip, sh, head, true, p)
            appendSideLeg(hip, Point2D(186f, 114f), Point2D(192f, 149f), Point2D(190f, 156f), Point2D(206f, 156f), true, false, p)
            appendSideArm(sh, el, hand, true, false, p)
            append("""<circle cx="${f(hand.x)}" cy="${f(hand.y)}" r="11.5" fill="${p.plate}"/>""")
        }

        // 2: Decline Bench Press
        auditCards += svgCard("Decline Bench Press", p) {
            val tiltRad = Math.toRadians(-16.0).toFloat()
            val hip = Point2D(152f, 114f)
            val td = Point2D(-kotlin.math.cos(tiltRad), -kotlin.math.sin(tiltRad))
            val up = Point2D(-td.y, td.x)
            val sh = Point2D(hip.x + td.x * 38f, hip.y + td.y * 38f)
            val head = Point2D(sh.x + td.x * 13f, sh.y + td.y * 13f)
            val backEnd = Point2D(sh.x - td.x * 4f - up.x * 5f, sh.y - td.y * 4f - up.y * 5f)
            val hand = Point2D(sh.x + 1f, sh.y - 24f)
            val el = solveTwoBoneIk(sh, hand, 22f, 21f, -1f)
            append(line(146f, 118f, 176f, 118f, p.pad, 6.8f))
            append(line(150f, 118f, backEnd.x, backEnd.y, p.pad, 6.8f))
            appendSideTorsoAndHead(hip, sh, head, true, p)
            appendSideLeg(hip, Point2D(186f, 114f), Point2D(192f, 149f), Point2D(190f, 156f), Point2D(206f, 156f), true, false, p)
            appendSideArm(sh, el, hand, true, false, p)
            append("""<circle cx="${f(hand.x)}" cy="${f(hand.y)}" r="11.5" fill="${p.plate}"/>""")
        }

        // 3: Stationary Bike
        auditCards += svgCard("Stationary Bike", p) {
            val hip = Point2D(138f, 94f)
            val sh = Point2D(156f, 64f)
            val ankle = Point2D(171f, 134f)
            val knee = solveTwoBoneIk(hip, ankle, 30f, 28f, 1f)
            val hand = Point2D(182f, 72f)
            val el = solveTwoBoneIk(sh, hand, 17f, 16f, -1f)
            append(line(130f, 98f, 146f, 98f, p.pad, 5.6f))
            append(line(138f, 98f, 160f, 154f, p.frame, 4.4f))
            append(line(174f, 74f, 160f, 134f, p.frame, 4.4f))
            appendSideTorsoAndHead(hip, sh, Point2D(161f, 52f), true, p)
            appendSideLeg(hip, knee, ankle, Point2D(168f, 138f), Point2D(179f, 138f), true, false, p, highlight = SideLegMuscleHighlight.QUADRICEPS_AND_GLUTE)
            appendSideArm(sh, el, hand, true, false, p)
        }

        // 4: Glute Kickback
        auditCards += svgCard("Glute Kickback", p) {
            val hip = Point2D(158f, 94f)
            val sh = Point2D(168f, 60f)
            val hand = Point2D(196f, 76f)
            val el = solveTwoBoneIk(sh, hand, 18f, 17f, -1f)
            val kickAnk = rotateAround(Point2D(hip.x + 52f, hip.y), hip, Math.toRadians(136.0).toFloat())
            val kickKnee = Point2D(lerp(hip.x, kickAnk.x, 0.5f), lerp(hip.y, kickAnk.y, 0.5f))
            append(line(222f, 26f, 222f, 154f, p.frame, 4.0f))
            appendSideLeg(hip, Point2D(160f, 122f), Point2D(158f, 150f), Point2D(155f, 157f), Point2D(170f, 157f), true, true, p)
            appendSideTorsoAndHead(hip, sh, Point2D(172f, 47f), true, p)
            appendSideLeg(hip, kickKnee, kickAnk, kickAnk, Point2D(kickAnk.x + 8f, kickAnk.y + 4f), true, false, p, highlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE)
            appendSideArm(sh, el, hand, true, false, p)
        }

        // 5: Machine Pullover
        auditCards += svgCard("Machine Pullover", p) {
            val pivot = Point2D(122f, 52f)
            val hip = Point2D(138f, 108f)
            val sh = Point2D(132f, 70f)
            val armH = rotateAround(Point2D(pivot.x + 34f, pivot.y), pivot, Math.toRadians(-38.0).toFloat())
            val el = solveTwoBoneIk(sh, armH, 22f, 19f, -1f)
            append(line(122f, 36f, 122f, 154f, p.frame, 4.6f))
            append(line(125f, 64f, 132f, 106f, p.pad, 8.0f))
            append(line(132f, 110f, 166f, 114f, p.pad, 7.6f))
            append(line(pivot.x, pivot.y, armH.x, armH.y, p.frameAccent, 4.2f))
            appendSideTorsoAndHead(hip, sh, Point2D(134f, 54f), true, p)
            appendSideLeg(hip, Point2D(176f, 112f), Point2D(180f, 149f), Point2D(177f, 156f), Point2D(192f, 156f), true, false, p)
            appendSideArm(sh, el, armH, true, false, p)
        }

        // 6: Face Pull
        auditCards += svgCard("Face Pull", p) {
            val hip = Point2D(136f, 98f)
            val sh = Point2D(134f, 60f)
            val hand = Point2D(144f, 52f)
            val el = Point2D(122f, 54f)
            append(line(222f, 26f, 222f, 154f, p.frame, 4.0f))
            append(line(206f, 52f, hand.x, hand.y, p.frameAccent, 1.8f))
            appendSideTorsoAndHead(hip, sh, Point2D(136f, 47f), true, p)
            appendSideLeg(hip, Point2D(142f, 125f), Point2D(140f, 150f), Point2D(137f, 157f), Point2D(152f, 157f), true, false, p)
            appendSideArm(sh, el, hand, true, false, p)
        }

        // 7: Overhead Triceps (Dark)
        auditCards += svgCard("Overhead Triceps (Dark)", pd) {
            val hip = Point2D(142f, 98f)
            val sh = Point2D(146f, 60f)
            val el = Point2D(sh.x + 4f, sh.y - 18f)
            val hand = rotateAround(Point2D(el.x + 20f, el.y), el, Math.toRadians(-165.0).toFloat())
            appendSideTorsoAndHead(hip, sh, Point2D(sh.x + 2f, sh.y - 13f), true, pd)
            appendSideLeg(hip, Point2D(150f, 125f), Point2D(148f, 150f), Point2D(145f, 157f), Point2D(159f, 157f), true, false, pd)
            appendSideArm(sh, el, hand, true, false, pd, highlight = SideArmMuscleHighlight.TRICEPS)
        }

        // 8: Skull Crushers
        auditCards += svgCard("Skull Crushers", p) {
            val hip = Point2D(154f, 114f)
            val sh = Point2D(116f, 114f)
            val el = Point2D(sh.x + 2f, sh.y - 21f)
            val hand = rotateAround(Point2D(el.x + 20f, el.y), el, Math.toRadians(-196.0).toFloat())
            append(line(104f, 118f, 184f, 118f, p.pad, 6.8f))
            appendSideTorsoAndHead(hip, sh, Point2D(103f, 114f), true, p)
            appendSideLeg(hip, Point2D(186f, 114f), Point2D(192f, 149f), Point2D(190f, 156f), Point2D(206f, 156f), true, false, p)
            appendSideArm(sh, el, hand, true, false, p, highlight = SideArmMuscleHighlight.TRICEPS)
            append("""<circle cx="${f(hand.x)}" cy="${f(hand.y)}" r="8.5" fill="${p.plate}"/>""")
        }

        // 9: Burpee (Plank Phase)
        auditCards += svgCard("Burpee (Plank)", p) {
            val ankle = Point2D(88f, 150f)
            val hip = Point2D(144f, 130f)
            val sh = Point2D(184f, 122f)
            val knee = solveTwoBoneIk(hip, ankle, 30f, 28f, 1f)
            val hand = Point2D(188f, 150f)
            val el = Point2D(lerp(sh.x, hand.x, 0.5f), lerp(sh.y, hand.y, 0.5f))
            appendSideTorsoAndHead(hip, sh, Point2D(196f, 118f), true, p)
            appendSideLeg(hip, knee, ankle, ankle, Point2D(96f, 155f), true, false, p)
            appendSideArm(sh, el, hand, true, false, p)
        }

        // 10: Neck Curl
        auditCards += svgCard("Neck Curl", p) {
            val hip = Point2D(156f, 114f)
            val sh = Point2D(120f, 114f)
            val head = rotateAround(Point2D(sh.x - 12f, sh.y), sh, Math.toRadians(36.0).toFloat())
            val hand = Point2D(head.x, head.y - 4f)
            val el = solveTwoBoneIk(sh, hand, 18f, 18f, -1f)
            append(line(124f, 118f, 184f, 118f, p.pad, 6.8f))
            appendSideTorsoAndHead(hip, sh, head, true, p)
            appendSideLeg(hip, Point2D(186f, 114f), Point2D(192f, 149f), Point2D(190f, 156f), Point2D(206f, 156f), true, false, p)
            appendSideArm(sh, el, hand, true, false, p)
            appendMuscleGlowLine(sh, head, 4.4f, p.primaryGlow, p.primaryMuscle)
        }

        // 11: Prone Leg Curl
        auditCards += svgCard("Prone Leg Curl", p) {
            val hip = Point2D(142f, 110f)
            val sh = Point2D(104f, 106f)
            val knee = Point2D(180f, 114f)
            val ank = rotateAround(Point2D(216f, 114f), knee, Math.toRadians(-96.0).toFloat())
            append(line(98f, 114f, 176f, 116f, p.pad, 6.8f))
            appendSideTorsoAndHead(hip, sh, Point2D(92f, 102f), true, p)
            appendSideLeg(hip, knee, ank, ank, Point2D(ank.x + 2f, ank.y + 8f), true, false, p, highlight = SideLegMuscleHighlight.HAMSTRINGS_AND_GLUTE)
            appendSideArm(sh, Point2D(100f, 122f), Point2D(108f, 130f), true, false, p)
        }

        // 12: Push-Up
        auditCards += svgCard("Push-Up", p) {
            val hip = Point2D(142f, 134f)
            val sh = Point2D(186f, 122f)
            val knee = Point2D(118f, 141f)
            val hand = Point2D(192f, 150f)
            val el = solveTwoBoneIk(sh, hand, 23f, 22f, -1f)
            appendSideTorsoAndHead(hip, sh, Point2D(198f, 118f), true, p)
            appendSideLeg(hip, knee, Point2D(94f, 148f), Point2D(90f, 140f), Point2D(96f, 155f), true, false, p)
            appendSideArm(sh, el, hand, true, false, p, highlight = SideArmMuscleHighlight.TRICEPS)
        }

        return wrapGridHtml(auditCards)
    }
}

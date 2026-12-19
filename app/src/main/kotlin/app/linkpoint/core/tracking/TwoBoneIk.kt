package app.linkpoint.core.tracking

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import kotlin.math.acos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Analytic two-bone IK (docs/TRACKING.md): given a root, a target,
 * two segment lengths and a pole direction, place the middle joint
 * and the (possibly clamped) end. This is the one solver arms and
 * stance legs share — arms get wrist targets from controllers /
 * hand tracking, legs get ankle targets from the floor.
 *
 * Clamping is honest: a target beyond reach is clamped onto the
 * reachable sphere and [TwoBoneResult.reachedTarget] says so; the
 * end joint lands at the clamped point, never at the raw target
 * with a "close enough" flag.
 */
data class TwoBoneResult(
    /** Root position, passed through. */
    val root: Vec3,
    /** Solved middle joint (elbow / knee). */
    val middle: Vec3,
    /** End joint position — the target, clamped to reach. */
    val end: Vec3,
    /** True when the target was inside reach and [end] is the target itself. */
    val reachedTarget: Boolean,
    /** Distance from root to the clamped end (≤ len1 + len2). */
    val clampedDistance: Float,
) {
    /**
     * Pose data is never logged or reported
     * (docs/TRACKING.md, treated like
     * credentials), so the generated
     * toString — which printed the root,
     * the solved middle joint and the
     * clamped end verbatim through the
     * vendored Vec3 word — is overridden.
     * The positions stand redacted; the
     * reach flag and clamped distance,
     * which are not pose data, stay. The
     * fields themselves are untouched.
     */
    override fun toString(): String =
        "TwoBoneResult(root=<redacted>, " +
            "middle=<redacted>, end=<redacted>, " +
            "reachedTarget=$reachedTarget, " +
            "clampedDistance=$clampedDistance)"
}

object TwoBoneIk {

    /**
     * Solve the chain. [pole] is a direction (not a point): the
     * middle joint bends toward it. A pole parallel to the chain
     * falls back to bending toward −Z, then +Y.
     */
    fun solve(
        root: Vec3,
        target: Vec3,
        length1: Float,
        length2: Float,
        pole: Vec3,
    ): TwoBoneResult {
        require(length1 > 0f && length2 > 0f) { "two-bone lengths must be positive" }
        val toTarget = target - root
        val rawDistance = toTarget.length()
        val maxReach = length1 + length2
        // Keep the chain off full singularity at both ends: a fully
        // folded or fully straight chain has no defined bend plane.
        val minDistance = kotlin.math.abs(length1 - length2) * 0.5f + 1e-4f
        val distance = clampF(rawDistance, minDistance, maxReach - 1e-4f)
        val reached = rawDistance <= maxReach && rawDistance >= minDistance
        val dir = if (rawDistance > 1e-9f) toTarget * (1f / rawDistance) else Vec3(1f, 0f, 0f)
        val end = root + dir * distance

        // Law of cosines: angle at the root between the chain
        // direction and the first segment.
        val cosRoot = clampF(
            (length1 * length1 + distance * distance - length2 * length2) / (2f * length1 * distance),
            -1f, 1f,
        )
        val along = length1 * cosRoot
        val height = length1 * sin(acos(cosRoot))

        // Bend direction: the pole's component orthogonal to the chain.
        var bend = pole - dir * pole.dot(dir)
        if (bend.length() < 1e-6f) {
            val fallback = Vec3(0f, 0f, -1f)
            bend = fallback - dir * fallback.dot(dir)
        }
        if (bend.length() < 1e-6f) {
            val fallback = Vec3(0f, 1f, 0f)
            bend = fallback - dir * fallback.dot(dir)
        }
        bend = bend.normalized()

        val middle = root + dir * along + bend * height
        return TwoBoneResult(root, middle, end, reached, distance)
    }
}

/** A solved arm: shoulder / elbow / wrist joint poses plus the reach fact. */
data class ArmPose(
    val shoulder: JointPose,
    val elbow: JointPose,
    val wrist: JointPose,
    val reachedTarget: Boolean,
) {
    /**
     * Pose data is never logged or reported
     * (docs/TRACKING.md, treated like
     * credentials), so the generated
     * toString — which nested the three
     * joint words whole — is overridden,
     * the parent-redaction pattern the
     * capture parents already follow. The
     * joints stand redacted; the reach
     * flag, which is not pose data, stays.
     * The fields themselves are untouched.
     */
    override fun toString(): String =
        "ArmPose(shoulder=<redacted>, " +
            "elbow=<redacted>, wrist=<redacted>, " +
            "reachedTarget=$reachedTarget)"
}

/**
 * Arm IK over [TwoBoneIk]: the shoulder is placed by the torso
 * (its pose — and its provenance — pass through untouched), the
 * wrist target comes from a controller grip space or hand
 * tracking, and the elbow is solved.
 *
 * Provenance rule: the elbow is IK_SOLVED only when the wrist
 * target it solved from was itself solver-grade (TRACKED or
 * IK_SOLVED). An ESTIMATED target (a prediction, a stale hold)
 * caps the elbow at ESTIMATED — solving never upgrades its input.
 * The wrist keeps the target's own provenance and rotation: the
 * solver moves its position to the clamped point, nothing more.
 */
object ArmIkSolver {

    fun solve(
        shoulder: JointPose,
        wristTarget: JointPose,
        shape: AvatarShape,
        pole: Vec3,
    ): ArmPose {
        val result = TwoBoneIk.solve(
            root = shoulder.position,
            target = wristTarget.position,
            length1 = shape.upperArmLength,
            length2 = shape.forearmLength,
            pole = pole,
        )
        val elbowProvenance = when (wristTarget.provenance) {
            Provenance.TRACKED, Provenance.IK_SOLVED -> Provenance.IK_SOLVED
            Provenance.ESTIMATED -> Provenance.ESTIMATED
            Provenance.DEFAULT -> Provenance.DEFAULT
        }
        val upperDir = result.middle - result.root
        val foreDir = result.end - result.middle
        val shoulderPose = JointPose(
            position = shoulder.position,
            rotation = aimRotation(upperDir, Vec3(0f, 0f, 1f)),
            provenance = shoulder.provenance,
        )
        val elbowPose = JointPose(
            position = result.middle,
            rotation = aimRotation(foreDir, Vec3(0f, 0f, 1f)),
            provenance = elbowProvenance,
        )
        val wristPose = JointPose(
            position = result.end,
            rotation = wristTarget.rotation,
            provenance = wristTarget.provenance,
        )
        return ArmPose(shoulderPose, elbowPose, wristPose, result.reachedTarget)
    }

    /**
     * The default elbow pole for a side, in avatar-local space:
     * elbows point down, back and slightly out — the natural hang.
     * [chestRotation] carries the torso's current orientation so
     * the pole follows the body, not the world. [side] is +1 for
     * the left arm, −1 for the right (avatar-local +Y is left).
     */
    fun defaultPole(chestRotation: Quat, side: Float): Vec3 =
        chestRotation.rotate(Vec3(-0.55f, side * 0.35f, -1f)).normalized()
}

/** Segment-length sanity the solvers rely on (kept tiny on purpose). */
internal fun segmentLength(a: Vec3, b: Vec3): Float = (b - a).length()

/** sqrt-free reach check used by tests and callers alike. */
fun withinReach(root: Vec3, target: Vec3, length1: Float, length2: Float): Boolean =
    (target - root).length() <= length1 + length2

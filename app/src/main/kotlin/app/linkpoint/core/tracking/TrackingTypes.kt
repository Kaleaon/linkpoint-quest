package app.linkpoint.core.tracking

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import kotlin.math.min

/**
 * Core pose types for the full tracked avatar (docs/TRACKING.md,
 * spec: tracking-spec.md chunk 1). Pure Kotlin, no Android imports —
 * the shell feeds capture samples in, the grid egress reads solved
 * poses out, and the host harness tests everything in between.
 *
 * Space: avatar-local, z-up (the SL convention the vendored scene
 * types use): +X is the avatar's facing, +Y its left, +Z up. Origin
 * is the pelvis rest position on the ground plane (z = 0 is the
 * floor under the avatar). All lengths are metres.
 *
 * The one rule that governs this whole package: **provenance is
 * never upgraded**. A joint that was estimated stays ESTIMATED
 * through smoothing, filling and solving; only a genuinely better
 * capture source in a *new* snapshot may carry a better flag, and
 * blends take the weaker of the two flags they blend.
 */

/**
 * How a joint's transform was actually determined. [authority] is
 * only for the never-upgrade comparisons — it is not a quality
 * score anyone may use to relabel a joint after the fact.
 */
enum class Provenance(val authority: Int) {
    /** No source at all: a rest-pose / template value filled in so the skeleton is complete. */
    DEFAULT(0),

    /** Modelled from other data (torso from head pose, stance legs from pelvis motion). */
    ESTIMATED(1),

    /** Computed by a solver from tracked inputs (two-bone IK, controller-curl fingers). */
    IK_SOLVED(2),

    /** Measured by a capture source (head pose, hand tracking, body tracking). */
    TRACKED(3),
    ;

    /** The weaker of two provenances — the result of blending or deriving across both. */
    fun cappedBy(other: Provenance): Provenance = if (authority <= other.authority) this else other
}

/**
 * Three-state capability fact, the same shape as the eye-tracking
 * probe (docs/EYE-TRACKING.md): absent hardware, a missing
 * extension and a refused permission are different facts and are
 * never conflated into a boolean.
 */
enum class CapabilityState {
    PRESENT,
    ABSENT,
    PERMISSION_DENIED,
}

/**
 * Resolve one tracking capability from its probe facts, mirroring
 * `resolveEyeTracking` in the shell's QuestProbe: hardware absent
 * beats everything, a known-refused permission is its own state,
 * a missing extension is ABSENT with its own wording. [feature] is
 * the human name used in the detail string ("body tracking",
 * "hand tracking", …); [extension] the OpenXR extension name when
 * the source has one, null for controller presence (no extension).
 * Null facts mean "the probe did not say" — unknown is ABSENT with
 * an "unknown" wording, never PRESENT. [extensionAbsentDetail]
 * overrides the detail when the caller knows more precisely why the
 * extension fact is absent — e.g. the extension was enumerated but
 * the runtime reports the feature unsupported, or the attach never
 * reported any capture facts at all; null keeps the default
 * "was not enumerated" wording.
 */
fun resolveCapability(
    feature: String,
    hardwarePresent: Boolean,
    extension: String?,
    extensionPresent: Boolean?,
    permissionGranted: Boolean?,
    extensionAbsentDetail: String? = null,
): Pair<CapabilityState, String> {
    if (!hardwarePresent) {
        return CapabilityState.ABSENT to "$feature is not available on this headset"
    }
    if (permissionGranted == false) {
        return CapabilityState.PERMISSION_DENIED to
            "$feature is supported but its permission is off — enable it in Horizon OS settings"
    }
    if (extension != null && extensionPresent != true) {
        return CapabilityState.ABSENT to
            (extensionAbsentDetail ?: "$extension was not enumerated by the runtime — $feature is unavailable")
    }
    if (permissionGranted == null && extension == null) {
        return CapabilityState.ABSENT to "$feature support is unknown — the probe did not report it"
    }
    return CapabilityState.PRESENT to "$feature is available"
}

/** The tracking sources the solver consumes, each a three-state fact. */
data class TrackingCapabilities(
    val bodyTracking: CapabilityState,
    val handTracking: CapabilityState,
    val controllers: CapabilityState,
    val eyeTracking: CapabilityState,
    /** Face tracking (M5, docs/M5-FACE-TRACKING.md): Quest Pro only, visual source only. */
    val faceTracking: CapabilityState = CapabilityState.ABSENT,
) {
    companion object {
        /** Nothing probed yet: every source honestly ABSENT. */
        val NONE = TrackingCapabilities(
            CapabilityState.ABSENT,
            CapabilityState.ABSENT,
            CapabilityState.ABSENT,
            CapabilityState.ABSENT,
            CapabilityState.ABSENT,
        )
    }
}

/** The skeleton joints a [TrackedPose] carries, with their Bento bone names. */
enum class JointId(val bentoName: String) {
    PELVIS("mPelvis"),
    TORSO("mTorso"),
    CHEST("mChest"),
    NECK("mNeck"),
    HEAD("mHead"),
    COLLAR_LEFT("mCollarLeft"),
    COLLAR_RIGHT("mCollarRight"),
    SHOULDER_LEFT("mShoulderLeft"),
    SHOULDER_RIGHT("mShoulderRight"),
    ELBOW_LEFT("mElbowLeft"),
    ELBOW_RIGHT("mElbowRight"),
    WRIST_LEFT("mWristLeft"),
    WRIST_RIGHT("mWristRight"),
    HIP_LEFT("mHipLeft"),
    HIP_RIGHT("mHipRight"),
    KNEE_LEFT("mKneeLeft"),
    KNEE_RIGHT("mKneeRight"),
    ANKLE_LEFT("mAnkleLeft"),
    ANKLE_RIGHT("mAnkleRight"),
}

/** One joint's solved transform plus the honest record of how it was determined. */
data class JointPose(
    val position: Vec3,
    val rotation: Quat,
    val provenance: Provenance,
) {
    /**
     * Pose data is never logged or reported
     * (docs/TRACKING.md, treated like
     * credentials), so the generated
     * toString — which printed the position
     * and rotation verbatim, and rides
     * inside every TrackedPose, HandPose,
     * ArmPose and TorsoPose word — is
     * overridden. The transform stands
     * redacted; the provenance, which is
     * not pose data, stays. The fields
     * themselves are untouched.
     */
    override fun toString(): String =
        "JointPose(position=<redacted>, " +
            "rotation=<redacted>, provenance=$provenance)"

    /**
     * Blend toward [other] by [alpha] (0 = this, 1 = other). The
     * result's provenance is the weaker of the two inputs — a blend
     * of an estimate with a measurement is partly an estimate, and
     * this function is where that rule is enforced for smoothing.
     */
    fun smoothedToward(other: JointPose, alpha: Float): JointPose {
        val a = alpha.coerceIn(0f, 1f)
        return JointPose(
            position = position + (other.position - position) * a,
            rotation = slerp(rotation, other.rotation, a),
            provenance = provenance.cappedBy(other.provenance),
        )
    }
}

/**
 * Avatar shape parameters the solvers work against — the subset of
 * the SL shape that moves joints (arm lengths clamp the IK, hip /
 * shoulder widths place the limbs, leg lengths set pelvis height).
 * Defaults describe a 1.78 m avatar; the shell fills real values
 * from the avatar's shape when it has them.
 */
data class AvatarShape(
    val totalHeight: Float = 1.78f,
    val shoulderWidth: Float = 0.42f,
    val upperArmLength: Float = 0.30f,
    val forearmLength: Float = 0.27f,
    val hipWidth: Float = 0.19f,
    val thighLength: Float = 0.45f,
    val shinLength: Float = 0.45f,
    /** Pelvis → chest distance along the spine. */
    val pelvisToChest: Float = 0.28f,
    /** Chest → neck distance along the spine. */
    val chestToNeck: Float = 0.24f,
) {
    /** Standing pelvis height: the legs fully extended under it. */
    val pelvisHeight: Float get() = thighLength + shinLength

    /** Standing eye height: crown minus the ~0.12 m eye offset. */
    val eyeHeight: Float get() = totalHeight - 0.12f
}

/**
 * One timestamped skeleton snapshot in avatar-local space. Joints
 * a source did not provide are simply absent from [joints] until
 * [fillMissing] completes the skeleton with DEFAULT rest values —
 * absence is honest, a filled joint is flagged, and no operation
 * here ever raises a joint's provenance.
 */
data class TrackedPose(
    val timestampNanos: Long,
    val joints: Map<JointId, JointPose>,
    val leftHand: HandPose? = null,
    val rightHand: HandPose? = null,
) {
    /**
     * Pose data is never logged or reported
     * (docs/TRACKING.md, treated like
     * credentials), so the generated
     * toString — which nested every joint
     * and both hand words whole — is
     * overridden. The joints stand
     * redacted behind their count and the
     * hands behind their presence; the
     * timestamp, which is not pose data,
     * stays. The fields are untouched.
     */
    override fun toString(): String =
        "TrackedPose(timestampNanos=$timestampNanos, " +
            "joints=${joints.size}, " +
            "leftHand=${leftHand != null}, " +
            "rightHand=${rightHand != null})"

    fun joint(id: JointId): JointPose? = joints[id]

    /**
     * A copy with every joint in [rest] that this pose lacks,
     * forced to [Provenance.DEFAULT] whatever the template claims.
     * Existing joints are returned untouched — filling never
     * rewrites, and never upgrades.
     */
    fun fillMissing(rest: Map<JointId, JointPose>): TrackedPose {
        if (rest.keys.all { it in joints }) return this
        val merged = joints.toMutableMap()
        for ((id, pose) in rest) {
            if (id !in merged) merged[id] = pose.copy(provenance = Provenance.DEFAULT)
        }
        return copy(joints = merged)
    }

    /**
     * Per-joint exponential smoothing toward [previous] (the older
     * snapshot): each joint present in both is blended with
     * [JointPose.smoothedToward], so provenance can only stay or
     * weaken. Joints only in one snapshot pass through unchanged.
     */
    fun smoothedFrom(previous: TrackedPose, alpha: Float): TrackedPose {
        val merged = joints.mapValues { (id, pose) ->
            val prev = previous.joints[id] ?: return@mapValues pose
            prev.smoothedToward(pose, alpha)
        }
        return copy(joints = merged)
    }

    companion object {
        val EMPTY = TrackedPose(0L, emptyMap())

        /** Rest-pose joint positions for [shape], all [Provenance.DEFAULT]. */
        fun restPose(shape: AvatarShape): Map<JointId, JointPose> {
            val pelvis = Vec3(0f, 0f, shape.pelvisHeight)
            val chest = pelvis + Vec3(0f, 0f, shape.pelvisToChest)
            val neck = chest + Vec3(0f, 0f, shape.chestToNeck)
            val head = neck + Vec3(0f, 0f, 0.12f)
            val halfShoulder = shape.shoulderWidth / 2f
            val halfHip = shape.hipWidth / 2f
            val out = mutableMapOf<JointId, JointPose>()
            fun put(id: JointId, pos: Vec3) {
                out[id] = JointPose(pos, Quat.IDENTITY, Provenance.DEFAULT)
            }
            put(JointId.PELVIS, pelvis)
            put(JointId.TORSO, pelvis + Vec3(0f, 0f, shape.pelvisToChest * 0.5f))
            put(JointId.CHEST, chest)
            put(JointId.NECK, neck)
            put(JointId.HEAD, head)
            for ((sign, collar, shoulder, elbow, wrist, hip, knee, ankle) in listOf(
                RestSide(1f, JointId.COLLAR_LEFT, JointId.SHOULDER_LEFT, JointId.ELBOW_LEFT, JointId.WRIST_LEFT, JointId.HIP_LEFT, JointId.KNEE_LEFT, JointId.ANKLE_LEFT),
                RestSide(-1f, JointId.COLLAR_RIGHT, JointId.SHOULDER_RIGHT, JointId.ELBOW_RIGHT, JointId.WRIST_RIGHT, JointId.HIP_RIGHT, JointId.KNEE_RIGHT, JointId.ANKLE_RIGHT),
            )) {
                put(collar, chest + Vec3(0f, sign * halfShoulder * 0.45f, shape.chestToNeck * 0.8f))
                val shoulderPos = chest + Vec3(0f, sign * halfShoulder, shape.chestToNeck * 0.75f)
                put(shoulder, shoulderPos)
                val elbowPos = shoulderPos + Vec3(0f, sign * 0.04f, -shape.upperArmLength)
                put(elbow, elbowPos)
                put(wrist, elbowPos + Vec3(0f, sign * 0.02f, -shape.forearmLength))
                val hipPos = pelvis + Vec3(0f, sign * halfHip, -0.03f)
                put(hip, hipPos)
                val kneePos = hipPos + Vec3(0f, 0f, -shape.thighLength)
                put(knee, kneePos)
                put(ankle, kneePos + Vec3(0f, 0f, -shape.shinLength))
            }
            return out
        }

        private data class RestSide(
            val sign: Float,
            val collar: JointId,
            val shoulder: JointId,
            val elbow: JointId,
            val wrist: JointId,
            val hip: JointId,
            val knee: JointId,
            val ankle: JointId,
        )
    }
}

/** Shortest-path spherical interpolation between unit quaternions. */
fun slerp(a: Quat, b: Quat, t: Float): Quat {
    val tt = t.coerceIn(0f, 1f)
    var dot = a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w
    var bx = b.x; var by = b.y; var bz = b.z; var bw = b.w
    if (dot < 0f) {
        dot = -dot; bx = -bx; by = -by; bz = -bz; bw = -bw
    }
    if (dot > 0.9995f) {
        // Nearly parallel: normalised lerp is indistinguishable.
        val x = a.x + (bx - a.x) * tt
        val y = a.y + (by - a.y) * tt
        val z = a.z + (bz - a.z) * tt
        val w = a.w + (bw - a.w) * tt
        val inv = 1f / kotlin.math.sqrt(x * x + y * y + z * z + w * w)
        return Quat(x * inv, y * inv, z * inv, w * inv)
    }
    val theta = kotlin.math.acos(dot.coerceIn(-1f, 1f))
    val sinTheta = kotlin.math.sin(theta)
    val wa = kotlin.math.sin((1f - tt) * theta) / sinTheta
    val wb = kotlin.math.sin(tt * theta) / sinTheta
    return Quat(
        a.x * wa + bx * wb,
        a.y * wa + by * wb,
        a.z * wa + bz * wb,
        a.w * wa + bw * wb,
    )
}

/** The weaker of a set of provenances — derivation never beats its weakest input. */
fun weakestOf(vararg provenances: Provenance): Provenance =
    provenances.reduce { acc, p -> acc.cappedBy(p) }

/** Clamp helper shared by the solvers. */
internal fun clampF(v: Float, lo: Float, hi: Float): Float = min(maxOf(v, lo), hi)

package app.linkpoint.quest.xr

import app.linkpoint.core.tracking.JointId

/**
 * The native per-frame capture sampling for linkpoint-quest (M3
 * sampling step, docs/M3-SAMPLING.md).
 *
 * Pure Kotlin: the native side is behind [XrSampleBridge], so the
 * mapping and the JNI wire format are verifiable on the JVM without
 * a Quest, a loader, or the NDK. The real bridge is
 * [JniXrSampleBridge] (one JNI call per operation); the harness
 * uses a fake bridge.
 *
 * One sample per frame, at the frame loop's predicted display
 * time: the eye-gaze pose, both controllers (grip + aim poses,
 * trigger / grip floats, M4 thumbstick axes + face-button
 * bitmask), both 26-joint hands, and the 13 body joints the wire
 * carries — all in the sampler's LOCAL space (OpenXR Y-up, -Z
 * forward, runtime-verbatim). The feed ([CaptureSampler]) converts
 * them to avatar-local and solves the pose; this file only carries
 * the sample and parses it. Poses whose position or orientation
 * is not valid are reported as such, never faked: the feed falls
 * back (controller curl for a lost hand, estimator torso for lost
 * body joints) instead of solving from a pose the runtime did not
 * stand behind.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The native sampler's answer kind — mirrors the C++ SampleKind. */
enum class XrSampleKind {
    OK,
    ABSENT,
    LOADER_MISSING,
    ERROR,
}

/** One sampled pose: position + orientation in LOCAL space, as the runtime reported them. */
data class XrSamplePose(
    val position: DoubleArray,
    val orientation: DoubleArray,
    val valid: Boolean,
) {
    // The sampled pose never rides a
    // toString (M6 step 532) — this is the
    // gaze pose and each controller's grip /
    // aim pose; step 518 redacted the parents
    // whole but left the leaf word generated.
    // Validity stays.
    override fun toString(): String =
        "XrSamplePose(position=<redacted>, " +
            "orientation=<redacted>, valid=$valid)"

    companion object {
        /** An invalid pose: zeros, never a stale pose. */
        val INVALID = XrSamplePose(
            doubleArrayOf(0.0, 0.0, 0.0),
            doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            false,
        )
    }
}

/** One controller (one hand): grip + aim poses, trigger / grip floats 0..1. */
data class XrControllerSample(
    val grip: XrSamplePose,
    val aim: XrSamplePose,
    val trigger: Float,
    val gripValue: Float,
    /** M4 thumbstick X (-1..1; + is stick-right, OpenXR convention). */
    val thumbstickX: Float = 0f,
    /** M4 thumbstick Y (-1..1; + is stick-up / forward, OpenXR convention). */
    val thumbstickY: Float = 0f,
    /** M4 face-button bitmask: [TOUCH_BUTTON_PRIMARY] / [TOUCH_BUTTON_SECONDARY] / [TOUCH_BUTTON_MENU]. */
    val buttons: Int = 0,
) {
    // The poses, trigger / grip floats and stick
    // axes never ride a toString (M6 step 518).
    override fun toString(): String =
        "XrControllerSample(grip=<redacted>, " +
            "aim=<redacted>, trigger=<redacted>, " +
            "gripValue=<redacted>, " +
            "thumbstickX=<redacted>, " +
            "thumbstickY=<redacted>, buttons=$buttons)"

    companion object {
        val INVALID = XrControllerSample(
            XrSamplePose.INVALID, XrSamplePose.INVALID, 0f, 0f,
        )
    }
}

/** M4 touch button bit: primary — A (right) / X (left). */
const val TOUCH_BUTTON_PRIMARY: Int = 1

/** M4 touch button bit: secondary — B (right) / Y (left). */
const val TOUCH_BUTTON_SECONDARY: Int = 2

/** M4 touch button bit: menu (left only; the right subaction has no menu button). */
const val TOUCH_BUTTON_MENU: Int = 4

/** One hand-tracking joint: position + validity, as the runtime reported it. */
data class XrHandJointSample(
    val position: DoubleArray,
    val positionValid: Boolean,
    val orientationValid: Boolean,
) {
    // The joint position never rides a
    // toString (M6 step 532); validity stays.
    override fun toString(): String =
        "XrHandJointSample(position=<redacted>, " +
            "positionValid=$positionValid, " +
            "orientationValid=$orientationValid)"
}

/** One hand's 26-joint sample (XR_EXT_hand_tracking order). */
data class XrHandSample(
    val valid: Boolean,
    val joints: List<XrHandJointSample>,
    val wristOrientation: DoubleArray,
    val wristOrientationValid: Boolean,
) {
    // The joint sample whole never rides a
    // toString (M6 step 518).
    override fun toString(): String =
        "XrHandSample(valid=$valid, " +
            "joints=<redacted:${joints.size}>, " +
            "wristOrientation=<redacted>, " +
            "wristOrientationValid=$wristOrientationValid)"

    companion object {
        val INVALID = XrHandSample(
            valid = false,
            joints = List(HAND_JOINT_COUNT) {
                XrHandJointSample(doubleArrayOf(0.0, 0.0, 0.0), false, false)
            },
            wristOrientation = doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            wristOrientationValid = false,
        )
    }
}

/** One body joint: position + orientation in LOCAL space, as the runtime reported it. */
data class XrBodyJointSample(
    val position: DoubleArray,
    val orientation: DoubleArray,
    val valid: Boolean,
) {
    // The joint pose never rides a toString
    // (M6 step 532); validity stays.
    override fun toString(): String =
        "XrBodyJointSample(position=<redacted>, " +
            "orientation=<redacted>, valid=$valid)"
}

/** The body sample: the 13 joints the wire carries, by [JointId]. */
data class XrBodySample(
    val valid: Boolean,
    val joints: Map<JointId, XrBodyJointSample>,
) {
    // The body joints whole never ride a
    // toString (M6 step 518).
    override fun toString(): String =
        "XrBodySample(valid=$valid, " +
            "joints=<redacted:${joints.size}>)"

    companion object {
        val INVALID = XrBodySample(false, emptyMap())
    }
}

/** One native sample call: the packed capture state for one frame. */
data class XrSampleFacts(
    val kind: XrSampleKind,
    val reason: String,
    val xrResult: Int?,
    val timestampNs: Long,
    val gaze: XrSamplePose,
    val leftController: XrControllerSample,
    val rightController: XrControllerSample,
    val leftHand: XrHandSample,
    val rightHand: XrHandSample,
    val body: XrBodySample,
) {
    // The reason and the gaze / controller /
    // hand / body sample whole never ride a
    // toString (M6 step 518).
    override fun toString(): String =
        "XrSampleFacts(kind=$kind, " +
            "reason=<redacted>, xrResult=$xrResult, " +
            "timestampNs=$timestampNs, " +
            "gaze=<redacted>, leftController=<redacted>, " +
            "rightController=<redacted>, " +
            "leftHand=<redacted>, rightHand=<redacted>, " +
            "body=<redacted>)"
}

/** One native capture-create call: which sources were set up. */
data class XrSampleCreateFacts(
    val kind: XrSampleKind,
    val reason: String,
    val xrResult: Int?,
    /** Null = not attempted (the extension was not enabled). */
    val eyeCreated: Boolean?,
    /** Null = not attempted (the extension was not enabled). */
    val handCreated: Boolean?,
    /** Null = not attempted (the extension was not enabled). */
    val bodyCreated: Boolean?,
    /** Null = not attempted (no Touch profile attempt was made). */
    val controllersCreated: Boolean?,
    /** The body-tracker's joint set ("default" / "full_body_meta"), null when none was created. */
    val bodyJointSet: String?,
) {
    // The native reason and joint-set words
    // never ride a toString (M6 step 519).
    override fun toString(): String =
        "XrSampleCreateFacts(kind=$kind, " +
            "reason=<redacted>, xrResult=$xrResult, " +
            "eyeCreated=$eyeCreated, " +
            "handCreated=$handCreated, " +
            "bodyCreated=$bodyCreated, " +
            "controllersCreated=$controllersCreated, " +
            "bodyJointSet=<redacted:${bodyJointSet != null}>)"
}

/** The hand-tracking joint count (XR_HAND_JOINT_COUNT_EXT, spec). */
const val HAND_JOINT_COUNT: Int = 26

/** The body joints the wire carries, in wire order (JointId order). */
val SAMPLE_BODY_JOINTS: List<JointId> = listOf(
    JointId.PELVIS,
    JointId.TORSO,
    JointId.CHEST,
    JointId.NECK,
    JointId.HEAD,
    JointId.COLLAR_LEFT,
    JointId.COLLAR_RIGHT,
    JointId.SHOULDER_LEFT,
    JointId.SHOULDER_RIGHT,
    JointId.ELBOW_LEFT,
    JointId.ELBOW_RIGHT,
    JointId.WRIST_LEFT,
    JointId.WRIST_RIGHT,
)

/**
 * The JNI sample wire field count (see
 * app/src/main/cpp/xr_sample_jni.cpp): 4 header + 8 gaze + 2 x 18
 * controllers + 2 x 109 hands (1 valid + 26 x 4 joints + 4 wrist
 * orientation) + 105 body (1 valid + 13 x 8 joints) + 6 touch
 * (M4: per controller, thumbstick X, thumbstick Y, button
 * bitmask — appended at the tail, so the established offsets
 * never shift). The C++ header (kSampleWireFieldCount) states the
 * same arithmetic; a mismatch is a malformed sample, never a
 * half-read one.
 */
const val SAMPLE_WIRE_FIELD_COUNT: Int =
    4 + 8 + 2 * 18 + 2 * (1 + 26 * 4 + 4) + (1 + 13 * 8) + 6

/** The touch tail's first field: the left controller's thumbstick X (see xr_sample_jni.cpp). */
const val SAMPLE_TOUCH_TAIL_BASE: Int = 371

/**
 * The capture-sampling surface the JNI bridge implements.
 *
 * [sample]'s [sampleEye] is the eye-capture gate
 * (docs/M5-EYE-GAZE-SKIP.md): false tells the native side to skip
 * the eye-gaze action locate entirely, so no gaze data is read
 * from the runtime at all this frame — the gaze fields still
 * arrive, as invalid, so the wire shape never changes. True is
 * the default: existing callers sample the eye exactly as before.
 */
interface XrSampleBridge {
    fun create(): XrSampleCreateFacts
    fun sample(displayTimeNs: Long, sampleEye: Boolean = true, sampleHands: Boolean = true, sampleBody: Boolean = true): XrSampleFacts
    fun destroy(): XrFrameCallFacts
}

/** The honest degrade: no native library, no capture — never a crash. */
object LoaderMissingXrSampleBridge : XrSampleBridge {
    private const val REASON =
        "Native OpenXR loader library (quest_xr) is not linked on this build"

    override fun create(): XrSampleCreateFacts = XrSampleCreateFacts(
        kind = XrSampleKind.LOADER_MISSING,
        reason = REASON,
        xrResult = null,
        eyeCreated = null,
        handCreated = null,
        bodyCreated = null,
        controllersCreated = null,
        bodyJointSet = null,
    )

    override fun sample(displayTimeNs: Long, sampleEye: Boolean, sampleHands: Boolean, sampleBody: Boolean): XrSampleFacts = XrSampleFacts(
        kind = XrSampleKind.LOADER_MISSING,
        reason = REASON,
        xrResult = null,
        timestampNs = 0L,
        gaze = XrSamplePose.INVALID,
        leftController = XrControllerSample.INVALID,
        rightController = XrControllerSample.INVALID,
        leftHand = XrHandSample.INVALID,
        rightHand = XrHandSample.INVALID,
        body = XrBodySample.INVALID,
    )

    override fun destroy(): XrFrameCallFacts = XrFrameCallFacts(true, "", null)
}

/**
 * Parses the JNI string array from `nativeCreateRaw()` (see
 * app/src/main/cpp/xr_sample_jni.cpp for the field order). Never
 * throws: a malformed array degrades to a failed create with a
 * reason, never a crash.
 */
fun parseNativeSampleCreate(raw: Array<String>): XrSampleCreateFacts {
    fun malformed(reason: String) = XrSampleCreateFacts(
        kind = XrSampleKind.ERROR,
        reason = reason,
        xrResult = null,
        eyeCreated = null,
        handCreated = null,
        bodyCreated = null,
        controllersCreated = null,
        bodyJointSet = null,
    )
    if (raw.size != 8) {
        return malformed(
            "Malformed native sample create result " +
                "(expected 8 fields, got ${raw.size})",
        )
    }
    val kind = when (raw[0]) {
        "OK" -> XrSampleKind.OK
        "ABSENT" -> XrSampleKind.ABSENT
        "LOADER_MISSING" -> XrSampleKind.LOADER_MISSING
        "ERROR" -> XrSampleKind.ERROR
        else -> return malformed("Unknown native sample create kind '${raw[0]}'")
    }
    // A created flag outside "1" / "0" / "" is wire no honest
    // native side sent (M6 step 583): it aliased the documented
    // not-attempted unknown.
    val createdFlags = (3..6).map {
        parseNativeTriStateFlagOrNull(raw[it])
    }
    if (createdFlags.any { it == null }) {
        return malformed(
            "Malformed native sample create result " +
                "(created flag)",
        )
    }
    return XrSampleCreateFacts(
        kind = kind,
        reason = raw[1],
        xrResult = parseNativeIntOrNull(raw[2]),
        eyeCreated = createdFlags[0]?.value,
        handCreated = createdFlags[1]?.value,
        bodyCreated = createdFlags[2]?.value,
        controllersCreated = createdFlags[3]?.value,
        bodyJointSet = raw[7].ifEmpty { null },
    )
}

/**
 * Parses the JNI string array from `nativeSampleRaw()` (see
 * app/src/main/cpp/xr_sample_jni.cpp for the field order). Never
 * throws: a malformed array — wrong length, unknown kind, garbage
 * numbers — degrades to error facts with every source invalid,
 * never a crash and never an invented sample.
 * Non-finite numbers are garbage here (M6 step 553, as step 552
 * for the frame parser): the native fields are OpenXR floats
 * widened to Double (trigger / grip / thumbstick stay Float), so
 * a "NaN" / "Infinity" spelling, an overflowing exponent
 * ("1e999"), or a finite value past Float range is a wire value
 * no honest native side sent, and the whole sample is refused
 * rather than parsed into OK facts carrying a pose or axis
 * nobody stood behind.
 */
fun parseNativeSample(raw: Array<String>): XrSampleFacts {
    fun malformed(reason: String) = XrSampleFacts(
        kind = XrSampleKind.ERROR,
        reason = reason,
        xrResult = null,
        timestampNs = 0L,
        gaze = XrSamplePose.INVALID,
        leftController = XrControllerSample.INVALID,
        rightController = XrControllerSample.INVALID,
        leftHand = XrHandSample.INVALID,
        rightHand = XrHandSample.INVALID,
        body = XrBodySample.INVALID,
    )
    if (raw.size < 4) {
        return malformed(
            "Malformed native sample result " +
                "(expected at least 4 fields, got ${raw.size})",
        )
    }
    val kind = when (raw[0]) {
        "OK" -> XrSampleKind.OK
        "ABSENT" -> XrSampleKind.ABSENT
        "LOADER_MISSING" -> XrSampleKind.LOADER_MISSING
        "ERROR" -> XrSampleKind.ERROR
        else -> return malformed("Unknown native sample kind '${raw[0]}'")
    }
    if (kind != XrSampleKind.OK) {
        return XrSampleFacts(
            kind = kind,
            reason = raw[1].ifEmpty { "Native sample reported $kind with no reason" },
            xrResult = parseNativeIntOrNull(raw[2]),
            timestampNs = 0L,
            gaze = XrSamplePose.INVALID,
            leftController = XrControllerSample.INVALID,
            rightController = XrControllerSample.INVALID,
            leftHand = XrHandSample.INVALID,
            rightHand = XrHandSample.INVALID,
            body = XrBodySample.INVALID,
        )
    }
    if (raw.size != SAMPLE_WIRE_FIELD_COUNT) {
        return malformed(
            "Malformed native sample result " +
                "(expected $SAMPLE_WIRE_FIELD_COUNT fields, got ${raw.size})",
        )
    }
    // toDoubleOrNull alone accepts the "NaN" / "Infinity"
    // spellings and overflowing exponents ("1e999" parses to
    // Infinity), and a huge finite value (1e39) would narrow
    // to Infinity in the Float consumers downstream. The
    // native fields start as OpenXR floats, so anything
    // non-finite or past Float range refuses the sample
    // (M6 step 553); ordinary values pass through untouched.
    // The Float fields (trigger / grip / thumbstick) get the
    // same treatment: toFloatOrNull accepts the same
    // spellings, and a past-range exponent ("1e39") parses
    // to Infinity rather than failing, so finiteness is the
    // whole check there.
    fun num(index: Int): Double? =
        parseNativeDoubleOrNull(raw[index])?.takeIf {
            it.isFinite() &&
                it >= -Float.MAX_VALUE.toDouble() &&
                it <= Float.MAX_VALUE.toDouble()
        }
    fun fnum(index: Int): Float? =
        parseNativeFloatOrNull(raw[index])?.takeIf { it.isFinite() }
    // A non-"1"/"0" validity flag is wire no honest native
    // side sent (M6 step 582): it aliased false, an invalid
    // pose. Null refuses the whole sample as malformed,
    // like a garbage number.
    fun flag(index: Int): Boolean? =
        parseNativeFlagOrNull(raw[index])
    // A negative timestamp is wire no honest native side sent
    // (M6 step 556): it echoes the frame's XrTime display time,
    // and zero is the documented "none" value. Refused on the
    // same malformed path as an unparsable timestamp.
    val timestamp = parseNativeLongOrNull(raw[3])?.takeIf { it >= 0 }
        ?: return malformed("Malformed native sample result (timestamp)")
    fun pose(base: Int, valid: Boolean?): XrSamplePose? {
        if (valid == null) return null
        val position = doubleArrayOf(
            num(base) ?: return null,
            num(base + 1) ?: return null,
            num(base + 2) ?: return null,
        )
        val orientation = doubleArrayOf(
            num(base + 3) ?: return null,
            num(base + 4) ?: return null,
            num(base + 5) ?: return null,
            num(base + 6) ?: return null,
        )
        return XrSamplePose(position, orientation, valid)
    }
    // The gaze pose's validity rides in field 4; the pose fields
    // themselves carry no flag (see the JNI doc).
    val gaze = pose(5, flag(4))
        ?: return malformed("Malformed native sample result (gaze pose)")
    fun controller(base: Int): XrControllerSample? {
        val grip = pose(base + 1, flag(base)) ?: return null
        val aim = pose(base + 9, flag(base + 8)) ?: return null
        val trigger = fnum(base + 16) ?: return null
        val gripValue = fnum(base + 17) ?: return null
        return XrControllerSample(grip, aim, trigger, gripValue)
    }
    val leftController = controller(12)
        ?: return malformed("Malformed native sample result (left controller)")
    val rightController = controller(30)
        ?: return malformed("Malformed native sample result (right controller)")
    fun hand(base: Int): XrHandSample? {
        val joints = ArrayList<XrHandJointSample>(HAND_JOINT_COUNT)
        for (j in 0 until HAND_JOINT_COUNT) {
            val jb = base + 1 + 4 * j
            val position = doubleArrayOf(
                num(jb) ?: return null,
                num(jb + 1) ?: return null,
                num(jb + 2) ?: return null,
            )
            // Two booleans packed by the JNI (bit0 position
            // valid, bit1 orientation valid): honest values
            // are 0..3, and -1 would invent a valid joint
            // (M6 step 557).
            val flags = parseNativeIntOrNull(raw[jb + 3])
                ?.takeIf { it in 0..3 } ?: return null
            joints += XrHandJointSample(
                position = position,
                positionValid = (flags and 1) != 0,
                orientationValid = (flags and 2) != 0,
            )
        }
        val wristBase = base + 1 + 4 * HAND_JOINT_COUNT
        val wristOrientation = doubleArrayOf(
            num(wristBase) ?: return null,
            num(wristBase + 1) ?: return null,
            num(wristBase + 2) ?: return null,
            num(wristBase + 3) ?: return null,
        )
        // The wrist orientation's validity is the wrist joint's
        // orientation flag (joint 1 in the joint list).
        return XrHandSample(
            valid = flag(base) ?: return null,
            joints = joints,
            wristOrientation = wristOrientation,
            wristOrientationValid = joints[1].orientationValid,
        )
    }
    val leftHand = hand(48)
        ?: return malformed("Malformed native sample result (left hand)")
    val rightHand = hand(157)
        ?: return malformed("Malformed native sample result (right hand)")
    val bodyBase = 266
    val bodyJoints = mutableMapOf<JointId, XrBodyJointSample>()
    for ((i, id) in SAMPLE_BODY_JOINTS.withIndex()) {
        val jb = bodyBase + 1 + 8 * i
        val position = doubleArrayOf(
            num(jb) ?: return malformed("Malformed native sample result (body joint $id position)"),
            num(jb + 1) ?: return malformed("Malformed native sample result (body joint $id position)"),
            num(jb + 2) ?: return malformed("Malformed native sample result (body joint $id position)"),
        )
        val orientation = doubleArrayOf(
            num(jb + 3) ?: return malformed("Malformed native sample result (body joint $id orientation)"),
            num(jb + 4) ?: return malformed("Malformed native sample result (body joint $id orientation)"),
            num(jb + 5) ?: return malformed("Malformed native sample result (body joint $id orientation)"),
            num(jb + 6) ?: return malformed("Malformed native sample result (body joint $id orientation)"),
        )
        val jointValid = flag(jb + 7)
            ?: return malformed("Malformed native sample result (body joint $id valid flag)")
        bodyJoints[id] = XrBodyJointSample(position, orientation, jointValid)
    }
    // M4 touch tail (fields 371..376, appended after the body so
    // the offsets above never shift): per controller, thumbstick X,
    // thumbstick Y, button bitmask (LEFT then RIGHT). A garbage
    // tail field is malformed like any other garbage field — never
    // a half-read sample.
    fun touch(base: Int): Triple<Float, Float, Int>? {
        val x = fnum(base) ?: return null
        val y = fnum(base + 1) ?: return null
        // Three button bits packed natively (primary /
        // secondary / menu): honest values are 0..7, and
        // -1 would invent every button pressed at once
        // (M6 step 557).
        val buttons = parseNativeIntOrNull(raw[base + 2])
            ?.takeIf { it in 0..7 } ?: return null
        return Triple(x, y, buttons)
    }
    val leftTouch = touch(SAMPLE_TOUCH_TAIL_BASE)
        ?: return malformed("Malformed native sample result (left touch tail)")
    val rightTouch = touch(SAMPLE_TOUCH_TAIL_BASE + 3)
        ?: return malformed("Malformed native sample result (right touch tail)")
    return XrSampleFacts(
        kind = kind,
        reason = raw[1],
        xrResult = parseNativeIntOrNull(raw[2]),
        timestampNs = timestamp,
        gaze = gaze,
        leftController = leftController.copy(
            thumbstickX = leftTouch.first,
            thumbstickY = leftTouch.second,
            buttons = leftTouch.third,
        ),
        rightController = rightController.copy(
            thumbstickX = rightTouch.first,
            thumbstickY = rightTouch.second,
            buttons = rightTouch.third,
        ),
        leftHand = leftHand,
        rightHand = rightHand,
        body = XrBodySample(
            valid = flag(bodyBase)
                ?: return malformed("Malformed native sample result (body valid flag)"),
            joints = bodyJoints,
        ),
    )
}

/**
 * The native capture sampler behind a bridge, with the last facts
 * kept for the activity to report. One call per operation — the
 * native side owns the single-capture state, so this class adds no
 * cache beyond the guards below: a retry after a failure re-runs
 * the native call.
 *
 * Caller-bug guards (same discipline as the frame loop): a sample
 * without a created capture, or a second create while created,
 * are rejected in Kotlin without a native call — the fake bridge
 * in the harness counts calls, so a guard failure shows up as zero
 * calls.
 */
class NativeXrSample(private val bridge: XrSampleBridge) {

    /** Facts from the latest create call, null before the first. */
    var lastCreate: XrSampleCreateFacts? = null
        private set

    /** Facts from the latest sample call, null before the first. */
    var lastSample: XrSampleFacts? = null
        private set

    /** Facts from the latest destroy call, null before the first. */
    var lastDestroy: XrFrameCallFacts? = null
        private set

    /** Whether the native side reports a created capture. */
    var created: Boolean = false
        private set

    fun create(): XrSampleCreateFacts {
        if (created) {
            val facts = XrSampleCreateFacts(
                kind = XrSampleKind.ERROR,
                reason = "Capture is already created",
                xrResult = null,
                eyeCreated = null,
                handCreated = null,
                bodyCreated = null,
                controllersCreated = null,
                bodyJointSet = null,
            )
            lastCreate = facts
            return facts
        }
        val facts = bridge.create()
        lastCreate = facts
        if (facts.kind == XrSampleKind.OK) created = true
        return facts
    }

    fun sample(displayTimeNs: Long, sampleEye: Boolean = true, sampleHands: Boolean = true, sampleBody: Boolean = true): XrSampleFacts {
        if (!created) {
            val facts = XrSampleFacts(
                kind = XrSampleKind.ERROR,
                reason = "Capture is not created — create it first",
                xrResult = null,
                timestampNs = 0L,
                gaze = XrSamplePose.INVALID,
                leftController = XrControllerSample.INVALID,
                rightController = XrControllerSample.INVALID,
                leftHand = XrHandSample.INVALID,
                rightHand = XrHandSample.INVALID,
                body = XrBodySample.INVALID,
            )
            lastSample = facts
            return facts
        }
        val facts = bridge.sample(displayTimeNs, sampleEye, sampleHands, sampleBody)
        lastSample = facts
        return facts
    }

    fun destroy(): XrFrameCallFacts {
        val facts = bridge.destroy()
        lastDestroy = facts
        if (facts.ok) created = false
        return facts
    }
}

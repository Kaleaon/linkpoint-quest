package app.linkpoint.quest.xr

import app.linkpoint.core.tracking.FaceDataSource
import app.linkpoint.core.tracking.FaceExpression
import app.linkpoint.core.tracking.FaceWeights

/**
 * The native per-frame face tracking sampling for linkpoint-quest
 * (M5 sampling step, docs/M5-FACE-SAMPLING.md).
 *
 * Pure Kotlin: the native side is behind [XrFaceBridge], so the
 * mapping and the JNI wire format are verifiable on the JVM without
 * a Quest, a loader, or the NDK. The real bridge is
 * [JniXrFaceBridge] (one JNI call per operation); the harness
 * uses a fake bridge.
 *
 * One sample per frame, at the frame loop's predicted display
 * time: the 70 `XR_FB_face_tracking2` blendshape weights + the
 * two region confidences (lower face, upper face), the runtime's
 * validity flag, and the data source (VISUAL only, by
 * construction — the tracker never requests audio, and a sample
 * that answers AUDIO is refused by the feed, never driven).
 * The weights are copied position-for-position from the runtime's
 * array, in `XrFaceExpression2FB` order — the same order as the
 * core [FaceExpression] enum — and clamped 0..1 at intake by
 * [FaceWeights.fromRaw]. The feed ([FaceSampler]) smooths them
 * and hands one [FaceFrame] to the frame loop; this file only
 * carries the sample and parses it. An invalid frame is reported
 * as such, never faked: the feed drops it and the previous face
 * stands, instead of driving from weights the runtime did not
 * stand behind.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest Pro
 * runs it.
 */

/** The native face tracker's answer kind — mirrors the C++ FaceKind. */
enum class XrFaceKind {
    OK,
    ABSENT,
    LOADER_MISSING,
    ERROR,
}

/** One face sample: the 70 weights + 2 confidences for one frame. */
data class XrFaceSampleFacts(
    val kind: XrFaceKind,
    val reason: String,
    val xrResult: Int?,
    val timestampNs: Long,
    /** The runtime's `XrFaceExpressionWeights2FB.isValid`. */
    val valid: Boolean,
    /** VISUAL (the face cameras) or AUDIO (microphone-inferred) — the feed refuses AUDIO. */
    val dataSource: FaceDataSource,
    /** The 70 weights in `XrFaceExpression2FB` order, clamped 0..1 by the parser. */
    val weights: FloatArray,
    /** The 2 confidences (lower face, upper face), clamped 0..1 by the parser. */
    val confidences: FloatArray,
) {
    /**
     * M6 step 497 — the generated data-class
     * toString carried the raw weight and
     * confidence arrays. Face weights are
     * never logged or reported (the feed's
     * doc; docs/M6-FACE-WEIGHTS-SECRET-TOSTRING.md).
     * Both stand redacted; kind, validity,
     * source and timestamp stay.
     */
    override fun toString(): String =
        "XrFaceSampleFacts(kind=$kind, " +
            "reason=<redacted>, " +
            "xrResult=$xrResult, timestampNs=$timestampNs, " +
            "valid=$valid, dataSource=$dataSource, " +
            "weights=<redacted>, confidences=<redacted>)"

    companion object {
        /** An invalid sample: zeros, never a stale face. */
        val INVALID = XrFaceSampleFacts(
            kind = XrFaceKind.ERROR,
            reason = "",
            xrResult = null,
            timestampNs = 0L,
            valid = false,
            dataSource = FaceDataSource.VISUAL,
            weights = FloatArray(FaceExpression.COUNT),
            confidences = FloatArray(FaceSample.CONFIDENCE_COUNT),
        )
    }
}

/** The face confidence count (XR_FACE_CONFIDENCE2_COUNT_FB, spec). */
object FaceSample {
    const val CONFIDENCE_COUNT: Int = 2
}

/** One native face-tracker-create call: whether the tracker was set up. */
data class XrFaceCreateFacts(
    val kind: XrFaceKind,
    val reason: String,
    val xrResult: Int?,
    /** Null = not attempted (the attach never reported capture facts). */
    val faceEnabled: Boolean?,
    /** Null = not attempted (the extension was not enabled). */
    val faceCreated: Boolean?,
    /** The requested data source ("visual"), null when no tracker was created. */
    val dataSource: String?,
) {
    // The native reason and data-source words
    // never ride a toString (M6 step 519).
    override fun toString(): String =
        "XrFaceCreateFacts(kind=$kind, " +
            "reason=<redacted>, xrResult=$xrResult, " +
            "faceEnabled=$faceEnabled, " +
            "faceCreated=$faceCreated, " +
            "dataSource=<redacted:${dataSource != null}>)"
}

/**
 * The face wire field count (see
 * app/src/main/cpp/xr_face_jni.cpp): 4 header + valid + data
 * source + 70 weights + 2 confidences. The C++ header
 * (kFaceWireFieldCount) states the same arithmetic; a mismatch
 * is a malformed sample, never a half-read one.
 */
const val FACE_WIRE_FIELD_COUNT: Int = 4 + 1 + 1 + FaceExpression.COUNT + FaceSample.CONFIDENCE_COUNT

/** The face sample's data-source field: the visual (camera) source. */
const val FACE_DATA_SOURCE_VISUAL: String = "VISUAL"

/** The face sample's data-source field: the audio (microphone) source. */
const val FACE_DATA_SOURCE_AUDIO: String = "AUDIO"

/** The face-tracking surface the JNI bridge implements. */
interface XrFaceBridge {
    fun create(): XrFaceCreateFacts
    fun sample(displayTimeNs: Long): XrFaceSampleFacts
    fun destroy(): XrFrameCallFacts
}

/** The honest degrade: no native library, no face tracking — never a crash. */
object LoaderMissingXrFaceBridge : XrFaceBridge {
    private const val REASON =
        "Native OpenXR loader library (quest_xr) is not linked on this build"

    override fun create(): XrFaceCreateFacts = XrFaceCreateFacts(
        kind = XrFaceKind.LOADER_MISSING,
        reason = REASON,
        xrResult = null,
        faceEnabled = null,
        faceCreated = null,
        dataSource = null,
    )

    override fun sample(displayTimeNs: Long): XrFaceSampleFacts = XrFaceSampleFacts(
        kind = XrFaceKind.LOADER_MISSING,
        reason = REASON,
        xrResult = null,
        timestampNs = 0L,
        valid = false,
        dataSource = FaceDataSource.VISUAL,
        weights = FloatArray(FaceExpression.COUNT),
        confidences = FloatArray(FaceSample.CONFIDENCE_COUNT),
    )

    override fun destroy(): XrFrameCallFacts = XrFrameCallFacts(true, "", null)
}

/**
 * Parses the JNI string array from `nativeCreateRaw()` (see
 * app/src/main/cpp/xr_face_jni.cpp for the field order). Never
 * throws: a malformed array degrades to a failed create with a
 * reason, never a crash.
 */
fun parseNativeFaceCreate(raw: Array<String>): XrFaceCreateFacts {
    fun malformed(reason: String) = XrFaceCreateFacts(
        kind = XrFaceKind.ERROR,
        reason = reason,
        xrResult = null,
        faceEnabled = null,
        faceCreated = null,
        dataSource = null,
    )
    if (raw.size != 5) {
        return malformed(
            "Malformed native face create result " +
                "(expected 5 fields, got ${raw.size})",
        )
    }
    val kind = when (raw[0]) {
        "OK" -> XrFaceKind.OK
        "ABSENT" -> XrFaceKind.ABSENT
        "LOADER_MISSING" -> XrFaceKind.LOADER_MISSING
        "ERROR" -> XrFaceKind.ERROR
        else -> return malformed("Unknown native face create kind '${raw[0]}'")
    }
    // A face flag outside "1" / "0" / "" is wire no honest
    // native side sent (M6 step 583): it aliased the documented
    // not-attempted unknown.
    val faceEnabled = parseNativeTriStateFlagOrNull(raw[3])
        ?: return malformed(
            "Malformed native face create result " +
                "(enabled flag)",
        )
    val faceCreated = parseNativeTriStateFlagOrNull(raw[4])
        ?: return malformed(
            "Malformed native face create result " +
                "(created flag)",
        )
    return XrFaceCreateFacts(
        kind = kind,
        reason = raw[1],
        xrResult = parseNativeIntOrNull(raw[2]),
        faceEnabled = faceEnabled.value,
        faceCreated = faceCreated.value,
        dataSource = if (faceCreated.value == true) {
            "visual"
        } else {
            null
        },
    )
}

/**
 * Parses the JNI string array from `nativeSampleRaw()` (see
 * app/src/main/cpp/xr_face_jni.cpp for the field order). Never
 * throws: a malformed array — wrong length, unknown kind, garbage
 * numbers, unknown data source — degrades to error facts with an
 * invalid face, never a crash and never an invented sample.
 */
fun parseNativeFaceSample(raw: Array<String>): XrFaceSampleFacts {
    fun malformed(reason: String) = XrFaceSampleFacts(
        kind = XrFaceKind.ERROR,
        reason = reason,
        xrResult = null,
        timestampNs = 0L,
        valid = false,
        dataSource = FaceDataSource.VISUAL,
        weights = FloatArray(FaceExpression.COUNT),
        confidences = FloatArray(FaceSample.CONFIDENCE_COUNT),
    )
    if (raw.size < 4) {
        return malformed(
            "Malformed native face sample result " +
                "(expected at least 4 fields, got ${raw.size})",
        )
    }
    val kind = when (raw[0]) {
        "OK" -> XrFaceKind.OK
        "ABSENT" -> XrFaceKind.ABSENT
        "LOADER_MISSING" -> XrFaceKind.LOADER_MISSING
        "ERROR" -> XrFaceKind.ERROR
        else -> return malformed("Unknown native face sample kind '${raw[0]}'")
    }
    if (kind != XrFaceKind.OK) {
        return XrFaceSampleFacts(
            kind = kind,
            reason = raw[1].ifEmpty { "Native face sample reported $kind with no reason" },
            xrResult = parseNativeIntOrNull(raw[2]),
            timestampNs = 0L,
            valid = false,
            dataSource = FaceDataSource.VISUAL,
            weights = FloatArray(FaceExpression.COUNT),
            confidences = FloatArray(FaceSample.CONFIDENCE_COUNT),
        )
    }
    if (raw.size != FACE_WIRE_FIELD_COUNT) {
        return malformed(
            "Malformed native face sample result " +
                "(expected $FACE_WIRE_FIELD_COUNT fields, got ${raw.size})",
        )
    }
    // A negative timestamp is wire no honest native side sent
    // (M6 step 556): it echoes the frame's XrTime display time,
    // and zero is the documented "none" value. Refused on the
    // same malformed path as an unparsable timestamp.
    val timestamp = parseNativeLongOrNull(raw[3])?.takeIf { it >= 0 }
        ?: return malformed("Malformed native face sample result (timestamp)")
    val valid = when (raw[4]) {
        "1" -> true
        "0" -> false
        else -> return malformed("Malformed native face sample result (valid flag)")
    }
    val dataSource = when (raw[5]) {
        FACE_DATA_SOURCE_VISUAL -> FaceDataSource.VISUAL
        FACE_DATA_SOURCE_AUDIO -> FaceDataSource.AUDIO
        else -> return malformed(
            "Malformed native face sample result (data source '${raw[5]}')",
        )
    }
    // toFloatOrNull alone accepts the "NaN" / "Infinity"
    // spellings and overflowing exponents ("1e39" parses to
    // Infinity). A NaN weight would survive the 0..1 clamp
    // and poison the smoother for every later frame; an
    // Infinity would clamp to an invented maximum weight /
    // confidence. The native fields are OpenXR floats, so
    // anything non-finite refuses the sample (M6 step 554);
    // ordinary values pass through untouched, finite
    // out-of-range values still clamp downstream.
    fun fnum(index: Int): Float? =
        parseNativeFloatOrNull(raw[index])?.takeIf { it.isFinite() }
    val weights = FloatArray(FaceExpression.COUNT) { i ->
        fnum(6 + i)
            ?: return malformed("Malformed native face sample result (weight $i)")
    }
    val confidences = FloatArray(FaceSample.CONFIDENCE_COUNT) { i ->
        fnum(6 + FaceExpression.COUNT + i)
            ?: return malformed("Malformed native face sample result (confidence $i)")
    }
    return XrFaceSampleFacts(
        kind = kind,
        reason = raw[1],
        xrResult = parseNativeIntOrNull(raw[2]),
        timestampNs = timestamp,
        valid = valid,
        dataSource = dataSource,
        weights = weights,
        confidences = confidences,
    )
}

/**
 * The native face tracker behind a bridge, with the last facts
 * kept for the activity to report. One call per operation — the
 * native side owns the single-tracker state, so this class adds no
 * cache beyond the guards below: a retry after a failure re-runs
 * the native call.
 *
 * Caller-bug guards (same discipline as the capture sampler): a
 * sample without a created tracker, or a second create while
 * created, are rejected in Kotlin without a native call — the
 * fake bridge in the harness counts calls, so a guard failure
 * shows up as zero calls.
 */
class NativeXrFace(private val bridge: XrFaceBridge) {

    /** Facts from the latest create call, null before the first. */
    var lastCreate: XrFaceCreateFacts? = null
        private set

    /** Facts from the latest sample call, null before the first. */
    var lastSample: XrFaceSampleFacts? = null
        private set

    /** Facts from the latest destroy call, null before the first. */
    var lastDestroy: XrFrameCallFacts? = null
        private set

    /** Whether the native side reports a created tracker. */
    var created: Boolean = false
        private set

    fun create(): XrFaceCreateFacts {
        if (created) {
            val facts = XrFaceCreateFacts(
                kind = XrFaceKind.ERROR,
                reason = "Face tracker is already created",
                xrResult = null,
                faceEnabled = null,
                faceCreated = null,
                dataSource = null,
            )
            lastCreate = facts
            return facts
        }
        val facts = bridge.create()
        lastCreate = facts
        if (facts.kind == XrFaceKind.OK && facts.faceCreated == true) created = true
        return facts
    }

    fun sample(displayTimeNs: Long): XrFaceSampleFacts {
        if (!created) {
            val facts = XrFaceSampleFacts(
                kind = XrFaceKind.ERROR,
                reason = "Face tracker is not created — create it first",
                xrResult = null,
                timestampNs = 0L,
                valid = false,
                dataSource = FaceDataSource.VISUAL,
                weights = FloatArray(FaceExpression.COUNT),
                confidences = FloatArray(FaceSample.CONFIDENCE_COUNT),
            )
            lastSample = facts
            return facts
        }
        val facts = bridge.sample(displayTimeNs)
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

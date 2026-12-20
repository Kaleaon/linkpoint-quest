package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.SAMPLE_WIRE_FIELD_COUNT
import app.linkpoint.quest.xr.XrFrameKind
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.parseNativeFrameViews
import app.linkpoint.quest.xr.parseNativeSample
import java.io.File

/**
 * ProbeHarness section 611 (M6 step 557)
 * lives in its own file, like sections
 * 332-610. UNVERIFIED-ON-DEVICE.
 *
 * The native flag/bitmask survey step
 * 556 named: head/view flags and
 * hand-joint flags are two booleans
 * packed by the JNI (honest 0..3), the
 * touch button mask is three bits
 * packed natively (honest 0..7), yet
 * all three parsers took any Int. A -1
 * has every bit set, so it invented a
 * valid head/view/joint pose or every
 * button pressed at once. Values
 * outside the packed mask now refuse
 * on each parser's existing malformed
 * path; ordinary values pass
 * bit-for-bit and non-OK facts are
 * unchanged. Result codes stay
 * legitimately negative.
 * Docs: docs/M6-NATIVE-FLAG-MASK.md.
 */
internal fun nativeFlagMaskChecks(
    seed: File,
) {
    // --- 611. M6, native flag/bitmask
    // numbers, step 557
    // (docs/M6-NATIVE-FLAG-MASK.md).
    fun goodViewsRaw(): Array<String> {
        val raw = Array(36) { "0.000000" }
        raw[0] = "OK"
        raw[1] = ""
        raw[2] = ""
        raw[3] = "2"
        raw[10] = "1.000000"
        raw[11] = "3"
        raw[18] = "1.000000"
        raw[23] = "1"
        raw[30] = "1.000000"
        raw[35] = "2"
        return raw
    }
    fun goodSampleRaw(): Array<String> {
        val raw = Array(SAMPLE_WIRE_FIELD_COUNT) { "0.000000" }
        raw[0] = "OK"
        raw[1] = ""
        raw[2] = ""
        raw[3] = "123456789"
        raw[4] = "1"
        raw[11] = "1.000000"
        raw[12] = "1"
        raw[20] = "1"
        raw[30] = "1"
        raw[38] = "1"
        raw[48] = "1"
        raw[157] = "1"
        for (j in 0 until 26) {
            raw[52 + 4 * j] = "0"
            raw[161 + 4 * j] = "0"
        }
        raw[266] = "1"
        for (i in 0 until 13) {
            raw[274 + 8 * i] = "0"
        }
        raw[373] = "0"
        raw[376] = "0"
        return raw
    }
    fun viewsRefused(index: Int, value: String): Boolean {
        val raw = goodViewsRaw()
        raw[index] = value
        val facts = parseNativeFrameViews(raw)
        return facts.kind == XrFrameKind.ERROR &&
            facts.views.isEmpty() &&
            !facts.headPositionValid &&
            !facts.headOrientationValid &&
            facts.reason.contains("flags")
    }
    fun sampleRefused(index: Int, value: String): Boolean {
        val raw = goodSampleRaw()
        raw[index] = value
        val facts = parseNativeSample(raw)
        return facts.kind == XrSampleKind.ERROR &&
            facts.timestampNs == 0L &&
            !facts.gaze.valid &&
            facts.leftController.buttons == 0 &&
            facts.rightController.buttons == 0 &&
            facts.reason.contains("Malformed")
    }
    check("ordinary flags and buttons parse bit-for-bit") {
        val views = parseNativeFrameViews(goodViewsRaw())
        val raw = goodSampleRaw()
        raw[52] = "3"
        raw[161] = "1"
        raw[373] = "7"
        raw[376] = "5"
        val sample = parseNativeSample(raw)
        views.kind == XrFrameKind.OK &&
            views.headPositionValid &&
            views.headOrientationValid &&
            views.views.size == 2 &&
            views.views[0].positionValid &&
            !views.views[0].orientationValid &&
            !views.views[1].positionValid &&
            views.views[1].orientationValid &&
            sample.kind == XrSampleKind.OK &&
            sample.leftHand.joints[0].positionValid &&
            sample.leftHand.joints[0].orientationValid &&
            sample.rightHand.joints[0].positionValid &&
            !sample.rightHand.joints[0].orientationValid &&
            sample.leftController.buttons == 7 &&
            sample.rightController.buttons == 5
    }
    check("negative head flags refuse the frame") {
        viewsRefused(11, "-1") &&
            viewsRefused(11, Int.MIN_VALUE.toString())
    }
    check("out-of-mask head flags refuse the frame") {
        viewsRefused(11, "4") &&
            viewsRefused(11, Int.MAX_VALUE.toString())
    }
    check("view flags outside the mask refuse the frame") {
        viewsRefused(23, "-1") && viewsRefused(35, "4")
    }
    check("hand-joint flags outside the mask refuse the sample") {
        sampleRefused(52, "-1") && sampleRefused(161, "4")
    }
    check("button mask outside the bits refuses the sample") {
        sampleRefused(373, "-1") && sampleRefused(376, "8")
    }
    check("mask boundaries parse exact") {
        val raw = goodViewsRaw()
        raw[11] = "0"
        raw[23] = "3"
        raw[35] = "0"
        val views = parseNativeFrameViews(raw)
        val sampleRaw = goodSampleRaw()
        sampleRaw[373] = "0"
        sampleRaw[376] = "7"
        val sample = parseNativeSample(sampleRaw)
        views.kind == XrFrameKind.OK &&
            !views.headPositionValid &&
            !views.headOrientationValid &&
            views.views[0].positionValid &&
            views.views[0].orientationValid &&
            !views.views[1].positionValid &&
            sample.kind == XrSampleKind.OK &&
            sample.leftController.buttons == 0 &&
            sample.rightController.buttons == 7
    }
    check("non-OK facts unchanged, result codes stay negative") {
        val views = parseNativeFrameViews(
            arrayOf("ERROR", "session lost", "-2", ""),
        )
        val sample = parseNativeSample(
            arrayOf("ERROR", "tracker lost", "-9", ""),
        )
        views.kind == XrFrameKind.ERROR &&
            views.reason == "session lost" &&
            views.xrResult == -2 && views.views.isEmpty() &&
            sample.kind == XrSampleKind.ERROR &&
            sample.reason == "tracker lost" &&
            sample.xrResult == -9
    }
}

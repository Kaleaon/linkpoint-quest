package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.FACE_WIRE_FIELD_COUNT
import app.linkpoint.quest.xr.SAMPLE_WIRE_FIELD_COUNT
import app.linkpoint.quest.xr.XrFaceKind
import app.linkpoint.quest.xr.XrFrameKind
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.parseNativeFaceSample
import app.linkpoint.quest.xr.parseNativeFrameWait
import app.linkpoint.quest.xr.parseNativeQuadCall
import app.linkpoint.quest.xr.parseNativeSample
import app.linkpoint.quest.xr.parseNativeSwapchainCall
import java.io.File

/**
 * ProbeHarness section 610 (M6 step 556)
 * lives in its own file, like sections
 * 332-609. UNVERIFIED-ON-DEVICE.
 *
 * The native int/long survey continued:
 * frame-wait display time/period, the
 * swapchain/quad acquire image indices,
 * and the sample/face timestamps all
 * parsed a negative value into OK facts.
 * No honest native side sends one: XrTime
 * is a monotonic nanosecond clock (zero
 * is the documented "none"), the period
 * is a duration, and an image index is a
 * uint32 the JNI prints as "" when there
 * is none. Negatives now refuse on each
 * parser's existing malformed path;
 * ordinary values pass bit-for-bit and
 * non-OK facts are unchanged.
 * Docs: docs/M6-NATIVE-TIME-INDEX.md.
 */
internal fun nativeTimeIndexChecks(
    seed: File,
) {
    // --- 610. M6, native time/index
    // numbers, step 556
    // (docs/M6-NATIVE-TIME-INDEX.md).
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
    fun goodFaceRaw(): Array<String> {
        val raw = Array(FACE_WIRE_FIELD_COUNT) { "0.000000" }
        raw[0] = "OK"
        raw[1] = ""
        raw[2] = ""
        raw[3] = "123456789"
        raw[4] = "1"
        raw[5] = "VISUAL"
        return raw
    }
    fun waitRefused(time: String, period: String): Boolean {
        val facts = parseNativeFrameWait(
            arrayOf("OK", "1", time, period, "", ""),
        )
        return facts.kind == XrFrameKind.LOADER_MISSING &&
            !facts.shouldRender &&
            facts.predictedDisplayTimeNs == 0L &&
            facts.predictedDisplayPeriodNs == 0L &&
            facts.reason.contains("Malformed")
    }
    check("ordinary times and indices parse bit-for-bit") {
        val wait = parseNativeFrameWait(
            arrayOf("OK", "1", "123456789", "13888889", "", ""),
        )
        val swap = parseNativeSwapchainCall(
            arrayOf("OK", "", "2", ""),
        )
        val quad = parseNativeQuadCall(
            arrayOf("OK", "", "2", "", ""),
        )
        val sample = parseNativeSample(goodSampleRaw())
        val face = parseNativeFaceSample(goodFaceRaw())
        wait.kind == XrFrameKind.OK && wait.shouldRender &&
            wait.predictedDisplayTimeNs == 123456789L &&
            wait.predictedDisplayPeriodNs == 13_888_889L &&
            swap.ok && swap.imageIndex == 2 &&
            quad.ok && quad.imageIndex == 2 &&
            sample.kind == XrSampleKind.OK &&
            sample.timestampNs == 123456789L &&
            face.kind == XrFaceKind.OK &&
            face.timestampNs == 123456789L && face.valid
    }
    check("negative display time refuses the wait") {
        waitRefused("-1", "13888889") &&
            waitRefused(Long.MIN_VALUE.toString(), "13888889")
    }
    check("negative display period refuses the wait") {
        waitRefused("123456789", "-1") &&
            waitRefused("123456789", Long.MIN_VALUE.toString())
    }
    check("negative swapchain image index refuses the call") {
        val neg = parseNativeSwapchainCall(
            arrayOf("OK", "", "-1", ""),
        )
        val floor = parseNativeSwapchainCall(
            arrayOf("OK", "", Int.MIN_VALUE.toString(), ""),
        )
        !neg.ok && neg.imageIndex == null &&
            neg.reason.contains("negative image index") &&
            !floor.ok && floor.imageIndex == null
    }
    check("negative quad image index refuses the call") {
        val neg = parseNativeQuadCall(
            arrayOf("OK", "", "-1", "", ""),
        )
        val floor = parseNativeQuadCall(
            arrayOf("OK", "", Int.MIN_VALUE.toString(), "", ""),
        )
        !neg.ok && neg.imageIndex == null &&
            neg.reason.contains("negative image index") &&
            !floor.ok && floor.imageIndex == null
    }
    check("negative sample timestamp refuses the sample") {
        fun refused(value: String): Boolean {
            val raw = goodSampleRaw()
            raw[3] = value
            val facts = parseNativeSample(raw)
            return facts.kind == XrSampleKind.ERROR &&
                facts.timestampNs == 0L &&
                !facts.gaze.valid &&
                facts.reason.contains("timestamp")
        }
        refused("-1") && refused(Long.MIN_VALUE.toString())
    }
    check("negative face timestamp refuses the sample") {
        fun refused(value: String): Boolean {
            val raw = goodFaceRaw()
            raw[3] = value
            val facts = parseNativeFaceSample(raw)
            return facts.kind == XrFaceKind.ERROR &&
                facts.timestampNs == 0L && !facts.valid &&
                facts.weights.all { it == 0f } &&
                facts.reason.contains("timestamp")
        }
        refused("-1") && refused(Long.MIN_VALUE.toString())
    }
    check("boundary exact, non-OK facts unchanged") {
        // Zero is the documented "none" for
        // times/timestamps and a real first
        // image index; the Long/Int ceilings
        // still parse. ERROR facts keep
        // their reason/code, and the null
        // index of wait/release/destroy
        // stays a success.
        val zeroWait = parseNativeFrameWait(
            arrayOf("OK", "0", "0", "0", "", ""),
        )
        val maxWait = parseNativeFrameWait(
            arrayOf(
                "OK", "1", Long.MAX_VALUE.toString(),
                Long.MAX_VALUE.toString(), "", "",
            ),
        )
        val zeroSwap = parseNativeSwapchainCall(
            arrayOf("OK", "", "0", ""),
        )
        val maxQuad = parseNativeQuadCall(
            arrayOf("OK", "", Int.MAX_VALUE.toString(), "", ""),
        )
        val nullSwap = parseNativeSwapchainCall(
            arrayOf("OK", "", "", ""),
        )
        val sampleRaw = goodSampleRaw()
        sampleRaw[3] = "0"
        val faceRaw = goodFaceRaw()
        faceRaw[3] = Long.MAX_VALUE.toString()
        val errorWait = parseNativeFrameWait(
            arrayOf("ERROR", "0", "0", "0", "session lost", "-2"),
        )
        val errorSwap = parseNativeSwapchainCall(
            arrayOf("ERROR", "already acquired", "", "-9"),
        )
        zeroWait.kind == XrFrameKind.OK &&
            zeroWait.predictedDisplayTimeNs == 0L &&
            zeroWait.predictedDisplayPeriodNs == 0L &&
            maxWait.kind == XrFrameKind.OK &&
            maxWait.predictedDisplayTimeNs == Long.MAX_VALUE &&
            maxWait.predictedDisplayPeriodNs == Long.MAX_VALUE &&
            zeroSwap.ok && zeroSwap.imageIndex == 0 &&
            maxQuad.ok && maxQuad.imageIndex == Int.MAX_VALUE &&
            nullSwap.ok && nullSwap.imageIndex == null &&
            parseNativeSample(sampleRaw).timestampNs == 0L &&
            parseNativeFaceSample(faceRaw).timestampNs ==
            Long.MAX_VALUE &&
            errorWait.kind == XrFrameKind.ERROR &&
            errorWait.reason == "session lost" &&
            errorWait.xrResult == -2 &&
            !errorSwap.ok &&
            errorSwap.reason == "already acquired" &&
            errorSwap.xrResult == -9 &&
            errorSwap.imageIndex == null
    }
}

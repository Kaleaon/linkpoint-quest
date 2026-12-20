package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.XrFaceKind
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.XrSessionAttachKind
import app.linkpoint.quest.xr.parseNativeAttach
import app.linkpoint.quest.xr.parseNativeFaceCreate
import app.linkpoint.quest.xr.parseNativeSampleCreate
import java.io.File

/**
 * ProbeHarness section 637 (M6 step 583)
 * lives in its own file, like sections
 * 332-636. UNVERIFIED-ON-DEVICE.
 *
 * Survey: native-wire tri-state flag
 * parsing, the remainder step 582 left
 * documented-unknown — resolvable from
 * the native source: every capture flag
 * the JNI side sends is exactly "1",
 * "0", or "" (unknown / not attempted;
 * flag_string(known, value),
 * created_flag(enabled, created), the
 * face-create forms), but the session
 * attach / sample create / face create
 * parsers read anything else as null
 * too, so "2", "true", " 1", or "01"
 * silently aliased the documented
 * unknown — an unreported capture
 * capability — instead of the malformed
 * result every other garbage field
 * produces. Exact or malformed now:
 * shared parseNativeTriStateFlagOrNull
 * (wrapper keeps unknown distinct from
 * malformed) at the three parsers, 14
 * fields. Safe, left: two-valued flags
 * (582), packed flag masks (557),
 * stored booleans (strict). Shell-owned,
 * no SEAM.
 * Docs: docs/M6-NATIVE-TRI-STATE-FLAG-CANONICAL.md.
 */
internal fun nativeTriStateFlagCanonicalChecks(
    seed: File,
) {
    // --- 637. M6, native tri-state flag
    // canonical form, step 583
    // (docs/M6-NATIVE-TRI-STATE-FLAG-CANONICAL.md).
    fun attachRaw(): Array<String> = arrayOf(
        "ATTACHED", "Meta XR", "Quest Pro", "", "0", "",
        "PRIMARY_STEREO",
        "1", "1", "0", "1", "1", "0", "1", "1",
    )
    fun attachRefused(index: Int, value: String): Boolean {
        val raw = attachRaw()
        raw[index] = value
        val facts = parseNativeAttach(raw)
        return facts.kind ==
            XrSessionAttachKind.LOADER_MISSING &&
            facts.eyeGazeEnabled == null &&
            "Malformed" in facts.reason
    }
    check("native attach tri-state flags exact") {
        val facts = parseNativeAttach(attachRaw())
        facts.kind == XrSessionAttachKind.ATTACHED &&
            facts.eyeGazeEnabled == true &&
            facts.bodyTrackingEnabled == false &&
            facts.faceTrackingSupported == true
    }
    check("native attach tri-state aliases refused") {
        attachRefused(7, "2") && attachRefused(10, "true") &&
            attachRefused(13, " 1") && attachRefused(14, "01")
    }
    fun sampleRefused(index: Int, value: String): Boolean {
        val raw = arrayOf(
            "OK", "", "", "1", "0", "", "1", "default",
        )
        raw[index] = value
        val facts = parseNativeSampleCreate(raw)
        return facts.kind == XrSampleKind.ERROR &&
            facts.eyeCreated == null &&
            "Malformed" in facts.reason
    }
    check("native sample create tri-state flags exact") {
        val facts = parseNativeSampleCreate(
            arrayOf("OK", "", "", "1", "0", "", "1", "default"),
        )
        facts.kind == XrSampleKind.OK &&
            facts.eyeCreated == true &&
            facts.handCreated == false &&
            facts.bodyCreated == null &&
            facts.controllersCreated == true
    }
    check("native sample create tri-state aliases refused") {
        sampleRefused(3, "yes") && sampleRefused(4, "-0") &&
            sampleRefused(6, "1 ")
    }
    fun faceRefused(index: Int, value: String): Boolean {
        val raw = arrayOf("OK", "", "", "1", "1")
        raw[index] = value
        val facts = parseNativeFaceCreate(raw)
        return facts.kind == XrFaceKind.ERROR &&
            facts.faceEnabled == null &&
            facts.dataSource == null &&
            "Malformed" in facts.reason
    }
    check("native face create tri-state flags exact") {
        val created = parseNativeFaceCreate(
            arrayOf("OK", "", "", "1", "1"),
        )
        val notAttempted = parseNativeFaceCreate(
            arrayOf("OK", "", "", "0", ""),
        )
        created.kind == XrFaceKind.OK &&
            created.faceEnabled == true &&
            created.faceCreated == true &&
            created.dataSource == "visual" &&
            notAttempted.faceEnabled == false &&
            notAttempted.faceCreated == null &&
            notAttempted.dataSource == null
    }
    check("native face create tri-state aliases refused") {
        faceRefused(3, "2") && faceRefused(4, "true") &&
            faceRefused(4, "0.000000")
    }
    check("native tri-state unknown stays unknown") {
        val attach = parseNativeAttach(
            arrayOf(
                "ABSENT", "", "", "no", "-51", "", "",
                "", "", "", "", "", "", "", "",
            ),
        )
        val sample = parseNativeSampleCreate(
            arrayOf("ABSENT", "no", "", "", "", "", "", ""),
        )
        val face = parseNativeFaceCreate(
            arrayOf("ABSENT", "no", "", "", ""),
        )
        attach.kind == XrSessionAttachKind.ABSENT &&
            attach.eyeGazeEnabled == null &&
            attach.faceTrackingSupported == null &&
            sample.kind == XrSampleKind.ABSENT &&
            sample.eyeCreated == null &&
            face.kind == XrFaceKind.ABSENT &&
            face.faceEnabled == null &&
            face.faceCreated == null
    }
    check("native tri-state sources exact or malformed") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        val helper = read(base + "NativeWireNumbers.kt")
        val parsers = listOf(
            "NativeXrSession.kt",
            "NativeXrSample.kt",
            "NativeXrFace.kt",
        ).map { read(base + it) }
        "fun parseNativeTriStateFlagOrNull(" in helper &&
            parsers.all {
                "parseNativeTriStateFlagOrNull(" in it
            } &&
            parsers.none { "else -> null" in it }
    }
}

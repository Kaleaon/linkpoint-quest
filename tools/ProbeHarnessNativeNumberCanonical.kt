package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.XrFrameKind
import app.linkpoint.quest.xr.XrLoaderKind
import app.linkpoint.quest.xr.XrSwapchainKind
import app.linkpoint.quest.xr.parseNativeFrameWait
import app.linkpoint.quest.xr.parseNativeProbe
import app.linkpoint.quest.xr.parseNativeSwapchains
import java.io.File

/**
 * ProbeHarness section 634 (M6 step 580)
 * lives in its own file, like sections
 * 332-633. UNVERIFIED-ON-DEVICE.
 *
 * Survey: native-wire integer parsing,
 * the wire twin of step 579's stored
 * numbers. Unsafe: every integer field
 * the JNI side sends is std::to_string
 * (canonical decimal) but the Kotlin
 * parsers read them with toIntOrNull /
 * toLongOrNull, which accept "+5",
 * "007", "-0", and non-ASCII decimal
 * digits — wire no honest native side
 * sent aliasing a count, a timestamp,
 * a pointer, or a result code. Exact
 * or absent now: shared
 * parseNativeIntOrNull /
 * parseNativeLongOrNull across all 55
 * sites in the ten NativeXr* parsers;
 * the empty optional-code field still
 * reads as no code. Safe, left: native
 * float fields (finite/range-checked,
 * steps 552-554; their spelling is the
 * runtime's float, not an integer's),
 * wire/login/user-typed numbers,
 * stored numbers (579). Shell-owned
 * only, no SEAM.
 * Docs: docs/M6-NATIVE-NUMBER-CANONICAL.md.
 */
internal fun nativeNumberCanonicalChecks(
    seed: File,
) {
    // --- 634. M6, native number
    // canonical form, step 580
    // (docs/M6-NATIVE-NUMBER-CANONICAL.md).
    fun wait(
        time: String = "1000",
        period: String = "11111111",
        code: String = "",
    ) = parseNativeFrameWait(
        arrayOf("OK", "1", time, period, "", code),
    )
    check("native wait exact, signed and padded time refused") {
        wait().kind == XrFrameKind.OK &&
            wait().predictedDisplayTimeNs == 1000L &&
            wait(time = "+1000").kind ==
            XrFrameKind.LOADER_MISSING &&
            wait(time = "01000").kind ==
            XrFrameKind.LOADER_MISSING
    }
    // Arabic-Indic digits for 1000.
    check("native wait unicode digits and negative zero refused") {
        wait(time = "١٠٠٠").kind ==
            XrFrameKind.LOADER_MISSING &&
            wait(period = "-0").kind ==
            XrFrameKind.LOADER_MISSING &&
            wait(period = "011111111").kind ==
            XrFrameKind.LOADER_MISSING
    }
    check("native wait optional code exact, alias reads absent") {
        wait(code = "-3").xrResult == -3 &&
            wait(code = "").xrResult == null &&
            wait(code = "+3").xrResult == null &&
            wait(code = "03").xrResult == null &&
            wait(code = "-0").xrResult == null
    }
    fun swapchains(
        count: String = "1",
        width: String = "2064",
        format: String = "44",
    ) = parseNativeSwapchains(
        arrayOf(
            "CREATED", "", "", count,
            width, "2208", format, "3",
        ),
    )
    check("native swapchain exact, padded count refused") {
        swapchains().kind == XrSwapchainKind.CREATED &&
            swapchains().views.single().width == 2064 &&
            swapchains(count = "01").kind ==
            XrSwapchainKind.LOADER_MISSING &&
            swapchains(count = "+1").kind ==
            XrSwapchainKind.LOADER_MISSING
    }
    check("native swapchain padded width and format refused") {
        swapchains(width = "02064").kind ==
            XrSwapchainKind.LOADER_MISSING &&
            swapchains(format = "+44").kind ==
            XrSwapchainKind.LOADER_MISSING &&
            swapchains(format = "044").kind ==
            XrSwapchainKind.LOADER_MISSING
    }
    fun probe(code: String) = parseNativeProbe(
        arrayOf(
            "PRESENT", "Meta", "Quest", "", "1", "", code,
        ),
    )
    check("native probe code exact, alias reads absent") {
        probe("-2147483648").xrResult == Int.MIN_VALUE &&
            probe("").xrResult == null &&
            probe("-02147483648").xrResult == null &&
            probe("٠").xrResult == null &&
            probe("-3").kind == XrLoaderKind.PRESENT
    }
    check("native number extremes exact, overflow refused") {
        wait(time = "9223372036854775807")
            .predictedDisplayTimeNs == Long.MAX_VALUE &&
            wait(time = "9223372036854775808").kind ==
            XrFrameKind.LOADER_MISSING &&
            wait(code = "2147483647").xrResult ==
            Int.MAX_VALUE
    }
    check("native number sources exact or absent") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        val helper = read(base + "NativeWireNumbers.kt")
        val parsers = listOf(
            "NativeXrProbe.kt",
            "NativeXrSession.kt",
            "NativeXrSwapchain.kt",
            "NativeXrCopy.kt",
            "NativeXrFrame.kt",
            "NativeXrQuad.kt",
            "NativeXrSample.kt",
            "NativeXrFace.kt",
            "NativeXrFilamentPlatform.kt",
            "NativeXrFilamentEngine.kt",
        ).map { read(base + it) }
        "fun parseNativeIntOrNull(" in helper &&
            "fun parseNativeLongOrNull(" in helper &&
            parsers.all {
                ".toIntOrNull()" !in it &&
                    ".toLongOrNull()" !in it
            } &&
            parsers.all {
                "parseNativeIntOrNull(" in it ||
                    "parseNativeLongOrNull(" in it
            }
    }
}

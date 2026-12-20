package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.XrSwapchainKind
import app.linkpoint.quest.xr.parseNativeSwapchains
import java.io.File

/**
 * ProbeHarness section 612 (M6 step 558)
 * lives in its own file, like sections
 * 332-611. UNVERIFIED-ON-DEVICE.
 *
 * The swapchain view count was matched
 * against the field count in Int
 * arithmetic: 4 + 4 * viewCount wraps,
 * so a count of 2^30 made the expected
 * size 4 again and a 4-field array
 * passed as a billion views — straight
 * into an ArrayList sized by that count
 * and per-view reads past the array,
 * crashing a parser that promises
 * never to throw. The match is Long
 * arithmetic now; ordinary counts pass
 * bit-for-bit and overflowing ones
 * refuse on the existing malformed
 * path.
 * Docs: docs/M6-NATIVE-SWAPCHAIN-COUNT.md.
 */
internal fun nativeSwapchainCountChecks(
    seed: File,
) {
    // --- 612. M6, native swapchain view
    // count, step 558
    // (docs/M6-NATIVE-SWAPCHAIN-COUNT.md).
    fun refused(raw: Array<String>): Boolean {
        val facts = parseNativeSwapchains(raw)
        return facts.kind ==
            XrSwapchainKind.LOADER_MISSING &&
            facts.views.isEmpty() &&
            facts.xrResult == null &&
            facts.reason.contains("view count")
    }
    check("ordinary two views parse bit-for-bit") {
        val facts = parseNativeSwapchains(
            arrayOf(
                "CREATED", "", "", "2",
                "2064", "2208", "43", "3",
                "2064", "2208", "50", "2",
            ),
        )
        facts.kind == XrSwapchainKind.CREATED &&
            facts.reason == "" &&
            facts.xrResult == null &&
            facts.views.size == 2 &&
            facts.views[0].width == 2064 &&
            facts.views[0].height == 2208 &&
            facts.views[0].format == 43L &&
            facts.views[0].imageCount == 3 &&
            facts.views[1].format == 50L &&
            facts.views[1].imageCount == 2
    }
    check("wrapping count 2^30 refuses, no crash") {
        refused(
            arrayOf("CREATED", "", "", "1073741824"),
        )
    }
    check("wrapping count 2^30+1 refuses") {
        refused(
            arrayOf(
                "CREATED", "", "", "1073741825",
                "2064", "2208", "43", "3",
            ),
        )
    }
    check("Int.MAX_VALUE count refuses") {
        refused(
            arrayOf(
                "CREATED", "", "",
                Int.MAX_VALUE.toString(),
            ),
        )
    }
    check("zero and one view boundaries exact") {
        val zero = parseNativeSwapchains(
            arrayOf("CREATED", "", "", "0"),
        )
        val one = parseNativeSwapchains(
            arrayOf(
                "CREATED", "", "", "1",
                "1024", "1024", "43", "1",
            ),
        )
        zero.kind == XrSwapchainKind.CREATED &&
            zero.views.isEmpty() &&
            one.kind == XrSwapchainKind.CREATED &&
            one.views.size == 1 &&
            one.views[0].width == 1024
    }
    check("negative and unparsable counts refuse") {
        refused(arrayOf("CREATED", "", "", "-1")) &&
            refused(arrayOf("CREATED", "", "", "two")) &&
            refused(arrayOf("CREATED", "", "", ""))
    }
    check("ordinary size mismatch still refuses") {
        refused(
            arrayOf(
                "CREATED", "", "", "2",
                "2064", "2208", "43", "3",
            ),
        ) && refused(
            arrayOf(
                "CREATED", "", "", "1",
                "2064", "2208", "43", "3",
                "2064", "2208", "50", "2",
            ),
        )
    }
    check("non-CREATED facts unchanged") {
        val facts = parseNativeSwapchains(
            arrayOf("ERROR", "session lost", "-2", "0"),
        )
        facts.kind == XrSwapchainKind.ERROR &&
            facts.reason == "session lost" &&
            facts.xrResult == -2 &&
            facts.views.isEmpty()
    }
}

package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 857 (M6 step 803)
 * lives in its own file, like sections
 * 332-856. UNVERIFIED-ON-DEVICE.
 *
 * Survey: nested-scroll session. A
 * fresh WebView has no nested-scroll
 * parent and no state is ever restored
 * here, but stopNestedScroll was unset
 * anywhere in the media source (0 hits
 * in app/src, tools and docs), so
 * nothing refused a preset
 * nested-scroll session the wearer
 * never chose; nested scrolling is
 * already pinned disabled (616) and
 * the jump drawables pin (802) did not
 * cover it. lockDownStopNestedScroll
 * stops it before any page loads on
 * the standing WebView path and the
 * new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-STOP-NESTED-SCROLL.md.
 */
internal fun mediaWebViewStopNestedScrollChecks(
    seed: File,
) {
    // --- 857. M6, media WebView stop
    // nested scroll lockdown, step 803
    // (docs/M6-MEDIA-WEBVIEW-STOP-NESTED-SCROLL.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview stop nested scroll pinned") {
        count("stopNestedScroll()") == 1 &&
            count("stopNestedScroll(") == 1
    }
    check("media webview stop nested scroll helper once") {
        count(
            "private fun lockDownStopNestedScroll(",
        ) == 1 &&
            count("lockDownStopNestedScroll(") == 3
    }
    check("media webview stop nested scroll both paths") {
        count(
            "lockDownStopNestedScroll(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownStopNestedScroll(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview stop nested scroll before script") {
        val lock = src.indexOf(
            "lockDownStopNestedScroll(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview stop nested scroll transport pinned") {
        count(
            "lockDownJumpDrawables(transport)\n" +
                "                // M6 step 803:",
        ) == 1
    }
    check("media webview stop nested scroll after jump drawables") {
        count(
            "lockDownJumpDrawables(webView)\n" +
                "        // M6 step 803:",
        ) == 1 &&
            count(
                "lockDownJumpDrawables(transport)\n" +
                    "                // M6 step 803:",
            ) == 1
    }
    check("media webview stop nested scroll prior pins stand") {
        count("lockDownJumpDrawables(") == 3 &&
            count("lockDownInvalidateOutline(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview stop nested scroll no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

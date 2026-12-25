package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 861 (M6 step 807)
 * lives in its own file, like sections
 * 332-860. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset layout state. A
 * fresh WebView has no layout request
 * need and no state is ever restored
 * here, but requestLayout was
 * unset anywhere in the media source
 * (0 hits in app/src, tools, docs),
 * so nothing refused a preset
 * layout state the wearer never
 * chose; the force layout pin
 * (806) did not cover it.
 * lockDownRequestLayout
 * requests it before any page loads
 * on the standing WebView path and
 * the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-REQUEST-LAYOUT.md.
 */
internal fun mediaWebViewRequestLayoutChecks(
    seed: File,
) {
    // --- 861. M6, media WebView request
    // layout lockdown, step 807
    // (docs/M6-MEDIA-WEBVIEW-REQUEST-LAYOUT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview request layout pinned") {
        count("requestLayout()") == 1 &&
            count("requestLayout(") == 1
    }
    check("media webview request layout helper once") {
        count(
            "private fun lockDownRequestLayout(",
        ) == 1 &&
            count("lockDownRequestLayout(") == 3
    }
    check("media webview request layout both paths") {
        count(
            "lockDownRequestLayout(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownRequestLayout(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview request layout before script") {
        val lock = src.indexOf(
            "lockDownRequestLayout(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview request layout transport pinned") {
        count(
            "lockDownForceLayout(transport)\n" +
                "                // M6 step 807:",
        ) == 1
    }
    check("media webview request layout after force layout") {
        count(
            "lockDownForceLayout(webView)\n" +
                "        // M6 step 807:",
        ) == 1 &&
            count(
                "lockDownForceLayout(transport)\n" +
                    "                // M6 step 807:",
            ) == 1
    }
    check("media webview request layout prior pins stand") {
        count("lockDownForceLayout(") == 3 &&
            count("lockDownRefreshDrawableState(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview request layout no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

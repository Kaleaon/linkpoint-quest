package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 862 (M6 step 808)
 * lives in its own file, like sections
 * 332-861. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset redraw state. A
 * fresh WebView has no posted redraw
 * need and no state is ever restored
 * here, but postInvalidate was
 * unset anywhere in the media source
 * (0 hits in app/src, tools, docs),
 * so nothing refused a preset
 * redraw state the wearer never
 * chose; the request layout pin
 * (807) did not cover it.
 * lockDownPostInvalidate
 * posts it before any page loads
 * on the standing WebView path and
 * the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-POST-INVALIDATE.md.
 */
internal fun mediaWebViewPostInvalidateChecks(
    seed: File,
) {
    // --- 862. M6, media WebView post
    // invalidate lockdown, step 808
    // (docs/M6-MEDIA-WEBVIEW-POST-INVALIDATE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview post invalidate pinned") {
        count("postInvalidate()") == 1 &&
            count("postInvalidate(") == 1
    }
    check("media webview post invalidate helper once") {
        count(
            "private fun lockDownPostInvalidate(",
        ) == 1 &&
            count("lockDownPostInvalidate(") == 3
    }
    check("media webview post invalidate both paths") {
        count(
            "lockDownPostInvalidate(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownPostInvalidate(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview post invalidate before script") {
        val lock = src.indexOf(
            "lockDownPostInvalidate(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview post invalidate transport pinned") {
        count(
            "lockDownRequestLayout(transport)\n" +
                "                // M6 step 808:",
        ) == 1
    }
    check("media webview post invalidate after request layout") {
        count(
            "lockDownRequestLayout(webView)\n" +
                "        // M6 step 808:",
        ) == 1 &&
            count(
                "lockDownRequestLayout(transport)\n" +
                    "                // M6 step 808:",
            ) == 1
    }
    check("media webview post invalidate prior pins stand") {
        count("lockDownRequestLayout(") == 3 &&
            count("lockDownForceLayout(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview post invalidate no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

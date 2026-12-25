package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 863 (M6 step 809)
 * lives in its own file, like sections
 * 332-862. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset redraw state. A
 * fresh WebView has no immediate
 * redraw need and no state is ever
 * restored here, but invalidate was
 * unset anywhere in the media source
 * (0 hits for the exact call in
 * app/src, tools, docs), so nothing
 * refused a preset redraw state the
 * wearer never chose; the post
 * invalidate pin (808) only posts a
 * redraw and did not cover the
 * immediate form. lockDownInvalidate
 * invalidates before any page loads
 * on the standing WebView path and
 * the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-INVALIDATE.md.
 */
internal fun mediaWebViewInvalidateChecks(
    seed: File,
) {
    // --- 863. M6, media WebView
    // invalidate lockdown, step 809
    // (docs/M6-MEDIA-WEBVIEW-INVALIDATE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview invalidate pinned") {
        count(".invalidate()") == 1 &&
            count("invalidate(") == 1
    }
    check("media webview invalidate helper once") {
        count(
            "private fun lockDownInvalidate(",
        ) == 1 &&
            count("lockDownInvalidate(") == 3
    }
    check("media webview invalidate both paths") {
        count(
            "lockDownInvalidate(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownInvalidate(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview invalidate before script") {
        val lock = src.indexOf(
            "lockDownInvalidate(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview invalidate transport pinned") {
        count(
            "lockDownPostInvalidate(transport)\n" +
                "                // M6 step 809:",
        ) == 1
    }
    check("media webview invalidate after post invalidate") {
        count(
            "lockDownPostInvalidate(webView)\n" +
                "        // M6 step 809:",
        ) == 1 &&
            count(
                "lockDownPostInvalidate(transport)\n" +
                    "                // M6 step 809:",
            ) == 1
    }
    check("media webview invalidate prior pins stand") {
        count("lockDownPostInvalidate(") == 3 &&
            count("lockDownRequestLayout(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview invalidate no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

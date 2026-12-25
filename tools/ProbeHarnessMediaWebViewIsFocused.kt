package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 890 (M6 step 836)
 * lives in its own file, like sections
 * 332-889. UNVERIFIED-ON-DEVICE.
 *
 * Survey: focused-state check. A
 * fresh offscreen WebView holds no
 * focus and no state is ever
 * restored here, but the focused-
 * state check was unset anywhere in
 * the media source (0 hits for
 * .isFocused()), so nothing asked
 * the fresh view itself before a
 * page could claim focused state;
 * the focus pin (835) asked about
 * the view or a descendant only.
 * lockDownIsFocused runs the check
 * before any page loads on the
 * standing WebView path and the
 * new-window transport path,
 * discarding the result (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-IS-FOCUSED.md.
 */
internal fun mediaWebViewIsFocusedChecks(
    seed: File,
) {
    // --- 890. M6, media WebView is
    // focused lockdown, step 836
    // (docs/M6-MEDIA-WEBVIEW-IS-FOCUSED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview focused pinned") {
        count(".isFocused()") == 1 &&
            count("isFocused(") == 1 &&
            count("isFocused()") == 1
    }
    check("media webview focused helper once") {
        count(
            "private fun lockDownIsFocused(",
        ) == 1 &&
            count("lockDownIsFocused(") == 3
    }
    check("media webview focused both paths") {
        count(
            "lockDownIsFocused(webView)\n" +
                "        // M6 step 837:",
        ) == 1 &&
            count(
                "lockDownIsFocused(transport)\n" +
                    "                // M6 step 837:",
            ) == 1
    }
    check("media webview focused before script") {
        val lock = src.indexOf(
            "lockDownIsFocused(webView)\n" +
                "        // M6 step 837:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview focused transport pinned") {
        count(
            "lockDownHasFocus(transport)\n" +
                "                // M6 step 836:",
        ) == 1
    }
    check("media webview focused after focus") {
        count(
            "lockDownHasFocus(webView)\n" +
                "        // M6 step 836:",
        ) == 1 &&
            count(
                "lockDownHasFocus(transport)\n" +
                    "                // M6 step 836:",
            ) == 1
    }
    check("media webview focused prior pins stand") {
        count("lockDownHasFocus(") == 3 &&
            count("lockDownIsOpaque(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview focused no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

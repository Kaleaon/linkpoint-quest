package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 886 (M6 step 832)
 * lives in its own file, like sections
 * 332-885. UNVERIFIED-ON-DEVICE.
 *
 * Survey: laid-out-state check. A
 * fresh offscreen WebView has never
 * been laid out and no state is ever
 * restored here, but the laid-out-
 * state check was unset anywhere in
 * the media source (0 hits), so
 * nothing asked the fresh view before
 * a page could claim laid-out state;
 * the attachment pin (831) covers
 * attachment only. lockDownIsLaidOut
 * runs the check before any page
 * loads on the standing WebView path
 * and the new-window transport path,
 * discarding the result (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-IS-LAID-OUT.md.
 */
internal fun mediaWebViewIsLaidOutChecks(
    seed: File,
) {
    // --- 886. M6, media WebView is
    // laid out lockdown, step 832
    // (docs/M6-MEDIA-WEBVIEW-IS-LAID-OUT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview laid out pinned") {
        count(".isLaidOut()") == 1 &&
            count("isLaidOut(") == 1 &&
            count("isLaidOut()") == 1
    }
    check("media webview laid out helper once") {
        count(
            "private fun lockDownIsLaidOut(",
        ) == 1 &&
            count("lockDownIsLaidOut(") == 3
    }
    check("media webview laid out both paths") {
        count(
            "lockDownIsLaidOut(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownIsLaidOut(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview laid out before script") {
        val lock = src.indexOf(
            "lockDownIsLaidOut(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview laid out transport pinned") {
        count(
            "lockDownIsAttachedToWindow(transport)\n" +
                "                // M6 step 832:",
        ) == 1
    }
    check("media webview laid out after attached") {
        count(
            "lockDownIsAttachedToWindow(webView)\n" +
                "        // M6 step 832:",
        ) == 1 &&
            count(
                "lockDownIsAttachedToWindow(transport)\n" +
                    "                // M6 step 832:",
            ) == 1
    }
    check("media webview laid out prior pins stand") {
        count("lockDownIsAttachedToWindow(") == 3 &&
            count("lockDownOnCheckIsTextEditor(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview laid out no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

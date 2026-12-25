package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 888 (M6 step 834)
 * lives in its own file, like sections
 * 332-887. UNVERIFIED-ON-DEVICE.
 *
 * Survey: opaque-state check. A
 * fresh offscreen WebView has drawn
 * nothing and no state is ever
 * restored here, but the opaque-
 * state check was unset anywhere in
 * the media source (0 hits), so
 * nothing asked the fresh view before
 * a page could claim opaque state;
 * the dirty pin (833) covers
 * dirty only. lockDownIsOpaque
 * runs the check before any page
 * loads on the standing WebView path
 * and the new-window transport path,
 * discarding the result (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-IS-OPAQUE.md.
 */
internal fun mediaWebViewIsOpaqueChecks(
    seed: File,
) {
    // --- 888. M6, media WebView is
    // opaque lockdown, step 834
    // (docs/M6-MEDIA-WEBVIEW-IS-OPAQUE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview opaque pinned") {
        count(".isOpaque()") == 1 &&
            count("isOpaque(") == 1 &&
            count("isOpaque()") == 1
    }
    check("media webview opaque helper once") {
        count(
            "private fun lockDownIsOpaque(",
        ) == 1 &&
            count("lockDownIsOpaque(") == 3
    }
    check("media webview opaque both paths") {
        count(
            "lockDownIsOpaque(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownIsOpaque(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview opaque before script") {
        val lock = src.indexOf(
            "lockDownIsOpaque(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview opaque transport pinned") {
        count(
            "lockDownIsDirty(transport)\n" +
                "                // M6 step 834:",
        ) == 1
    }
    check("media webview opaque after dirty") {
        count(
            "lockDownIsDirty(webView)\n" +
                "        // M6 step 834:",
        ) == 1 &&
            count(
                "lockDownIsDirty(transport)\n" +
                    "                // M6 step 834:",
            ) == 1
    }
    check("media webview opaque prior pins stand") {
        count("lockDownIsDirty(") == 3 &&
            count("lockDownIsLaidOut(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview opaque no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

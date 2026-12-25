package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 887 (M6 step 833)
 * lives in its own file, like sections
 * 332-886. UNVERIFIED-ON-DEVICE.
 *
 * Survey: dirty-state check. A
 * fresh offscreen WebView has drawn
 * nothing and no state is ever
 * restored here, but the dirty-
 * state check was unset anywhere in
 * the media source (0 hits), so
 * nothing asked the fresh view before
 * a page could claim dirty state;
 * the laid-out pin (832) covers
 * laid-out only. lockDownIsDirty
 * runs the check before any page
 * loads on the standing WebView path
 * and the new-window transport path,
 * discarding the result (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-IS-DIRTY.md.
 */
internal fun mediaWebViewIsDirtyChecks(
    seed: File,
) {
    // --- 887. M6, media WebView is
    // dirty lockdown, step 833
    // (docs/M6-MEDIA-WEBVIEW-IS-DIRTY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview dirty pinned") {
        count(".isDirty()") == 1 &&
            count("isDirty(") == 1 &&
            count("isDirty()") == 1
    }
    check("media webview dirty helper once") {
        count(
            "private fun lockDownIsDirty(",
        ) == 1 &&
            count("lockDownIsDirty(") == 3
    }
    check("media webview dirty both paths") {
        count(
            "lockDownIsDirty(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownIsDirty(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview dirty before script") {
        val lock = src.indexOf(
            "lockDownIsDirty(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview dirty transport pinned") {
        count(
            "lockDownIsLaidOut(transport)\n" +
                "                // M6 step 833:",
        ) == 1
    }
    check("media webview dirty after laid out") {
        count(
            "lockDownIsLaidOut(webView)\n" +
                "        // M6 step 833:",
        ) == 1 &&
            count(
                "lockDownIsLaidOut(transport)\n" +
                    "                // M6 step 833:",
            ) == 1
    }
    check("media webview dirty prior pins stand") {
        count("lockDownIsLaidOut(") == 3 &&
            count("lockDownIsAttachedToWindow(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview dirty no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

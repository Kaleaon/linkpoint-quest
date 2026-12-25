package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 849 (M6 step 795)
 * lives in its own file, like sections
 * 332-848. UNVERIFIED-ON-DEVICE.
 *
 * Survey: pending long-press. A
 * fresh WebView has no long-press
 * pending and no state is ever
 * restored here, but
 * cancelLongPress was unset
 * anywhere in the media source
 * (0 hits in app/src, tools,
 * docs), so nothing refused a
 * preset pending long-press the
 * wearer never chose; the
 * long-press pin (598) refuses
 * the gesture itself and the
 * clear matches pin (794) did
 * not cover a pending callback.
 * lockDownCancelLongPress
 * cancels it before any page
 * loads on the standing WebView
 * path and the new-window
 * transport path (idempotent).
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-CANCEL-LONG-PRESS.md.
 */
internal fun mediaWebViewCancelLongPressChecks(
    seed: File,
) {
    // --- 849. M6, media WebView cancel
    // long-press lockdown, step 795
    // (docs/M6-MEDIA-WEBVIEW-CANCEL-LONG-PRESS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview cancel long press pinned") {
        count("cancelLongPress()") == 1 &&
            count("cancelLongPress(") == 1
    }
    check("media webview cancel long press helper once") {
        count(
            "private fun lockDownCancelLongPress(",
        ) == 1 &&
            count("lockDownCancelLongPress(") == 3
    }
    check("media webview cancel long press both paths") {
        count(
            "lockDownCancelLongPress(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownCancelLongPress(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview cancel long press before script") {
        val lock = src.indexOf(
            "lockDownCancelLongPress(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview cancel long press transport pinned") {
        count(
            "lockDownClearMatches(transport)\n" +
                "                // M6 step 795:",
        ) == 1
    }
    check("media webview cancel long press after clear matches") {
        count(
            "lockDownClearMatches(webView)\n" +
                "        // M6 step 795:",
        ) == 1 &&
            count(
                "lockDownClearMatches(transport)\n" +
                    "                // M6 step 795:",
            ) == 1
    }
    check("media webview cancel long press prior pins stand") {
        count("lockDownClearMatches(") == 3 &&
            count("lockDownLongPress(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview cancel long press gesture still refused") {
        count("webView.isLongClickable = false") == 1 &&
            count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

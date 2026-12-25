package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 846 (M6 step 792)
 * lives in its own file, like sections
 * 332-845. UNVERIFIED-ON-DEVICE.
 *
 * Survey: current view content.
 * A fresh WebView has drawn nothing
 * and no state is ever restored
 * here, but clearView was unset
 * anywhere in the media source
 * (0 exact hits), so nothing
 * refused preset rendered content
 * the wearer never chose; the
 * history pin (791) did not cover
 * it. lockDownClearView clears it
 * before any page loads on the
 * standing WebView path and the
 * new-window transport path
 * (idempotent); content drawn by
 * later page loads stands.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-CLEAR-VIEW.md.
 */
internal fun mediaWebViewClearViewChecks(
    seed: File,
) {
    // --- 846. M6, media WebView clear
    // view lockdown, step 792
    // (docs/M6-MEDIA-WEBVIEW-CLEAR-VIEW.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview clear view pinned") {
        count("clearView()") == 1 &&
            count("clearView(") == 1
    }
    check("media webview clear view helper once") {
        count(
            "private fun lockDownClearView(",
        ) == 1 &&
            count("lockDownClearView(") == 3
    }
    check("media webview clear view both paths") {
        count(
            "lockDownClearView(webView)\n" +
                "        // M6 step 793:",
        ) == 1 &&
            count(
                "lockDownClearView(transport)\n" +
                    "                // M6 step 793:",
            ) == 1
    }
    check("media webview clear view before script") {
        val lock = src.indexOf(
            "lockDownClearView(webView)\n" +
                "        // M6 step 793:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview clear view transport pinned") {
        count(
            "lockDownHistory(transport)\n" +
                "                // M6 step 792:",
        ) == 1
    }
    check("media webview clear view after history") {
        count(
            "lockDownHistory(webView)\n" +
                "        // M6 step 792:",
        ) == 1 &&
            count(
                "lockDownHistory(transport)\n" +
                    "                // M6 step 792:",
            ) == 1
    }
    check("media webview clear view prior pins stand") {
        count("lockDownHistory(") == 3 &&
            count("lockDownStoredCache(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview clear view content stands") {
        count("decoder.webView.goBack()") == 1 &&
            count("decoder.webView.goForward()") == 1 &&
            count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

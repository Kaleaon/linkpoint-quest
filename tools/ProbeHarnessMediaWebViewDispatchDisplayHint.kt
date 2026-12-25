package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 870 (M6 step 816)
 * lives in its own file, like sections
 * 332-869. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset hidden-hint state. A
 * fresh WebView is visible and no state
 * is ever restored here, but
 * dispatchDisplayHint was unset anywhere
 * in the media source (0 hits in
 * app/src, tools, docs), so nothing
 * refused a preset hidden-hint state
 * the wearer never chose; the compute
 * scroll pin (815) only covers scroll
 * computation, not the display hint.
 * lockDownDispatchDisplayHint dispatches
 * View.VISIBLE before any page loads on
 * the standing WebView path and the
 * new-window transport path
 * (idempotent). Shell-owned, no
 * SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-DISPATCH-DISPLAY-HINT.md.
 */
internal fun mediaWebViewDispatchDisplayHintChecks(
    seed: File,
) {
    // --- 870. M6, media WebView
    // dispatch display hint lockdown,
    // step 816
    // (docs/M6-MEDIA-WEBVIEW-DISPATCH-DISPLAY-HINT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview dispatch display hint pinned") {
        count(".dispatchDisplayHint(") == 1 &&
            count("dispatchDisplayHint(") == 1
    }
    check("media webview dispatch display hint helper once") {
        count(
            "private fun lockDownDispatchDisplayHint(",
        ) == 1 &&
            count("lockDownDispatchDisplayHint(") == 3
    }
    check("media webview dispatch display hint both paths") {
        count(
            "lockDownDispatchDisplayHint(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownDispatchDisplayHint(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview dispatch display hint before script") {
        val lock = src.indexOf(
            "lockDownDispatchDisplayHint(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview dispatch display hint transport pinned") {
        count(
            "lockDownComputeScroll(transport)\n" +
                "                // M6 step 816:",
        ) == 1
    }
    check("media webview dispatch display hint after compute scroll") {
        count(
            "lockDownComputeScroll(webView)\n" +
                "        // M6 step 816:",
        ) == 1 &&
            count(
                "lockDownComputeScroll(transport)\n" +
                    "                // M6 step 816:",
            ) == 1
    }
    check("media webview dispatch display hint prior pins stand") {
        count("lockDownComputeScroll(") == 3 &&
            count("lockDownPostInvalidateDelayed(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview dispatch display hint no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

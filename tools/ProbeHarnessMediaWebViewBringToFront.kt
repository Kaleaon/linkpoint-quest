package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 865 (M6 step 811)
 * lives in its own file, like sections
 * 332-864. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset z-order state. A
 * fresh WebView has no parent and
 * no sibling order and no state is
 * ever restored here, but
 * bringToFront was unset anywhere
 * in the media source (0 hits in
 * app/src, tools, docs), so nothing
 * refused a preset z-order state
 * the wearer never chose; the
 * request apply insets pin (810)
 * only requests insets application
 * and did not cover z-order.
 * lockDownBringToFront brings it
 * to front before any page loads
 * on the standing WebView path and
 * the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-BRING-TO-FRONT.md.
 */
internal fun mediaWebViewBringToFrontChecks(
    seed: File,
) {
    // --- 865. M6, media WebView
    // bring to front lockdown,
    // step 811
    // (docs/M6-MEDIA-WEBVIEW-BRING-TO-FRONT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview bring to front pinned") {
        count(".bringToFront()") == 1 &&
            count("bringToFront(") == 1
    }
    check("media webview bring to front helper once") {
        count(
            "private fun lockDownBringToFront(",
        ) == 1 &&
            count("lockDownBringToFront(") == 3
    }
    check("media webview bring to front both paths") {
        count(
            "lockDownBringToFront(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownBringToFront(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview bring to front before script") {
        val lock = src.indexOf(
            "lockDownBringToFront(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview bring to front transport pinned") {
        count(
            "lockDownRequestApplyInsets(transport)\n" +
                "                // M6 step 811:",
        ) == 1
    }
    check("media webview bring to front after request apply insets") {
        count(
            "lockDownRequestApplyInsets(webView)\n" +
                "        // M6 step 811:",
        ) == 1 &&
            count(
                "lockDownRequestApplyInsets(transport)\n" +
                    "                // M6 step 811:",
            ) == 1
    }
    check("media webview bring to front prior pins stand") {
        count("lockDownRequestApplyInsets(") == 3 &&
            count("lockDownInvalidate(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview bring to front no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

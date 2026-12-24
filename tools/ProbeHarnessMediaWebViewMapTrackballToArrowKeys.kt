package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 800 (M6 step 746)
 * lives in its own file, like sections
 * 332-799. UNVERIFIED-ON-DEVICE.
 *
 * Survey: trackball-to-arrow-key
 * mapping. It was unset anywhere in
 * the media source, so the platform
 * default (on) rewrote trackball
 * motion into arrow keys the wearer
 * never chose; the transient-state
 * pin (745) and the activated pin
 * (744) did not cover it.
 * lockDownMapTrackballToArrowKeys pins
 * it off on the standing WebView and
 * the new-window transport.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-MAP-TRACKBALL-TO-ARROW-KEYS.md.
 */
internal fun mediaWebViewMapTrackballToArrowKeysChecks(seed: File) {
    // --- 800. M6, media WebView
    // trackball-to-arrow-key lockdown,
    // step 746
    // (docs/M6-MEDIA-WEBVIEW-MAP-TRACKBALL-TO-ARROW-KEYS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview trackball mapping pinned") {
        count("setMapTrackballToArrowKeys") == 1 &&
            count("webView.setMapTrackballToArrowKeys(false)") == 1
    }
    check("media webview trackball mapping helper once") {
        count(
            "private fun lockDownMapTrackballToArrowKeys(",
        ) == 1 &&
            count("lockDownMapTrackballToArrowKeys") == 3
    }
    check("media webview trackball mapping both webviews") {
        count("lockDownMapTrackballToArrowKeys(webView)") == 1 &&
            count("lockDownMapTrackballToArrowKeys(transport)") == 1
    }
    check("media webview trackball mapping before script") {
        val lock = src.indexOf(
            "lockDownMapTrackballToArrowKeys(webView)\n" +
                "        // M6 step 747:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview trackball mapping transport pinned") {
        count(
            "lockDownMapTrackballToArrowKeys(transport)\n" +
                "                // M6 step 747:",
        ) == 1
    }
    check("media webview trackball mapping after transient") {
        count(
            "lockDownHasTransientState(webView)\n" +
                "        // M6 step 746:",
        ) == 1 &&
            count(
                "lockDownHasTransientState(transport)\n" +
                    "                // M6 step 746:",
            ) == 1
    }
    check("media webview trackball mapping prior pins stand") {
        count("lockDownHasTransientState(webView)") == 1 &&
            count("lockDownActivated(webView)") == 1 &&
            count("lockDownHovered(webView)") == 1 &&
            count("lockDownPressed(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview trackball mapping script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

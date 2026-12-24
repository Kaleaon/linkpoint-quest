package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 801 (M6 step 747)
 * lives in its own file, like sections
 * 332-800. UNVERIFIED-ON-DEVICE.
 *
 * Survey: render effect. It was unset
 * anywhere in the media source, so
 * nothing refused a container render
 * effect the wearer never chose; the
 * trackball pin (746) and the
 * transient-state pin (745) did not
 * cover it. lockDownRenderEffect pins
 * it to none (the platform default) on
 * the standing WebView and the
 * new-window transport.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-RENDER-EFFECT.md.
 */
internal fun mediaWebViewRenderEffectChecks(seed: File) {
    // --- 801. M6, media WebView
    // render-effect lockdown,
    // step 747
    // (docs/M6-MEDIA-WEBVIEW-RENDER-EFFECT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview render effect pinned") {
        count("setRenderEffect") == 1 &&
            count("webView.setRenderEffect(null)") == 1
    }
    check("media webview render effect helper once") {
        count(
            "private fun lockDownRenderEffect(",
        ) == 1 &&
            count("lockDownRenderEffect") == 3
    }
    check("media webview render effect both webviews") {
        count("lockDownRenderEffect(webView)") == 1 &&
            count("lockDownRenderEffect(transport)") == 1
    }
    check("media webview render effect before script") {
        val lock = src.indexOf(
            "lockDownRenderEffect(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview render effect transport pinned") {
        count(
            "lockDownRenderEffect(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview render effect after trackball") {
        count(
            "lockDownMapTrackballToArrowKeys(webView)\n" +
                "        // M6 step 747:",
        ) == 1 &&
            count(
                "lockDownMapTrackballToArrowKeys(transport)\n" +
                    "                // M6 step 747:",
            ) == 1
    }
    check("media webview render effect prior pins stand") {
        count("lockDownMapTrackballToArrowKeys(webView)") == 1 &&
            count("lockDownHasTransientState(webView)") == 1 &&
            count("lockDownActivated(webView)") == 1 &&
            count("lockDownHovered(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview render effect script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

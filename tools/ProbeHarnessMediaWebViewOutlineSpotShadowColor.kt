package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 740 (M6 step 686)
 * lives in its own file, like sections
 * 332-739. UNVERIFIED-ON-DEVICE.
 *
 * Survey: outline spot shadow color.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:outlineSpotShadowColor
 * could tint the container's spot
 * shadow the wearer never chose; the
 * ambient pin (685) did not cover it.
 * lockDownOutlineSpotShadowColor pins
 * it to black, the platform default,
 * on the standing WebView and the
 * new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-OUTLINE-SPOT-SHADOW-COLOR.md.
 */
internal fun mediaWebViewOutlineSpotShadowColorChecks(seed: File) {
    // --- 740. M6, media WebView outline
    // spot shadow color lockdown,
    // step 686
    // (docs/M6-MEDIA-WEBVIEW-OUTLINE-SPOT-SHADOW-COLOR.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview outline spot shadow color pinned") {
        count(
            "webView.outlineSpotShadowColor =\n" +
                "            android.graphics.Color.BLACK",
        ) == 1
    }
    check("media webview outline spot shadow color helper once") {
        count("private fun lockDownOutlineSpotShadowColor(") == 1 &&
            count("lockDownOutlineSpotShadowColor") == 3
    }
    check("media webview outline spot shadow color both webviews") {
        count("lockDownOutlineSpotShadowColor(webView)") == 1 &&
            count("lockDownOutlineSpotShadowColor(transport)") == 1
    }
    check("media webview outline spot shadow color before script") {
        val lock = src.indexOf(
            "lockDownOutlineSpotShadowColor(webView)\n" +
                "        // M6 step 687:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview outline spot shadow color transport pinned") {
        count(
            "lockDownOutlineSpotShadowColor(transport)\n" +
                "                // M6 step 687:",
        ) == 1
    }
    check("media webview outline spot shadow color after outline ambient shadow color") {
        count(
            "lockDownOutlineAmbientShadowColor(webView)\n" +
                "        // M6 step 686:",
        ) == 1 &&
            count(
                "lockDownOutlineAmbientShadowColor(transport)\n" +
                    "                // M6 step 686:",
            ) == 1
    }
    check("media webview outline spot shadow color prior pins stand") {
        count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownForegroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintMode(webView)") == 1 &&
            count("lockDownForegroundTintMode(webView)") == 1 &&
            count("lockDownOutlineAmbientShadowColor(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview outline spot shadow color script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

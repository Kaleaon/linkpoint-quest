package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 683 (M6 step 629)
 * lives in its own file, like sections
 * 332-682. UNVERIFIED-ON-DEVICE.
 *
 * Survey: keep-screen-on, the power path
 * step 628 left. Outline clipping is
 * refused, but keepScreenOn is separate:
 * a theme or platform style that enables
 * it would hold the headset display awake
 * for as long as a media face exists,
 * even with the wearer idle or looking
 * away — a prim face's page has no claim
 * on the display's power state; the
 * viewer and the headset own that.
 * lockDownKeepScreenOn now refuses it on
 * the standing WebView and the new-window
 * transport; taps, drag-scroll and typing
 * work as before. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-KEEP-SCREEN-ON.md.
 */
internal fun mediaWebViewKeepScreenOnChecks(seed: File) {
    // --- 683. M6, media WebView
    // keep-screen-on lockdown, step 629
    // (docs/M6-MEDIA-WEBVIEW-KEEP-SCREEN-ON.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview keep screen on refused") {
        count("webView.keepScreenOn = false") == 1
    }
    check("media webview keep screen on helper once") {
        count("private fun lockDownKeepScreenOn(") == 1 &&
            count(".keepScreenOn") == 1
    }
    check("media webview keep screen on both webviews") {
        count("lockDownKeepScreenOn(webView)") == 1 &&
            count("lockDownKeepScreenOn(transport)") == 1
    }
    check("media webview keep screen on before script") {
        val lock = src.indexOf(
            "lockDownKeepScreenOn(webView)\n" +
                "        // M6 step 630:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview keep screen on transport pinned") {
        count(
            "lockDownKeepScreenOn(transport)\n" +
                "                // M6 step 630:",
        ) == 1
    }
    check("media webview keep screen on after outline clip") {
        count(
            "lockDownOutlineClip(webView)\n" +
                "        // M6 step 629:",
        ) == 1 &&
            count(
                "lockDownOutlineClip(transport)\n" +
                    "                // M6 step 629:",
            ) == 1
    }
    check("media webview keep screen on prior pins stand") {
        count("lockDownOutlineClip(webView)") == 1 &&
            count("lockDownOutlineClip(transport)") == 1 &&
            count("lockDownBackground(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview keep screen on script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

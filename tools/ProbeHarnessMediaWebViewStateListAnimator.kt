package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 694 (M6 step 640)
 * lives in its own file, like sections
 * 332-693. UNVERIFIED-ON-DEVICE.
 *
 * Survey: state-list animator. A theme
 * or platform style setting one would
 * animate the view on pressed/focused
 * state — the usual animator raises
 * elevation and translation, so a laser
 * tap would shift and shadow the prim
 * face in its captured texture.
 * lockDownStateListAnimator pins
 * stateListAnimator=null on the standing
 * WebView and the new-window transport;
 * taps, drag-scroll and typing work as
 * before. Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-STATE-LIST-ANIMATOR.md.
 */
internal fun mediaWebViewStateListAnimatorChecks(seed: File) {
    // --- 694. M6, media WebView
    // state-list animator lockdown,
    // step 640
    // (docs/M6-MEDIA-WEBVIEW-STATE-LIST-ANIMATOR.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview state animator pinned") {
        count("webView.stateListAnimator = null") == 1
    }
    check("media webview state animator helper once") {
        count("private fun lockDownStateListAnimator(") == 1 &&
            count("lockDownStateListAnimator") == 3
    }
    check("media webview state animator both webviews") {
        count("lockDownStateListAnimator(webView)") == 1 &&
            count("lockDownStateListAnimator(transport)") == 1
    }
    check("media webview state animator before script") {
        val lock = src.indexOf(
            "lockDownStateListAnimator(webView)\n" +
                "        // M6 step 641:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview state animator transport pinned") {
        count(
            "lockDownStateListAnimator(transport)\n" +
                "                // M6 step 641:",
        ) == 1
    }
    check("media webview state animator after visibility") {
        count(
            "lockDownVisibility(webView)\n" +
                "        // M6 step 640:",
        ) == 1 &&
            count(
                "lockDownVisibility(transport)\n" +
                    "                // M6 step 640:",
            ) == 1
    }
    check("media webview state animator prior pins stand") {
        count("lockDownVisibility(webView)") == 1 &&
            count("lockDownVisibility(transport)") == 1 &&
            count("lockDownEnabled(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview state animator script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

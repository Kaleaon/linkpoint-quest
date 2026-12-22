package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 716 (M6 step 662)
 * lives in its own file, like sections
 * 332-715. UNVERIFIED-ON-DEVICE.
 *
 * Survey: transition-name.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting
 * android:transitionName could name
 * the media container for a
 * shared-element transition elsewhere
 * in the viewer.
 * lockDownTransitionName pins
 * transitionName to null
 * on the standing WebView and the
 * new-window transport; no transition
 * claims the container.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-TRANSITION-NAME.md.
 */
internal fun mediaWebViewTransitionNameChecks(seed: File) {
    // --- 716. M6, media WebView
    // transition-name lockdown,
    // step 662
    // (docs/M6-MEDIA-WEBVIEW-TRANSITION-NAME.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview transition name pinned") {
        count("webView.transitionName =") == 1 &&
            count("transitionName = null") == 1
    }
    check("media webview transition name helper once") {
        count("private fun lockDownTransitionName(") == 1 &&
            count("lockDownTransitionName") == 3
    }
    check("media webview transition name both webviews") {
        count("lockDownTransitionName(webView)") == 1 &&
            count("lockDownTransitionName(transport)") == 1
    }
    check("media webview transition name before script") {
        val lock = src.indexOf(
            "lockDownTransitionName(webView)\n" +
                "        // M6 step 663:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview transition name transport pinned") {
        count(
            "lockDownTransitionName(transport)\n" +
                "                // M6 step 663:",
        ) == 1
    }
    check("media webview transition name after view id") {
        count(
            "lockDownViewId(webView)\n" +
                "        // M6 step 662:",
        ) == 1 &&
            count(
                "lockDownViewId(transport)\n" +
                    "                // M6 step 662:",
            ) == 1
    }
    check("media webview transition name prior pins stand") {
        count("lockDownViewId(webView)") == 1 &&
            count("lockDownViewId(transport)") == 1 &&
            count("lockDownNextClusterForward(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview transition name script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

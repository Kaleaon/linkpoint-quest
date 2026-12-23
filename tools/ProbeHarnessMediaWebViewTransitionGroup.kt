package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 754 (M6 step 700)
 * lives in its own file, like sections
 * 332-753. UNVERIFIED-ON-DEVICE.
 *
 * Survey: transition group.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:transitionGroup
 * could make the container a transition
 * group in a way the wearer never
 * chose; the reveal-on-focus hint pin
 * (699) did not cover it.
 * lockDownTransitionGroup pins it
 * to false (the platform default) on
 * the standing
 * WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-TRANSITION-GROUP.md.
 */
internal fun mediaWebViewTransitionGroupChecks(seed: File) {
    // --- 754. M6, media WebView
    // transition group
    // lockdown, step 700
    // (docs/M6-MEDIA-WEBVIEW-TRANSITION-GROUP.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview transition group pinned") {
        count("webView.isTransitionGroup = false") == 1
    }
    check("media webview transition group helper once") {
        count("private fun lockDownTransitionGroup(") == 1 &&
            count("lockDownTransitionGroup") == 3
    }
    check("media webview transition group both webviews") {
        count("lockDownTransitionGroup(webView)") == 1 &&
            count("lockDownTransitionGroup(transport)") == 1
    }
    check("media webview transition group before script") {
        val lock = src.indexOf(
            "lockDownTransitionGroup(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview transition group transport pinned") {
        count(
            "lockDownTransitionGroup(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview transition group after reveal on focus hint") {
        count(
            "lockDownRevealOnFocusHint(webView)\n" +
                "        // M6 step 700:",
        ) == 1 &&
            count(
                "lockDownRevealOnFocusHint(transport)\n" +
                    "                // M6 step 700:",
            ) == 1
    }
    check("media webview transition group prior pins stand") {
        count("lockDownAutofill(webView)") == 1 &&
            count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownForegroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintMode(webView)") == 1 &&
            count("lockDownForegroundTintMode(webView)") == 1 &&
            count("lockDownOutlineAmbientShadowColor(webView)") == 1 &&
            count("lockDownOutlineSpotShadowColor(webView)") == 1 &&
            count("lockDownOutlineProvider(webView)") == 1 &&
            count("lockDownPointerIcon(webView)") == 1 &&
            count("lockDownMinimumWidth(webView)") == 1 &&
            count("lockDownMinimumHeight(webView)") == 1 &&
            count("lockDownBackgroundTintBlendMode(webView)") == 1 &&
            count("lockDownForegroundTintBlendMode(webView)") == 1 &&
            count("lockDownAutofillHints(webView)") == 1 &&
            count("lockDownPreferKeepClear(webView)") == 1 &&
            count("lockDownScrollX(webView)") == 1 &&
            count("lockDownScrollY(webView)") == 1 &&
            count("lockDownPivotX(webView)") == 1 &&
            count("lockDownPivotY(webView)") == 1 &&
            count("lockDownRevealOnFocusHint(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview transition group script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 755 (M6 step 701)
 * lives in its own file, like sections
 * 332-754. UNVERIFIED-ON-DEVICE.
 *
 * Survey: layout animation.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:layoutAnimation
 * could animate the container's
 * children in a way the wearer never
 * chose; the transition group pin
 * (700) did not cover it.
 * lockDownLayoutAnimation pins it
 * to null (the platform default) on
 * the standing
 * WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-LAYOUT-ANIMATION.md.
 */
internal fun mediaWebViewLayoutAnimationChecks(seed: File) {
    // --- 755. M6, media WebView
    // layout animation
    // lockdown, step 701
    // (docs/M6-MEDIA-WEBVIEW-LAYOUT-ANIMATION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview layout animation pinned") {
        count("webView.layoutAnimation = null") == 1
    }
    check("media webview layout animation helper once") {
        count("private fun lockDownLayoutAnimation(") == 1 &&
            count("lockDownLayoutAnimation(") == 3
    }
    check("media webview layout animation both webviews") {
        count("lockDownLayoutAnimation(webView)") == 1 &&
            count("lockDownLayoutAnimation(transport)") == 1
    }
    check("media webview layout animation before script") {
        val lock = src.indexOf(
            "lockDownLayoutAnimation(webView)\n" +
                "        // M6 step 702:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview layout animation transport pinned") {
        count(
            "lockDownLayoutAnimation(transport)\n" +
                "                // M6 step 702:",
        ) == 1
    }
    check("media webview layout animation after transition group") {
        count(
            "lockDownTransitionGroup(webView)\n" +
                "        // M6 step 701:",
        ) == 1 &&
            count(
                "lockDownTransitionGroup(transport)\n" +
                    "                // M6 step 701:",
            ) == 1
    }
    check("media webview layout animation prior pins stand") {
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
            count("lockDownTransitionGroup(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview layout animation script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

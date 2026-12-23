package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 756 (M6 step 702)
 * lives in its own file, like sections
 * 332-755. UNVERIFIED-ON-DEVICE.
 *
 * Survey: layout mode.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:layoutMode could
 * switch the container to
 * optical-bounds layout the wearer
 * never chose; the layout animation
 * pin (701) did not cover it.
 * lockDownLayoutMode pins it to clip
 * bounds (the platform default) on
 * the standing
 * WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-LAYOUT-MODE.md.
 */
internal fun mediaWebViewLayoutModeChecks(seed: File) {
    // --- 756. M6, media WebView
    // layout mode
    // lockdown, step 702
    // (docs/M6-MEDIA-WEBVIEW-LAYOUT-MODE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview layout mode pinned") {
        count("webView.layoutMode = android.view.ViewGroup.LAYOUT_MODE_CLIP_BOUNDS") == 1
    }
    check("media webview layout mode helper once") {
        count("private fun lockDownLayoutMode(") == 1 &&
            count("lockDownLayoutMode") == 3
    }
    check("media webview layout mode both webviews") {
        count("lockDownLayoutMode(webView)") == 1 &&
            count("lockDownLayoutMode(transport)") == 1
    }
    check("media webview layout mode before script") {
        val lock = src.indexOf(
            "lockDownLayoutMode(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview layout mode transport pinned") {
        count(
            "lockDownLayoutMode(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview layout mode after layout animation") {
        count(
            "lockDownLayoutAnimation(webView)\n" +
                "        // M6 step 702:",
        ) == 1 &&
            count(
                "lockDownLayoutAnimation(transport)\n" +
                    "                // M6 step 702:",
            ) == 1
    }
    check("media webview layout mode prior pins stand") {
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
            count("lockDownLayoutAnimation(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview layout mode script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

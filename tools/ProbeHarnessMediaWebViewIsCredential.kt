package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 765 (M6 step 711)
 * lives in its own file, like sections
 * 332-764. UNVERIFIED-ON-DEVICE.
 *
 * Survey: credential-field mark.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:isCredential could
 * mark the container as a credential
 * field inviting credential-manager
 * prompts the wearer never chose; the
 * foreground gravity pin (710) and the
 * autofill pin did not cover it.
 * lockDownIsCredential
 * pins it off (the platform
 * default, API 34+) on the standing
 * WebView and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-IS-CREDENTIAL.md.
 */
internal fun mediaWebViewIsCredentialChecks(seed: File) {
    // --- 765. M6, media WebView
    // credential-field lockdown, step 711
    // (docs/M6-MEDIA-WEBVIEW-IS-CREDENTIAL.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview is credential pinned") {
        count("webView.setIsCredential(false)") == 1 &&
            count("UPSIDE_DOWN_CAKE") >= 1
    }
    check("media webview is credential helper once") {
        count("private fun lockDownIsCredential(") == 1 &&
            count("lockDownIsCredential") == 3
    }
    check("media webview is credential both webviews") {
        count("lockDownIsCredential(webView)") == 1 &&
            count("lockDownIsCredential(transport)") == 1
    }
    check("media webview is credential before script") {
        val lock = src.indexOf(
            "lockDownIsCredential(webView)\n" +
                "        // M6 step 712:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview is credential transport pinned") {
        count(
            "lockDownIsCredential(transport)\n" +
                "                // M6 step 712:",
        ) == 1
    }
    check("media webview is credential after foreground gravity") {
        count(
            "lockDownForegroundGravity(webView)\n" +
                "        // M6 step 711:",
        ) == 1 &&
            count(
                "lockDownForegroundGravity(transport)\n" +
                    "                // M6 step 711:",
            ) == 1
    }
    check("media webview is credential prior pins stand") {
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
            count("lockDownLayoutMode(webView)") == 1 &&
            count("lockDownPersistentDrawingCache(webView)") == 1 &&
            count("lockDownAnimationCache(webView)") == 1 &&
            count("lockDownDrawingCacheQuality(webView)") == 1 &&
            count("lockDownDrawingCacheBackgroundColor(webView)") == 1 &&
            count("lockDownDrawingCacheEnabled(webView)") == 1 &&
            count("lockDownAlwaysDrawnWithCache(webView)") == 1 &&
            count("lockDownCameraDistance(webView)") == 1 &&
            count("lockDownForegroundGravity(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview is credential script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

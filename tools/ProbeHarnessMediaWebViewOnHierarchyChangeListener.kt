package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 803 (M6 step 749)
 * lives in its own file, like sections
 * 332-802. UNVERIFIED-ON-DEVICE.
 *
 * Survey: hierarchy change listener.
 * It was unset anywhere in the media
 * source, so nothing refused a listener
 * reporting container child changes to
 * code the wearer never chose; the
 * transition-alpha pin (748) and the
 * render-effect pin (747) did not
 * cover it. lockDownOnHierarchyChangeListener
 * pins it to none (the platform
 * default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-ON-HIERARCHY-CHANGE-LISTENER.md.
 */
internal fun mediaWebViewOnHierarchyChangeListenerChecks(seed: File) {
    // --- 803. M6, media WebView
    // hierarchy-change-listener lockdown,
    // step 749
    // (docs/M6-MEDIA-WEBVIEW-ON-HIERARCHY-CHANGE-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview hierarchy change listener pinned") {
        count("setOnHierarchyChangeListener") == 1 &&
            count("webView.setOnHierarchyChangeListener(null)") == 1
    }
    check("media webview hierarchy change listener helper once") {
        count(
            "private fun lockDownOnHierarchyChangeListener(",
        ) == 1 &&
            count("lockDownOnHierarchyChangeListener") == 3
    }
    check("media webview hierarchy change listener both webviews") {
        count("lockDownOnHierarchyChangeListener(webView)") == 1 &&
            count("lockDownOnHierarchyChangeListener(transport)") == 1
    }
    check("media webview hierarchy change listener before script") {
        val lock = src.indexOf(
            "lockDownOnHierarchyChangeListener(webView)\n" +
                "        // M6 step 750:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview hierarchy change listener transport pinned") {
        count(
            "lockDownOnHierarchyChangeListener(transport)\n" +
                "                // M6 step 750:",
        ) == 1
    }
    check("media webview hierarchy change listener after transition alpha") {
        count(
            "lockDownTransitionAlpha(webView)\n" +
                "        // M6 step 749:",
        ) == 1 &&
            count(
                "lockDownTransitionAlpha(transport)\n" +
                    "                // M6 step 749:",
            ) == 1
    }
    check("media webview hierarchy change listener prior pins stand") {
        count("lockDownTransitionAlpha(webView)") == 1 &&
            count("lockDownRenderEffect(webView)") == 1 &&
            count("lockDownMapTrackballToArrowKeys(webView)") == 1 &&
            count("lockDownHasTransientState(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview hierarchy change listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

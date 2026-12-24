package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 806 (M6 step 752)
 * lives in its own file, like sections
 * 332-805. UNVERIFIED-ON-DEVICE.
 *
 * Survey: layout animation listener.
 * It was unset anywhere in the media
 * source, so nothing refused a
 * listener reporting container
 * layout-animation events to code
 * wearer never chose; the layout
 * animation pin covered only the
 * controller, and the
 * prefer-keep-clear rects pin (751)
 * did not cover it.
 * lockDownLayoutAnimationListener
 * pins it to none (the platform
 * default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-LAYOUT-ANIMATION-LISTENER.md.
 */
internal fun mediaWebViewLayoutAnimationListenerChecks(seed: File) {
    // --- 806. M6, media WebView layout
    // animation listener lockdown,
    // step 752
    // (docs/M6-MEDIA-WEBVIEW-LAYOUT-ANIMATION-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview layout animation listener pinned") {
        count("setLayoutAnimationListener") == 1 &&
            count(
                "webView.setLayoutAnimationListener(null)",
            ) == 1
    }
    check("media webview layout animation listener helper once") {
        count(
            "private fun lockDownLayoutAnimationListener(",
        ) == 1 &&
            count("lockDownLayoutAnimationListener") == 3
    }
    check("media webview layout animation listener both webviews") {
        count("lockDownLayoutAnimationListener(webView)") == 1 &&
            count("lockDownLayoutAnimationListener(transport)") == 1
    }
    check("media webview layout animation listener before script") {
        val lock = src.indexOf(
            "lockDownLayoutAnimationListener(webView)\n" +
                "        // M6 step 753:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview layout animation listener transport pinned") {
        count(
            "lockDownLayoutAnimationListener(transport)\n" +
                "                // M6 step 753:",
        ) == 1
    }
    check("media webview layout animation listener after keep clear rects") {
        count(
            "lockDownPreferKeepClearRects(webView)\n" +
                "        // M6 step 752:",
        ) == 1 &&
            count(
                "lockDownPreferKeepClearRects(transport)\n" +
                    "                // M6 step 752:",
            ) == 1
    }
    check("media webview layout animation listener prior pins stand") {
        count("lockDownPreferKeepClearRects(webView)") == 1 &&
            count("lockDownLayoutAnimation(webView)") == 1 &&
            count("lockDownAnimationMatrix(webView)") == 1 &&
            count("lockDownOnHierarchyChangeListener(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview layout animation listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

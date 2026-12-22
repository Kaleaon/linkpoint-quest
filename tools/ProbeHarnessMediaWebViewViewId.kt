package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 715 (M6 step 661)
 * lives in its own file, like sections
 * 332-714. UNVERIFIED-ON-DEVICE.
 *
 * Survey: view-id.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting
 * android:id could give
 * the media container an id that
 * collides with a focus-traversal
 * target elsewhere in the viewer.
 * lockDownViewId pins
 * id to View.NO_ID
 * on the standing WebView and the
 * new-window transport; focus order
 * stays as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-VIEW-ID.md.
 */
internal fun mediaWebViewViewIdChecks(seed: File) {
    // --- 715. M6, media WebView
    // view-id lockdown,
    // step 661
    // (docs/M6-MEDIA-WEBVIEW-VIEW-ID.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview view id pinned") {
        count("webView.id =") == 1 &&
            count("View.NO_ID") == 10
    }
    check("media webview view id helper once") {
        count("private fun lockDownViewId(") == 1 &&
            count("lockDownViewId") == 3
    }
    check("media webview view id both webviews") {
        count("lockDownViewId(webView)") == 1 &&
            count("lockDownViewId(transport)") == 1
    }
    check("media webview view id before script") {
        val lock = src.indexOf(
            "lockDownViewId(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview view id transport pinned") {
        count(
            "lockDownViewId(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview view id after next cluster forward") {
        count(
            "lockDownNextClusterForward(webView)\n" +
                "        // M6 step 661:",
        ) == 1 &&
            count(
                "lockDownNextClusterForward(transport)\n" +
                    "                // M6 step 661:",
            ) == 1
    }
    check("media webview view id prior pins stand") {
        count("lockDownNextClusterForward(webView)") == 1 &&
            count("lockDownNextClusterForward(transport)") == 1 &&
            count("lockDownKeyboardNavigationCluster(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview view id script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

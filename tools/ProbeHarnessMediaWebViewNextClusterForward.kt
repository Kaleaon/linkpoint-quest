package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 714 (M6 step 660)
 * lives in its own file, like sections
 * 332-713. UNVERIFIED-ON-DEVICE.
 *
 * Survey: next-cluster-forward.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting
 * android:nextClusterForward could
 * send cluster-forward traversal
 * leaving the media container to an
 * arbitrary view instead of the
 * platform's own traversal.
 * lockDownNextClusterForward pins
 * nextClusterForwardId to View.NO_ID
 * on the standing WebView and the
 * new-window transport; focus order
 * stays as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-NEXT-CLUSTER-FORWARD.md.
 */
internal fun mediaWebViewNextClusterForwardChecks(seed: File) {
    // --- 714. M6, media WebView
    // next-cluster-forward lockdown,
    // step 660
    // (docs/M6-MEDIA-WEBVIEW-NEXT-CLUSTER-FORWARD.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview next cluster forward pinned") {
        count("webView.nextClusterForwardId =") == 1 &&
            count("View.NO_ID") == 10
    }
    check("media webview next cluster forward helper once") {
        count("private fun lockDownNextClusterForward(") == 1 &&
            count("lockDownNextClusterForward") == 3
    }
    check("media webview next cluster forward both webviews") {
        count("lockDownNextClusterForward(webView)") == 1 &&
            count("lockDownNextClusterForward(transport)") == 1
    }
    check("media webview next cluster forward before script") {
        val lock = src.indexOf(
            "lockDownNextClusterForward(webView)\n" +
                "        // M6 step 661:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview next cluster forward transport pinned") {
        count(
            "lockDownNextClusterForward(transport)\n" +
                "                // M6 step 661:",
        ) == 1
    }
    check("media webview next cluster forward after focused by default") {
        count(
            "lockDownFocusedByDefault(webView)\n" +
                "        // M6 step 660:",
        ) == 1 &&
            count(
                "lockDownFocusedByDefault(transport)\n" +
                    "                // M6 step 660:",
            ) == 1
    }
    check("media webview next cluster forward prior pins stand") {
        count("lockDownFocusedByDefault(webView)") == 1 &&
            count("lockDownFocusedByDefault(transport)") == 1 &&
            count("lockDownKeyboardNavigationCluster(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview next cluster forward script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 881 (M6 step 827)
 * lives in its own file, like sections
 * 332-880. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset window-focused
 * dispatch. A fresh WebView is not
 * attached to a window and no state is
 * ever restored here, but the dispatch
 * form was unset anywhere in the media
 * source (only rejected mentions in
 * earlier docs), so nothing refused a
 * preset window-focused dispatch the
 * wearer never chose; the window-focus
 * pin (826) only covers the direct
 * report, not the dispatch path.
 * lockDownDispatchWindowFocusChanged
 * dispatches false before any page
 * loads on the standing WebView path
 * and the new-window transport path
 * (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-DISPATCH-WINDOW-FOCUS-CHANGED.md.
 */
internal fun mediaWebViewDispatchWindowFocusChangedChecks(
    seed: File,
) {
    // --- 881. M6, media WebView dispatch
    // window focus changed lockdown,
    // step 827
    // (docs/M6-MEDIA-WEBVIEW-DISPATCH-WINDOW-FOCUS-CHANGED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview dispatch window focus pinned") {
        count(".dispatchWindowFocusChanged(") == 1 &&
            count("dispatchWindowFocusChanged(") == 1
    }
    check("media webview dispatch window focus helper once") {
        count(
            "private fun lockDownDispatchWindowFocusChanged(",
        ) == 1 &&
            count("lockDownDispatchWindowFocusChanged(") == 3
    }
    check("media webview dispatch window focus both paths") {
        count(
            "lockDownDispatchWindowFocusChanged(webView)\n" +
                "        // M6 step 828:",
        ) == 1 &&
            count(
                "lockDownDispatchWindowFocusChanged(transport)\n" +
                    "                // M6 step 828:",
            ) == 1
    }
    check("media webview dispatch window focus before script") {
        val lock = src.indexOf(
            "lockDownDispatchWindowFocusChanged(webView)\n" +
                "        // M6 step 828:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview dispatch window focus transport pinned") {
        count(
            "lockDownOnWindowFocusChanged(transport)\n" +
                "                // M6 step 827:",
        ) == 1
    }
    check("media webview dispatch window focus after window focus") {
        count(
            "lockDownOnWindowFocusChanged(webView)\n" +
                "        // M6 step 827:",
        ) == 1 &&
            count(
                "lockDownOnWindowFocusChanged(transport)\n" +
                    "                // M6 step 827:",
            ) == 1
    }
    check("media webview dispatch window focus prior pins stand") {
        count("lockDownOnWindowFocusChanged(") == 3 &&
            count("lockDownOnVisibilityAggregated(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview dispatch window focus no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

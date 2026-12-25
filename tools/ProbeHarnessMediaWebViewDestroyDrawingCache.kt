package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 854 (M6 step 800)
 * lives in its own file, like sections
 * 332-853. UNVERIFIED-ON-DEVICE.
 *
 * Survey: drawing cache. A fresh
 * WebView has no drawing cache
 * and no state is ever restored
 * here, but destroyDrawingCache
 * was unset anywhere in the media
 * source (0 hits in app/src, tools
 * and docs), so nothing refused a
 * preset drawing cache the wearer
 * never chose; drawing-cache-enabled
 * is already pinned off and the
 * release pointer capture pin (799)
 * did not cover it.
 * lockDownDestroyDrawingCache
 * destroys it before any page
 * loads on the standing WebView
 * path and the new-window
 * transport path (idempotent).
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-DESTROY-DRAWING-CACHE.md.
 */
internal fun mediaWebViewDestroyDrawingCacheChecks(
    seed: File,
) {
    // --- 854. M6, media WebView destroy
    // drawing cache lockdown,
    // step 800
    // (docs/M6-MEDIA-WEBVIEW-DESTROY-DRAWING-CACHE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview destroy drawing cache pinned") {
        count("destroyDrawingCache()") == 1 &&
            count("destroyDrawingCache(") == 1
    }
    check("media webview destroy drawing cache helper once") {
        count(
            "private fun lockDownDestroyDrawingCache(",
        ) == 1 &&
            count("lockDownDestroyDrawingCache(") == 3
    }
    check("media webview destroy drawing cache both paths") {
        count(
            "lockDownDestroyDrawingCache(webView)\n" +
                "        // M6 step 801:",
        ) == 1 &&
            count(
                "lockDownDestroyDrawingCache(transport)\n" +
                    "                // M6 step 801:",
            ) == 1
    }
    check("media webview destroy drawing cache before script") {
        val lock = src.indexOf(
            "lockDownDestroyDrawingCache(webView)\n" +
                "        // M6 step 801:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview destroy drawing cache transport pinned") {
        count(
            "lockDownReleasePointerCapture(transport)\n" +
                "                // M6 step 800:",
        ) == 1
    }
    check("media webview destroy drawing cache after pointer") {
        count(
            "lockDownReleasePointerCapture(webView)\n" +
                "        // M6 step 800:",
        ) == 1 &&
            count(
                "lockDownReleasePointerCapture(transport)\n" +
                    "                // M6 step 800:",
            ) == 1
    }
    check("media webview destroy drawing cache prior pins stand") {
        count("lockDownReleasePointerCapture(") == 3 &&
            count("lockDownClearDisappearingChildren(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview destroy drawing cache no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

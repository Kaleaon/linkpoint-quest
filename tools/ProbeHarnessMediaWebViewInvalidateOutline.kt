package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 855 (M6 step 801)
 * lives in its own file, like sections
 * 332-854. UNVERIFIED-ON-DEVICE.
 *
 * Survey: outline. A fresh WebView
 * has no built outline and no state
 * is ever restored here, but
 * invalidateOutline was unset
 * anywhere in the media source
 * (0 hits in app/src, tools and
 * docs), so nothing refused a preset
 * outline the wearer never chose;
 * the outline provider is already
 * pinned to the background provider
 * and the destroy drawing cache pin
 * (800) did not cover it.
 * lockDownInvalidateOutline
 * invalidates it before any page
 * loads on the standing WebView
 * path and the new-window
 * transport path (idempotent).
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-INVALIDATE-OUTLINE.md.
 */
internal fun mediaWebViewInvalidateOutlineChecks(
    seed: File,
) {
    // --- 855. M6, media WebView invalidate
    // outline lockdown, step 801
    // (docs/M6-MEDIA-WEBVIEW-INVALIDATE-OUTLINE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview invalidate outline pinned") {
        count("invalidateOutline()") == 1 &&
            count("invalidateOutline(") == 1
    }
    check("media webview invalidate outline helper once") {
        count(
            "private fun lockDownInvalidateOutline(",
        ) == 1 &&
            count("lockDownInvalidateOutline(") == 3
    }
    check("media webview invalidate outline both paths") {
        count(
            "lockDownInvalidateOutline(webView)\n" +
                "        // M6 step 802:",
        ) == 1 &&
            count(
                "lockDownInvalidateOutline(transport)\n" +
                    "                // M6 step 802:",
            ) == 1
    }
    check("media webview invalidate outline before script") {
        val lock = src.indexOf(
            "lockDownInvalidateOutline(webView)\n" +
                "        // M6 step 802:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview invalidate outline transport pinned") {
        count(
            "lockDownDestroyDrawingCache(transport)\n" +
                "                // M6 step 801:",
        ) == 1
    }
    check("media webview invalidate outline after cache") {
        count(
            "lockDownDestroyDrawingCache(webView)\n" +
                "        // M6 step 801:",
        ) == 1 &&
            count(
                "lockDownDestroyDrawingCache(transport)\n" +
                    "                // M6 step 801:",
            ) == 1
    }
    check("media webview invalidate outline prior pins stand") {
        count("lockDownDestroyDrawingCache(") == 3 &&
            count("lockDownReleasePointerCapture(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview invalidate outline no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

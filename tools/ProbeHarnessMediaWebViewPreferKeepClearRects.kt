package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 805 (M6 step 751)
 * lives in its own file, like sections
 * 332-804. UNVERIFIED-ON-DEVICE.
 *
 * Survey: prefer-keep-clear rects.
 * They were unset anywhere in the
 * media source, so nothing refused
 * keep-clear rects asking the system
 * to keep floating windows clear of
 * parts of the container wearer never
 * chose; the prefer-keep-clear pin
 * (694) covered only the boolean, and
 * the animation-matrix pin (750) did
 * not cover it.
 * lockDownPreferKeepClearRects pins
 * them to empty (the platform
 * default, API 34+) on the standing
 * WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-PREFER-KEEP-CLEAR-RECTS.md.
 */
internal fun mediaWebViewPreferKeepClearRectsChecks(seed: File) {
    // --- 805. M6, media WebView
    // prefer-keep-clear-rects lockdown,
    // step 751
    // (docs/M6-MEDIA-WEBVIEW-PREFER-KEEP-CLEAR-RECTS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview prefer keep clear rects pinned") {
        count("setPreferKeepClearRects") == 1 &&
            count(
                "webView.setPreferKeepClearRects(emptyList())",
            ) == 1
    }
    check("media webview prefer keep clear rects helper once") {
        count(
            "private fun lockDownPreferKeepClearRects(",
        ) == 1 &&
            count("lockDownPreferKeepClearRects") == 3
    }
    check("media webview prefer keep clear rects both webviews") {
        count("lockDownPreferKeepClearRects(webView)") == 1 &&
            count("lockDownPreferKeepClearRects(transport)") == 1
    }
    check("media webview prefer keep clear rects before script") {
        val lock = src.indexOf(
            "lockDownPreferKeepClearRects(webView)\n" +
                "        // M6 step 752:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview prefer keep clear rects transport pinned") {
        count(
            "lockDownPreferKeepClearRects(transport)\n" +
                "                // M6 step 752:",
        ) == 1
    }
    check("media webview prefer keep clear rects after animation matrix") {
        count(
            "lockDownAnimationMatrix(webView)\n" +
                "        // M6 step 751:",
        ) == 1 &&
            count(
                "lockDownAnimationMatrix(transport)\n" +
                    "                // M6 step 751:",
            ) == 1
    }
    check("media webview prefer keep clear rects prior pins stand") {
        count("lockDownAnimationMatrix(webView)") == 1 &&
            count("lockDownPreferKeepClear(webView)") == 1 &&
            count("lockDownOnHierarchyChangeListener(webView)") == 1 &&
            count("lockDownTransitionAlpha(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview prefer keep clear rects script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

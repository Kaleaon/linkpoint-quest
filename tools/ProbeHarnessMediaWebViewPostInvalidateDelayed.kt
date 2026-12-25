package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 868 (M6 step 814)
 * lives in its own file, like sections
 * 332-867. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset delayed-redraw state. A
 * fresh WebView has drawn nothing
 * and no state is ever restored
 * here, but postInvalidateDelayed
 * was unset anywhere in the media
 * source (0 hits in app/src, tools,
 * docs), so nothing refused a preset
 * delayed-redraw state the wearer never
 * chose; the post on animation pin
 * (813) only covers the callback
 * queue, not delayed redraw.
 * lockDownPostInvalidateDelayed
 * posts it with zero delay before any
 * page loads on the standing WebView
 * path and the new-window transport
 * path (idempotent). Shell-owned, no
 * SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-POST-INVALIDATE-DELAYED.md.
 */
internal fun mediaWebViewPostInvalidateDelayedChecks(
    seed: File,
) {
    // --- 868. M6, media WebView
    // post invalidate delayed
    // lockdown, step 814
    // (docs/M6-MEDIA-WEBVIEW-POST-INVALIDATE-DELAYED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview post invalidate delayed pinned") {
        count(".postInvalidateDelayed(0L)") == 1 &&
            count("postInvalidateDelayed(") == 1
    }
    check("media webview post invalidate delayed helper once") {
        count(
            "private fun lockDownPostInvalidateDelayed(",
        ) == 1 &&
            count("lockDownPostInvalidateDelayed(") == 3
    }
    check("media webview post invalidate delayed both paths") {
        count(
            "lockDownPostInvalidateDelayed(webView)\n" +
                "        // M6 step 815:",
        ) == 1 &&
            count(
                "lockDownPostInvalidateDelayed(transport)\n" +
                    "                // M6 step 815:",
            ) == 1
    }
    check("media webview post invalidate delayed before script") {
        val lock = src.indexOf(
            "lockDownPostInvalidateDelayed(webView)\n" +
                "        // M6 step 815:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview post invalidate delayed transport pinned") {
        count(
            "lockDownPostOnAnimation(transport)\n" +
                "                // M6 step 814:",
        ) == 1
    }
    check("media webview post invalidate delayed after post on animation") {
        count(
            "lockDownPostOnAnimation(webView)\n" +
                "        // M6 step 814:",
        ) == 1 &&
            count(
                "lockDownPostOnAnimation(transport)\n" +
                    "                // M6 step 814:",
            ) == 1
    }
    check("media webview post invalidate delayed prior pins stand") {
        count("lockDownPostOnAnimation(") == 3 &&
            count("lockDownPostInvalidateOnAnimation(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview post invalidate delayed no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

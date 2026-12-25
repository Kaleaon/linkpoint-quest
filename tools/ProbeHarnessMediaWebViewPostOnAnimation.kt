package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 867 (M6 step 813)
 * lives in its own file, like sections
 * 332-866. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset callback-queue state. A
 * fresh WebView has no callbacks queued
 * and no state is ever restored
 * here, but postOnAnimation
 * was unset anywhere in the media
 * source (0 hits in app/src, tools,
 * docs), so nothing refused a preset
 * callback-queue state the wearer never
 * chose; the post invalidate on animation pin
 * (812) only covers redraw, not
 * the callback queue.
 * lockDownPostOnAnimation
 * posts an empty callback before any page loads
 * on the standing WebView path and
 * the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-POST-ON-ANIMATION.md.
 */
internal fun mediaWebViewPostOnAnimationChecks(
    seed: File,
) {
    // --- 867. M6, media WebView
    // post on animation
    // lockdown, step 813
    // (docs/M6-MEDIA-WEBVIEW-POST-ON-ANIMATION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview post on animation pinned") {
        count(".postOnAnimation { }") == 1 &&
            count("postOnAnimation(") == 0
    }
    check("media webview post on animation helper once") {
        count(
            "private fun lockDownPostOnAnimation(",
        ) == 1 &&
            count("lockDownPostOnAnimation(") == 3
    }
    check("media webview post on animation both paths") {
        count(
            "lockDownPostOnAnimation(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownPostOnAnimation(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview post on animation before script") {
        val lock = src.indexOf(
            "lockDownPostOnAnimation(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview post on animation transport pinned") {
        count(
            "lockDownPostInvalidateOnAnimation(transport)\n" +
                "                // M6 step 813:",
        ) == 1
    }
    check("media webview post on animation after post invalidate on animation") {
        count(
            "lockDownPostInvalidateOnAnimation(webView)\n" +
                "        // M6 step 813:",
        ) == 1 &&
            count(
                "lockDownPostInvalidateOnAnimation(transport)\n" +
                    "                // M6 step 813:",
            ) == 1
    }
    check("media webview post on animation prior pins stand") {
        count("lockDownPostInvalidateOnAnimation(") == 3 &&
            count("lockDownBringToFront(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview post on animation no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

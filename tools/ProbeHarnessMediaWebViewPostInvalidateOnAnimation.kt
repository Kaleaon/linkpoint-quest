package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 866 (M6 step 812)
 * lives in its own file, like sections
 * 332-865. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset redraw state. A
 * fresh WebView has drawn nothing
 * and no state is ever restored
 * here, but postInvalidateOnAnimation
 * was unset anywhere in the media
 * source (0 hits in app/src, tools,
 * docs), so nothing refused a preset
 * redraw state the wearer never
 * chose; the bring to front pin
 * (811) only covers z-order and the
 * post invalidate pin (808) did not
 * cover the animation-frame form.
 * lockDownPostInvalidateOnAnimation
 * posts it before any page loads
 * on the standing WebView path and
 * the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-POST-INVALIDATE-ON-ANIMATION.md.
 */
internal fun mediaWebViewPostInvalidateOnAnimationChecks(
    seed: File,
) {
    // --- 866. M6, media WebView
    // post invalidate on animation
    // lockdown, step 812
    // (docs/M6-MEDIA-WEBVIEW-POST-INVALIDATE-ON-ANIMATION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview post invalidate on animation pinned") {
        count(".postInvalidateOnAnimation()") == 1 &&
            count("postInvalidateOnAnimation(") == 1
    }
    check("media webview post invalidate on animation helper once") {
        count(
            "private fun lockDownPostInvalidateOnAnimation(",
        ) == 1 &&
            count("lockDownPostInvalidateOnAnimation(") == 3
    }
    check("media webview post invalidate on animation both paths") {
        count(
            "lockDownPostInvalidateOnAnimation(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownPostInvalidateOnAnimation(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview post invalidate on animation before script") {
        val lock = src.indexOf(
            "lockDownPostInvalidateOnAnimation(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview post invalidate on animation transport pinned") {
        count(
            "lockDownBringToFront(transport)\n" +
                "                // M6 step 812:",
        ) == 1
    }
    check("media webview post invalidate on animation after bring to front") {
        count(
            "lockDownBringToFront(webView)\n" +
                "        // M6 step 812:",
        ) == 1 &&
            count(
                "lockDownBringToFront(transport)\n" +
                    "                // M6 step 812:",
            ) == 1
    }
    check("media webview post invalidate on animation prior pins stand") {
        count("lockDownBringToFront(") == 3 &&
            count("lockDownRequestApplyInsets(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview post invalidate on animation no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

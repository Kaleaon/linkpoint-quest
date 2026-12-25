package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 856 (M6 step 802)
 * lives in its own file, like sections
 * 332-855. UNVERIFIED-ON-DEVICE.
 *
 * Survey: drawable state. A fresh
 * WebView has no animating drawables
 * and no state is ever restored here,
 * but jumpDrawablesToCurrentState was
 * unset anywhere in the media source
 * (0 hits in app/src, tools and
 * docs), so nothing refused a preset
 * drawable animation the wearer never
 * chose; the invalidate outline pin
 * (801) did not cover it.
 * lockDownJumpDrawables jumps them
 * before any page loads on the
 * standing WebView path and the
 * new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-JUMP-DRAWABLES.md.
 */
internal fun mediaWebViewJumpDrawablesChecks(
    seed: File,
) {
    // --- 856. M6, media WebView jump
    // drawables lockdown, step 802
    // (docs/M6-MEDIA-WEBVIEW-JUMP-DRAWABLES.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview jump drawables pinned") {
        count("jumpDrawablesToCurrentState()") == 1 &&
            count("jumpDrawablesToCurrentState(") == 1
    }
    check("media webview jump drawables helper once") {
        count(
            "private fun lockDownJumpDrawables(",
        ) == 1 &&
            count("lockDownJumpDrawables(") == 3
    }
    check("media webview jump drawables both paths") {
        count(
            "lockDownJumpDrawables(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownJumpDrawables(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview jump drawables before script") {
        val lock = src.indexOf(
            "lockDownJumpDrawables(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview jump drawables transport pinned") {
        count(
            "lockDownInvalidateOutline(transport)\n" +
                "                // M6 step 802:",
        ) == 1
    }
    check("media webview jump drawables after outline") {
        count(
            "lockDownInvalidateOutline(webView)\n" +
                "        // M6 step 802:",
        ) == 1 &&
            count(
                "lockDownInvalidateOutline(transport)\n" +
                    "                // M6 step 802:",
            ) == 1
    }
    check("media webview jump drawables prior pins stand") {
        count("lockDownInvalidateOutline(") == 3 &&
            count("lockDownDestroyDrawingCache(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview jump drawables no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

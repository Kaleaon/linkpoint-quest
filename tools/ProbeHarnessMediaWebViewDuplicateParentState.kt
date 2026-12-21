package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 684 (M6 step 630)
 * lives in its own file, like sections
 * 332-683. UNVERIFIED-ON-DEVICE.
 *
 * Survey: duplicate parent state, the
 * state path step 629 left. Keep-screen-on
 * is refused, but duplicateParentState is
 * separate: a theme or platform style that
 * enables it would let a parent view's
 * pressed, focused or selected state bleed
 * into the page's own drawable state
 * inside its prim face, so the page could
 * paint as interacted-with when the wearer
 * never touched it.
 * lockDownDuplicateParentState now refuses
 * it on the standing WebView and the
 * new-window transport; taps, drag-scroll
 * and typing work as before. Shell-owned,
 * no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-DUPLICATE-PARENT-STATE.md.
 */
internal fun mediaWebViewDuplicateParentStateChecks(seed: File) {
    // --- 684. M6, media WebView duplicate
    // parent state lockdown, step 630
    // (docs/M6-MEDIA-WEBVIEW-DUPLICATE-PARENT-STATE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview duplicate parent state refused") {
        count(
            "webView.isDuplicateParentStateEnabled = false",
        ) == 1
    }
    check("media webview duplicate parent state helper once") {
        count(
            "private fun lockDownDuplicateParentState(",
        ) == 1 &&
            count(".isDuplicateParentStateEnabled") == 1
    }
    check("media webview duplicate parent state both webviews") {
        count("lockDownDuplicateParentState(webView)") == 1 &&
            count("lockDownDuplicateParentState(transport)") == 1
    }
    check("media webview duplicate parent state before script") {
        val lock = src.indexOf(
            "lockDownDuplicateParentState(webView)\n" +
                "        // M6 step 631:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview duplicate parent state transport pinned") {
        count(
            "lockDownDuplicateParentState(transport)\n" +
                "                // M6 step 631:",
        ) == 1
    }
    check("media webview duplicate parent state after keep screen on") {
        count(
            "lockDownKeepScreenOn(webView)\n" +
                "        // M6 step 630:",
        ) == 1 &&
            count(
                "lockDownKeepScreenOn(transport)\n" +
                    "                // M6 step 630:",
            ) == 1
    }
    check("media webview duplicate parent state prior pins stand") {
        count("lockDownKeepScreenOn(webView)") == 1 &&
            count("lockDownKeepScreenOn(transport)") == 1 &&
            count("lockDownOutlineClip(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview duplicate parent state script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

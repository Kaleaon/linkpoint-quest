package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 659 (M6 step 605)
 * lives in its own file, like sections
 * 332-658. UNVERIFIED-ON-DEVICE.
 *
 * Survey: context click, the remainder
 * steps 598-604 left. Long-press is
 * refused, but a context click is a
 * separate platform path: a
 * secondary-button or stylus press can
 * raise the flat context menu over the
 * face texture, chrome the wearer in
 * VR cannot dismiss. lockDownContextClick
 * now pins context clicking off and
 * consumes any context click on the
 * standing WebView and the new-window
 * transport; taps, drag, typing and
 * selection unchanged.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-CONTEXT-CLICK.md.
 */
internal fun mediaWebViewContextClickChecks(seed: File) {
    // --- 659. M6, media WebView context
    // click lockdown, step 605
    // (docs/M6-MEDIA-WEBVIEW-CONTEXT-CLICK.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview context click off pinned") {
        count("isContextClickable = false") == 1
    }
    check("media webview context click consumed") {
        count("setOnContextClickListener { true }") == 1
    }
    check("media webview context click never re-enabled") {
        count("isContextClickable = true") == 0 &&
            count("showContextMenu") == 0 &&
            count("onCreateContextMenu") == 0
    }
    check("media webview context click helper once") {
        count("private fun lockDownContextClick(") == 1
    }
    check("media webview context click both webviews") {
        count("lockDownContextClick(webView)") == 1 &&
            count("lockDownContextClick(transport)") == 1
    }
    check("media webview context click before script") {
        val lock = src.indexOf(
            "lockDownContextClick(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview context click prior pins stand") {
        count("lockDownFeedback(webView)") == 1 &&
            count("lockDownFeedback(transport)") == 1 &&
            count("lockDownLongPress(webView)") == 1
    }
    check("media webview context click script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1 &&
            count("WebView(context)") == 2
    }
}

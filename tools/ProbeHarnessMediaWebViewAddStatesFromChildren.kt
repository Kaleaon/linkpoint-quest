package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 686 (M6 step 632)
 * lives in its own file, like sections
 * 332-685. UNVERIFIED-ON-DEVICE.
 *
 * Survey: add states from children, the
 * inverse of step 630. Duplicate parent
 * state is refused, but a theme or
 * platform style enabling
 * addStatesFromChildren would fold the
 * WebView's child views' pressed,
 * focused or selected state into the
 * WebView's own drawable state, so the
 * page could paint as interacted-with
 * from a child the wearer never touched.
 * lockDownAddStatesFromChildren now pins
 * it on the standing WebView and the
 * new-window transport; taps, drag-scroll
 * and typing work as before. Shell-owned,
 * no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ADD-STATES-FROM-CHILDREN.md.
 */
internal fun mediaWebViewAddStatesFromChildrenChecks(seed: File) {
    // --- 686. M6, media WebView add
    // states from children lockdown,
    // step 632
    // (docs/M6-MEDIA-WEBVIEW-ADD-STATES-FROM-CHILDREN.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview add states from children pinned") {
        count(
            "webView.setAddStatesFromChildren(false)",
        ) == 1
    }
    check("media webview add states from children helper once") {
        count(
            "private fun lockDownAddStatesFromChildren(",
        ) == 1 &&
            count(".setAddStatesFromChildren") == 1
    }
    check("media webview add states from children both webviews") {
        count("lockDownAddStatesFromChildren(webView)") == 1 &&
            count("lockDownAddStatesFromChildren(transport)") == 1
    }
    check("media webview add states from children before script") {
        val lock = src.indexOf(
            "lockDownAddStatesFromChildren(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview add states from children transport pinned") {
        count(
            "lockDownAddStatesFromChildren(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview add states from children after clip children") {
        count(
            "lockDownClipChildren(webView)\n" +
                "        // M6 step 632:",
        ) == 1 &&
            count(
                "lockDownClipChildren(transport)\n" +
                    "                // M6 step 632:",
            ) == 1
    }
    check("media webview add states from children prior pins stand") {
        count("lockDownClipChildren(webView)") == 1 &&
            count("lockDownClipChildren(transport)") == 1 &&
            count("lockDownDuplicateParentState(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview add states from children script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

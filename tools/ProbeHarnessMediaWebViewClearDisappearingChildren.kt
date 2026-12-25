package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 852 (M6 step 798)
 * lives in its own file, like sections
 * 332-851. UNVERIFIED-ON-DEVICE.
 *
 * Survey: disappearing children. A
 * fresh WebView has no disappearing
 * children and no state is ever
 * restored here, but
 * clearDisappearingChildren was unset
 * anywhere in the media source
 * (0 hits in app/src and tools;
 * docs mentions only as a surveyed
 * alternative), so nothing refused
 * preset disappearing children the
 * wearer never chose; the cancel
 * pending input events pin (797) did
 * not cover them.
 * lockDownClearDisappearingChildren
 * clears them before any page
 * loads on the standing WebView
 * path and the new-window
 * transport path (idempotent).
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-CLEAR-DISAPPEARING-CHILDREN.md.
 */
internal fun mediaWebViewClearDisappearingChildrenChecks(
    seed: File,
) {
    // --- 852. M6, media WebView clear
    // disappearing children lockdown,
    // step 798
    // (docs/M6-MEDIA-WEBVIEW-CLEAR-DISAPPEARING-CHILDREN.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview clear disappearing children pinned") {
        count("clearDisappearingChildren()") == 1 &&
            count("clearDisappearingChildren(") == 1
    }
    check("media webview clear disappearing children helper once") {
        count(
            "private fun lockDownClearDisappearingChildren(",
        ) == 1 &&
            count("lockDownClearDisappearingChildren(") == 3
    }
    check("media webview clear disappearing children both paths") {
        count(
            "lockDownClearDisappearingChildren(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownClearDisappearingChildren(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview clear disappearing children before script") {
        val lock = src.indexOf(
            "lockDownClearDisappearingChildren(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview clear disappearing children transport pinned") {
        count(
            "lockDownCancelPendingInputEvents(transport)\n" +
                "                // M6 step 798:",
        ) == 1
    }
    check("media webview clear disappearing children after cancel pending") {
        count(
            "lockDownCancelPendingInputEvents(webView)\n" +
                "        // M6 step 798:",
        ) == 1 &&
            count(
                "lockDownCancelPendingInputEvents(transport)\n" +
                    "                // M6 step 798:",
            ) == 1
    }
    check("media webview clear disappearing children prior pins stand") {
        count("lockDownCancelPendingInputEvents(") == 3 &&
            count("lockDownCancelDragAndDrop(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview clear disappearing children no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

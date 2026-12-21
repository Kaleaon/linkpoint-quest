package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 666 (M6 step 612)
 * lives in its own file, like sections
 * 332-665. UNVERIFIED-ON-DEVICE.
 *
 * Survey: instance-state saving, the
 * remainder steps 591-611 left. View
 * state saving rode its default, so a
 * hierarchy state freeze could parcel
 * the media page's saved state (its
 * history) into the activity bundle —
 * a copy of where the wearer has been
 * on an object owner's page, kept by
 * a path nothing here ever restores.
 * lockDownStateSaving now pins it off
 * on the standing WebView and the
 * new-window transport; the page,
 * its history buttons and typing are
 * unchanged. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-STATE-SAVING.md.
 */
internal fun mediaWebViewStateSavingChecks(seed: File) {
    // --- 666. M6, media WebView state
    // saving lockdown, step 612
    // (docs/M6-MEDIA-WEBVIEW-STATE-SAVING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview state saving refused") {
        count("webView.isSaveEnabled = false") == 1
    }
    check("media webview state saving from parent refused") {
        count(
            "webView.isSaveFromParentEnabled = false",
        ) == 1
    }
    check("media webview state saving never allowed") {
        count("isSaveEnabled = true") == 0 &&
            count("isSaveFromParentEnabled = true") == 0
    }
    check("media webview state saving helper once") {
        count("private fun lockDownStateSaving(") == 1
    }
    check("media webview state saving both webviews") {
        count("lockDownStateSaving(webView)") == 1 &&
            count("lockDownStateSaving(transport)") == 1
    }
    check("media webview state saving before script") {
        val lock = src.indexOf(
            "lockDownStateSaving(webView)\n" +
                "        // M6 step 613:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview state saving transport pinned") {
        count(
            "lockDownStateSaving(transport)\n" +
                "                // M6 step 613:",
        ) == 1
    }
    check("media webview state saving prior pins stand") {
        count("lockDownFocusHighlight(webView)") == 1 &&
            count("lockDownFocusHighlight(transport)") == 1 &&
            count("settings.javaScriptEnabled = true") == 1 &&
            count("WebView(context)") == 2 &&
            count(".saveState(") == 0 &&
            count(".restoreState(") == 0
    }
}

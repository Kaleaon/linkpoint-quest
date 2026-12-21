package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 656 (M6 step 602)
 * lives in its own file, like sections
 * 332-655. UNVERIFIED-ON-DEVICE.
 *
 * Survey: text-selection action mode,
 * the remainder step 598 left. That step
 * refused long-press, but selection can
 * still be reached (double-tap word
 * select, keyboard selection in a
 * field), and its flat action mode
 * offers Share / Web Search / Process
 * Text — flat chrome the wearer cannot
 * dismiss, and a path for page or typed
 * text to leave to other apps.
 * lockDownActionModeMenu now pins every
 * action-mode menu item off (the stub
 * has no MENU_ITEM_ALL; Share, Web
 * Search and Process Text are the whole
 * set) on the standing WebView and the
 * new-window transport; selection, taps,
 * drag and typing unchanged.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-ACTION-MODE.md.
 */
internal fun mediaWebViewActionModeChecks(seed: File) {
    // --- 656. M6, media WebView action
    // mode lockdown, step 602
    // (docs/M6-MEDIA-WEBVIEW-ACTION-MODE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview action mode items disabled") {
        count("disabledActionModeMenuItems =") == 1 &&
            count("WebSettings.MENU_ITEM_SHARE") == 1
    }
    check("media webview action mode all three items") {
        count("WebSettings.MENU_ITEM_WEB_SEARCH") == 1 &&
            count("WebSettings.MENU_ITEM_PROCESS_TEXT") == 1
    }
    check("media webview action mode never none") {
        count("MENU_ITEM_NONE") == 0 &&
            count("MENU_ITEM_ALL") == 1
    }
    check("media webview action mode helper once") {
        count("private fun lockDownActionModeMenu(") == 1
    }
    check("media webview action mode both webviews") {
        count("lockDownActionModeMenu(webView)") == 1 &&
            count("lockDownActionModeMenu(transport)") == 1
    }
    check("media webview action mode before script") {
        val lock = src.indexOf(
            "lockDownActionModeMenu(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview action mode prior pins stand") {
        count("lockDownLongPress(webView)") == 1 &&
            count("lockDownContentCapture(webView)") == 1 &&
            count("lockDownContentCapture(transport)") == 1
    }
    check("media webview action mode script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1 &&
            count("WebView(context)") == 2
    }
}

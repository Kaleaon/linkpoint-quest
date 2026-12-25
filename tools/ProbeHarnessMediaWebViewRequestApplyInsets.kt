package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 864 (M6 step 810)
 * lives in its own file, like sections
 * 332-863. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset insets state. A
 * fresh WebView has no pending
 * insets dispatch and no state is
 * ever restored here, but
 * requestApplyInsets was unset
 * anywhere in the media source
 * (0 hits in app/src, tools, docs),
 * so nothing refused a preset
 * insets state the wearer never
 * chose; the invalidate pin (809)
 * only marks the view dirty for
 * redraw and did not cover insets.
 * lockDownRequestApplyInsets
 * requests insets application
 * before any page loads on the
 * standing WebView path and the
 * new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-REQUEST-APPLY-INSETS.md.
 */
internal fun mediaWebViewRequestApplyInsetsChecks(
    seed: File,
) {
    // --- 864. M6, media WebView
    // request apply insets lockdown,
    // step 810
    // (docs/M6-MEDIA-WEBVIEW-REQUEST-APPLY-INSETS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview request apply insets pinned") {
        count(".requestApplyInsets()") == 1 &&
            count("requestApplyInsets(") == 1
    }
    check("media webview request apply insets helper once") {
        count(
            "private fun lockDownRequestApplyInsets(",
        ) == 1 &&
            count("lockDownRequestApplyInsets(") == 3
    }
    check("media webview request apply insets both paths") {
        count(
            "lockDownRequestApplyInsets(webView)\n" +
                "        // M6 step 811:",
        ) == 1 &&
            count(
                "lockDownRequestApplyInsets(transport)\n" +
                    "                // M6 step 811:",
            ) == 1
    }
    check("media webview request apply insets before script") {
        val lock = src.indexOf(
            "lockDownRequestApplyInsets(webView)\n" +
                "        // M6 step 811:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview request apply insets transport pinned") {
        count(
            "lockDownInvalidate(transport)\n" +
                "                // M6 step 810:",
        ) == 1
    }
    check("media webview request apply insets after invalidate") {
        count(
            "lockDownInvalidate(webView)\n" +
                "        // M6 step 810:",
        ) == 1 &&
            count(
                "lockDownInvalidate(transport)\n" +
                    "                // M6 step 810:",
            ) == 1
    }
    check("media webview request apply insets prior pins stand") {
        count("lockDownInvalidate(") == 3 &&
            count("lockDownPostInvalidate(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview request apply insets no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

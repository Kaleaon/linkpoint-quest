package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 836 (M6 step 782)
 * lives in its own file, like sections
 * 332-835. UNVERIFIED-ON-DEVICE.
 *
 * Survey: relative padding. It was
 * unset anywhere in the media source
 * (0 hits for PaddingRelative), so
 * nothing refused a preset start/end
 * relative padding the wearer never
 * chose; the first-party cookie pin
 * (781) and the absolute padding pin
 * did not cover it. (Over-scroll mode
 * was surveyed first and rejected:
 * step 599 already pins
 * OVER_SCROLL_NEVER in property form.)
 * lockDownPaddingRelative pins it to
 * zero on every side (the platform
 * default, matching the absolute pin)
 * on the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-PADDING-RELATIVE.md.
 */
internal fun mediaWebViewPaddingRelativeChecks(
    seed: File,
) {
    // --- 836. M6, media WebView relative
    // padding lockdown, step 782
    // (docs/M6-MEDIA-WEBVIEW-PADDING-
    // RELATIVE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview padding relative pinned") {
        count(".setPaddingRelative(") == 1 &&
            count("setPadding(0, 0, 0, 0)") == 1
    }
    check("media webview padding relative helper once") {
        count(
            "private fun lockDownPaddingRelative(",
        ) == 1 &&
            count("lockDownPaddingRelative(") == 3
    }
    check("media webview padding relative both paths") {
        count(
            "lockDownPaddingRelative(webView)\n" +
                "        // M6 step 783:",
        ) == 1 &&
            count(
                "lockDownPaddingRelative(transport)\n" +
                    "                // M6 step 783:",
            ) == 1
    }
    check("media webview padding relative before script") {
        val lock = src.indexOf(
            "lockDownPaddingRelative(webView)\n" +
                "        // M6 step 783:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview padding relative transport pinned") {
        count(
            "lockDownAcceptCookie()\n" +
                "                // M6 step 782:",
        ) == 1
    }
    check("media webview padding relative after accept cookie") {
        count(
            "lockDownAcceptCookie()\n" +
                "        // M6 step 782:",
        ) == 1 &&
            count(
                "lockDownAcceptCookie()\n" +
                    "                // M6 step 782:",
            ) == 1
    }
    check("media webview padding relative prior pins stand") {
        count("lockDownAcceptCookie()") == 3 &&
            count("lockDownFileSchemeCookies()") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview padding relative script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

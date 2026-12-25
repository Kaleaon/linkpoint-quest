package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 878 (M6 step 824)
 * lives in its own file, like sections
 * 332-877. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset disallow-intercept
 * flag. A fresh WebView has no parent
 * and no state is ever restored here,
 * but requestDisallowInterceptTouchEvent
 * was unset anywhere in the media
 * source (0 hits in app/src, tools,
 * docs), so nothing refused a preset
 * flag the wearer never chose; the
 * hover pin (823) only covers hover,
 * not touch interception.
 * lockDownRequestDisallowInterceptTouchEvent
 * requests false before any page loads
 * on the standing WebView path and the
 * new-window transport path
 * (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-REQUEST-DISALLOW-INTERCEPT-TOUCH-EVENT.md.
 */
internal fun mediaWebViewRequestDisallowInterceptTouchEventChecks(
    seed: File,
) {
    // --- 878. M6, media WebView
    // request disallow intercept touch
    // event lockdown, step 824
    // (docs/M6-MEDIA-WEBVIEW-REQUEST-DISALLOW-INTERCEPT-TOUCH-EVENT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview disallow intercept pinned") {
        count(".requestDisallowInterceptTouchEvent(") == 1 &&
            count("requestDisallowInterceptTouchEvent(") == 1
    }
    check("media webview disallow intercept helper once") {
        count(
            "private fun lockDownRequestDisallowInterceptTouchEvent(",
        ) == 1 &&
            count("lockDownRequestDisallowInterceptTouchEvent(") == 3
    }
    check("media webview disallow intercept both paths") {
        count(
            "lockDownRequestDisallowInterceptTouchEvent(webView)\n" +
                "        // M6 step 825:",
        ) == 1 &&
            count(
                "lockDownRequestDisallowInterceptTouchEvent(transport)\n" +
                    "                // M6 step 825:",
            ) == 1
    }
    check("media webview disallow intercept before script") {
        val lock = src.indexOf(
            "lockDownRequestDisallowInterceptTouchEvent(webView)\n" +
                "        // M6 step 825:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview disallow intercept transport pinned") {
        count(
            "lockDownOnHoverChanged(transport)\n" +
                "                // M6 step 824:",
        ) == 1
    }
    check("media webview disallow intercept after hover") {
        count(
            "lockDownOnHoverChanged(webView)\n" +
                "        // M6 step 824:",
        ) == 1 &&
            count(
                "lockDownOnHoverChanged(transport)\n" +
                    "                // M6 step 824:",
            ) == 1
    }
    check("media webview disallow intercept prior pins stand") {
        count("lockDownOnHoverChanged(") == 3 &&
            count("lockDownDispatchDrawableHotspotChanged(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview disallow intercept no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

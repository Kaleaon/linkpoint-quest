package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 839 (M6 step 785)
 * lives in its own file, like sections
 * 332-838. UNVERIFIED-ON-DEVICE.
 *
 * Survey: WebView tracing. The public
 * setter surface of View, ViewGroup,
 * WebView, WebSettings and
 * CookieManager in android-34 is
 * exhausted bar rejected / Joe's-call
 * items, so the adjacent app-global
 * TracingController was checked: it
 * was unset anywhere in the media
 * source (0 hits for TracingController
 * and isTracing), so nothing refused
 * a preset tracing session the wearer
 * never chose; the safe browsing
 * whitelist pin (784) did not cover
 * it. lockDownTracing pins it off
 * (the platform default) on the
 * standing WebView path and the
 * new-window transport path
 * (app-global, idempotent).
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-TRACING.md.
 */
internal fun mediaWebViewTracingChecks(
    seed: File,
) {
    // --- 839. M6, media WebView tracing
    // lockdown, step 785
    // (docs/M6-MEDIA-WEBVIEW-TRACING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview tracing pinned") {
        count("TracingController") == 2 &&
            count(
                "TracingController.getInstance()",
            ) == 1 &&
            count("controller.isTracing") == 1
    }
    check("media webview tracing helper once") {
        count(
            "private fun lockDownTracing(",
        ) == 1 &&
            count("lockDownTracing()") == 3
    }
    check("media webview tracing both paths") {
        count(
            "lockDownTracing()\n" +
                "        // M6 step 786:",
        ) == 1 &&
            count(
                "lockDownTracing()\n" +
                    "                // M6 step 786:",
            ) == 1
    }
    check("media webview tracing before script") {
        val lock = src.indexOf(
            "lockDownTracing()\n" +
                "        // M6 step 786:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview tracing transport pinned") {
        count(
            "lockDownSafeBrowsingWhitelist()\n" +
                "                // M6 step 785:",
        ) == 1
    }
    check("media webview tracing after whitelist") {
        count(
            "lockDownSafeBrowsingWhitelist()\n" +
                "        // M6 step 785:",
        ) == 1 &&
            count(
                "lockDownSafeBrowsingWhitelist()\n" +
                    "                // M6 step 785:",
            ) == 1
    }
    check("media webview tracing prior pins stand") {
        count("lockDownSafeBrowsingWhitelist()") == 3 &&
            count("lockDownBackgroundColor(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview tracing script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}

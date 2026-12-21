package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 663 (M6 step 609)
 * lives in its own file, like sections
 * 332-662. UNVERIFIED-ON-DEVICE.
 *
 * Survey: web-contents debugging, the
 * remainder steps 591-608 left. Those
 * steps pinned the page's and the
 * service worker's platform defaults,
 * but the app-global
 * setWebContentsDebuggingEnabled switch
 * rode its default: one static flip
 * anywhere in the app would make every
 * object-owner media page — including
 * what the wearer types into it —
 * inspectable over the DevTools
 * protocol. lockDownWebContentsDebugging
 * now pins it off, before script is
 * enabled on the standing WebView and
 * on the new-window transport
 * (idempotent; the two media WebViews
 * are this app's only WebViews).
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-DEBUGGING.md.
 */
internal fun mediaWebViewDebuggingChecks(seed: File) {
    // --- 663. M6, media WebView
    // web-contents debugging lockdown,
    // step 609
    // (docs/M6-MEDIA-WEBVIEW-DEBUGGING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview debugging refused") {
        count(
            "WebView.setWebContentsDebuggingEnabled(false)",
        ) == 1
    }
    check("media webview debugging never allowed") {
        count("setWebContentsDebuggingEnabled(true)") == 0
    }
    check("media webview debugging helper once") {
        count(
            "private fun lockDownWebContentsDebugging()",
        ) == 1
    }
    check("media webview debugging both webviews") {
        count("lockDownWebContentsDebugging()") == 3
    }
    check("media webview debugging before script") {
        val lock = src.indexOf(
            "lockDownWebContentsDebugging()\n" +
                "        // M6 step 610:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview debugging transport pinned") {
        count(
            "lockDownWebContentsDebugging()\n" +
                "                // M6 step 610:",
        ) == 1
    }
    check("media webview debugging prior pins stand") {
        count("lockDownServiceWorker()") == 3 &&
            count("lockDownDarkening(webView)") == 1 &&
            count("lockDownDarkening(transport)") == 1 &&
            count("lockDownLocalAccess(webView)") == 1
    }
    check("media webview debugging script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1 &&
            count("WebView(context)") == 2 &&
            count("blockNetworkLoads") == 0
    }
}

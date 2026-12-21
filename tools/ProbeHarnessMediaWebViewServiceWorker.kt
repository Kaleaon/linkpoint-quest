package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 662 (M6 step 608)
 * lives in its own file, like sections
 * 332-661. UNVERIFIED-ON-DEVICE.
 *
 * Survey: service-worker settings, the
 * remainder steps 591/595/607 left.
 * Steps 591/595 pinned file/content
 * access and the HTTP cache off on
 * the page, but a service worker a
 * media page registers runs under its
 * own platform settings object
 * (ServiceWorkerWebSettings, reached
 * through the app-global
 * ServiceWorkerController), which
 * rode its defaults. lockDownServiceWorker
 * now pins the worker settings to
 * match, before script is enabled on
 * the standing WebView and on the
 * new-window transport (idempotent;
 * the two media WebViews are this
 * app's only WebViews). Shell-owned,
 * no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-SERVICE-WORKER.md.
 */
internal fun mediaWebViewServiceWorkerChecks(seed: File) {
    // --- 662. M6, media WebView service
    // worker lockdown, step 608
    // (docs/M6-MEDIA-WEBVIEW-SERVICE-WORKER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview service worker local access refused") {
        count("swSettings.allowFileAccess = false") == 1 &&
            count("swSettings.allowContentAccess = false") == 1
    }
    check("media webview service worker cache refused") {
        count("swSettings.cacheMode =") == 1 &&
            count("WebSettings.LOAD_NO_CACHE") == 2
    }
    check("media webview service worker never allowed") {
        count("swSettings.allowFileAccess = true") == 0 &&
            count("swSettings.allowContentAccess = true") == 0 &&
            count("LOAD_DEFAULT") == 0 &&
            count("LOAD_CACHE") == 0
    }
    check("media webview service worker helper once") {
        count("private fun lockDownServiceWorker()") == 1 &&
            count("ServiceWorkerController") == 2
    }
    check("media webview service worker both webviews") {
        count("lockDownServiceWorker()") == 3
    }
    check("media webview service worker before script") {
        val lock = src.indexOf(
            "lockDownServiceWorker()\n" +
                "        webView.settings.javaScriptEnabled",
        )
        lock >= 0
    }
    check("media webview service worker prior pins stand") {
        count("lockDownDarkening(webView)") == 1 &&
            count("lockDownDarkening(transport)") == 1 &&
            count("lockDownLocalAccess(webView)") == 1 &&
            count("lockDownCache(webView)") == 1
    }
    check("media webview service worker script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1 &&
            count("WebView(context)") == 2 &&
            count("blockNetworkLoads") == 0
    }
}

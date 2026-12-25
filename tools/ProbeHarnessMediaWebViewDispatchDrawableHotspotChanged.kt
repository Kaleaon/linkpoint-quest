package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 876 (M6 step 822)
 * lives in its own file, like sections
 * 332-875. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset drawable hotspot.
 * A fresh WebView has no drawable
 * hotspot and no state is ever
 * restored here, but
 * dispatchDrawableHotspotChanged was
 * unset anywhere in the media source
 * (0 hits in app/src, tools, docs),
 * so nothing refused a preset
 * drawable hotspot the wearer never
 * chose; the pointer capture pin
 * (821) only covers captured-pointer
 * state, not the drawable hotspot.
 * lockDownDispatchDrawableHotspotChanged
 * dispatches the origin before any
 * page loads on the standing WebView
 * path and the new-window transport
 * path (idempotent). Shell-owned, no
 * SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-DISPATCH-DRAWABLE-HOTSPOT-CHANGED.md.
 */
internal fun mediaWebViewDispatchDrawableHotspotChangedChecks(
    seed: File,
) {
    // --- 876. M6, media WebView
    // dispatch drawable hotspot changed
    // lockdown, step 822
    // (docs/M6-MEDIA-WEBVIEW-DISPATCH-DRAWABLE-HOTSPOT-CHANGED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview dispatch drawable hotspot changed pinned") {
        count(".dispatchDrawableHotspotChanged(") == 1 &&
            count("dispatchDrawableHotspotChanged(") == 1
    }
    check("media webview dispatch drawable hotspot changed helper once") {
        count(
            "private fun lockDownDispatchDrawableHotspotChanged(",
        ) == 1 &&
            count("lockDownDispatchDrawableHotspotChanged(") == 3
    }
    check("media webview dispatch drawable hotspot changed both paths") {
        count(
            "lockDownDispatchDrawableHotspotChanged(webView)\n" +
                "        // M6 step 823:",
        ) == 1 &&
            count(
                "lockDownDispatchDrawableHotspotChanged(transport)\n" +
                    "                // M6 step 823:",
            ) == 1
    }
    check("media webview dispatch drawable hotspot changed before script") {
        val lock = src.indexOf(
            "lockDownDispatchDrawableHotspotChanged(webView)\n" +
                "        // M6 step 823:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview dispatch drawable hotspot changed transport pinned") {
        count(
            "lockDownDispatchPointerCaptureChanged(transport)\n" +
                "                // M6 step 822:",
        ) == 1
    }
    check("media webview dispatch drawable hotspot changed after pointer capture") {
        count(
            "lockDownDispatchPointerCaptureChanged(webView)\n" +
                "        // M6 step 822:",
        ) == 1 &&
            count(
                "lockDownDispatchPointerCaptureChanged(transport)\n" +
                    "                // M6 step 822:",
            ) == 1
    }
    check("media webview dispatch drawable hotspot changed prior pins stand") {
        count("lockDownDispatchPointerCaptureChanged(") == 3 &&
            count("lockDownRequestFitSystemWindows(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview dispatch drawable hotspot changed no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

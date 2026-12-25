package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 869 (M6 step 815)
 * lives in its own file, like sections
 * 332-868. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset scroll state. A
 * fresh WebView has no scroll in
 * flight and no state is ever
 * restored here, but computeScroll
 * was unset anywhere in the media
 * source (0 hits in app/src, tools,
 * docs), so nothing refused a preset
 * scroll state the wearer never
 * chose; the post invalidate delayed
 * pin (814) only covers delayed
 * redraw, not scroll computation.
 * lockDownComputeScroll computes it
 * before any page loads on the
 * standing WebView path and the
 * new-window transport path
 * (idempotent). Shell-owned, no
 * SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-COMPUTE-SCROLL.md.
 */
internal fun mediaWebViewComputeScrollChecks(
    seed: File,
) {
    // --- 869. M6, media WebView
    // compute scroll lockdown,
    // step 815
    // (docs/M6-MEDIA-WEBVIEW-COMPUTE-SCROLL.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview compute scroll pinned") {
        count(".computeScroll()") == 1 &&
            count("computeScroll(") == 1
    }
    check("media webview compute scroll helper once") {
        count(
            "private fun lockDownComputeScroll(",
        ) == 1 &&
            count("lockDownComputeScroll(") == 3
    }
    check("media webview compute scroll both paths") {
        count(
            "lockDownComputeScroll(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownComputeScroll(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview compute scroll before script") {
        val lock = src.indexOf(
            "lockDownComputeScroll(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview compute scroll transport pinned") {
        count(
            "lockDownPostInvalidateDelayed(transport)\n" +
                "                // M6 step 815:",
        ) == 1
    }
    check("media webview compute scroll after post invalidate delayed") {
        count(
            "lockDownPostInvalidateDelayed(webView)\n" +
                "        // M6 step 815:",
        ) == 1 &&
            count(
                "lockDownPostInvalidateDelayed(transport)\n" +
                    "                // M6 step 815:",
            ) == 1
    }
    check("media webview compute scroll prior pins stand") {
        count("lockDownPostInvalidateDelayed(") == 3 &&
            count("lockDownPostOnAnimation(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview compute scroll no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}

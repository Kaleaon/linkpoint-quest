package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaDownloadRefusal
import app.linkpoint.quest.session.mediaDownloadRefusal
import app.linkpoint.quest.session.mediaDownloadStatusLine
import java.io.File

/**
 * ProbeHarness section 474 (M6 step 420)
 * lives in its own file, like sections
 * 332-473. UNVERIFIED-ON-DEVICE.
 *
 * Media downloads refused and reported:
 * the pure classification/status rules
 * plus platform/activity pins (a real
 * download listener, no DownloadManager,
 * no sim navigation from the refusal).
 * No check claims a WebView ran.
 * Docs: docs/M6-MEDIA-DOWNLOAD.md.
 */
internal fun mediaDownloadChecks(seed: File) {
    // --- 474. M6, media download, step 420
    // (docs/M6-MEDIA-DOWNLOAD.md).
    check("http/https downloads are unsupported, refused") {
        mediaDownloadRefusal(
            "https://media.example/file.zip",
        ) == MediaDownloadRefusal.UNSUPPORTED &&
            mediaDownloadRefusal(
                " http://media.example/a.pdf ",
            ) == MediaDownloadRefusal.UNSUPPORTED &&
            mediaDownloadRefusal(
                "HTTPS://media.example/a.pdf",
            ) == MediaDownloadRefusal.UNSUPPORTED
    }
    check("blob/data downloads are unsupported, refused") {
        mediaDownloadRefusal("blob:https://x/1") ==
            MediaDownloadRefusal.UNSUPPORTED &&
            mediaDownloadRefusal(
                "data:application/octet-stream;base64,AA==",
            ) == MediaDownloadRefusal.UNSUPPORTED
    }
    check("blank and other schemes are blocked whole") {
        mediaDownloadRefusal(null) ==
            MediaDownloadRefusal.INVALID &&
            mediaDownloadRefusal("  ") ==
            MediaDownloadRefusal.INVALID &&
            mediaDownloadRefusal("file:///etc/passwd") ==
            MediaDownloadRefusal.INVALID &&
            mediaDownloadRefusal("intent://x") ==
            MediaDownloadRefusal.INVALID &&
            mediaDownloadRefusal("javascript:alert(1)") ==
            MediaDownloadRefusal.INVALID
    }
    check("object status line names face, never the URL") {
        mediaDownloadStatusLine(
            2, objectMedia = true,
            MediaDownloadRefusal.UNSUPPORTED,
        ) == "FACE 2 DOWNLOAD REFUSED" &&
            mediaDownloadStatusLine(
                0, objectMedia = true,
                MediaDownloadRefusal.INVALID,
            ) == "FACE 0 DOWNLOAD BLOCKED"
    }
    check("parcel status line names itself, no face") {
        mediaDownloadStatusLine(
            0, objectMedia = false,
            MediaDownloadRefusal.UNSUPPORTED,
        ) == "PARCEL DOWNLOAD REFUSED" &&
            mediaDownloadStatusLine(
                0, objectMedia = false,
                MediaDownloadRefusal.INVALID,
            ) == "PARCEL DOWNLOAD BLOCKED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform installs a download listener") {
        platform.contains("setDownloadListener") &&
            platform.contains("onDownload(") &&
            platform.contains("mediaDownloadRefusal(url)")
    }
    check("platform downloads nothing, opens nothing") {
        !platform.contains("DownloadManager") &&
            !platform.contains("ACTION_VIEW") &&
            !platform.contains("contentDisposition")
    }
    check("stale decoder reports no download") {
        platform.contains(
            "if (!current(decoder)) " +
                "return@setDownloadListener",
        )
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity wires and reports the refusal") {
        activity.contains("onDownload = {") &&
            activity.contains("onMediaDownload(") &&
            activity.contains("mediaDownloadRefusal(")
    }
    check("refusal handler never navigates the sim") {
        val handler = activity.substringAfter(
            "private fun onMediaDownload(",
        ).substringBefore(
            "Drop the media keyboard",
        )
        handler.isNotEmpty() &&
            !handler.contains("navigateMedia") &&
            !handler.contains("candidateUrl!!") &&
            handler.contains("mediaControlsStatus = line") &&
            handler.contains("touchStatus = line")
    }
}

package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaDispositionProber
import app.linkpoint.quest.session.MediaDownloadRefusal
import app.linkpoint.quest.session.MediaHeadDisposition
import app.linkpoint.quest.session.MediaProbedNavigation
import app.linkpoint.quest.session.mediaDispositionIsAttachment
import app.linkpoint.quest.session.mediaDownloadStatusLine
import app.linkpoint.quest.session.mediaLinkProbeOwed
import app.linkpoint.quest.session.mediaProbedNavigation
import java.io.File

/**
 * ProbeHarness section 477 (M6 step 423)
 * lives in its own file, like sections
 * 332-476. UNVERIFIED-ON-DEVICE.
 *
 * Plain object-media link clicks are
 * HEAD-probed for Content-Disposition
 * before they report to the session
 * gate: an attachment refuses through
 * step 420's download refusal (load
 * never proceeds, sim never told),
 * inline/absent and a failed probe
 * report exactly as before, and parcel
 * media is not probed (its attachment
 * reaches step 420's listener). The
 * network is faked through the prober
 * seam; no check claims a real HEAD
 * or a WebView ran.
 * Docs: docs/M6-MEDIA-LINK-PROBE.md.
 */
internal fun mediaLinkProbeChecks(seed: File) {
    // --- 477. M6, media link probe, step 423
    // (docs/M6-MEDIA-LINK-PROBE.md).
    check("attachment disposition token is a download") {
        mediaDispositionIsAttachment("attachment") &&
            mediaDispositionIsAttachment(
                "attachment; filename=\"file.zip\"",
            ) &&
            mediaDispositionIsAttachment(
                " Attachment ; filename*=UTF-8''a.pdf",
            ) &&
            mediaDispositionIsAttachment("ATTACHMENT")
    }
    check("inline, absent and garbage are not downloads") {
        !mediaDispositionIsAttachment("inline") &&
            !mediaDispositionIsAttachment(
                "inline; filename=\"page.html\"",
            ) &&
            !mediaDispositionIsAttachment(null) &&
            !mediaDispositionIsAttachment("") &&
            !mediaDispositionIsAttachment("  ") &&
            !mediaDispositionIsAttachment("form-data") &&
            !mediaDispositionIsAttachment("attachments")
    }
    check("file name parameter never decides") {
        !mediaDispositionIsAttachment(
            "inline; filename=\"attachment.zip\"",
        ) &&
            mediaDispositionIsAttachment(
                "attachment; filename=\"page.html\"",
            )
    }
    check("attachment refuses as a download") {
        mediaProbedNavigation(
            MediaHeadDisposition.ATTACHMENT,
        ) == MediaProbedNavigation.REFUSE_AS_DOWNLOAD
    }
    check("inline and failed probe report as before") {
        mediaProbedNavigation(
            MediaHeadDisposition.INLINE_OR_ABSENT,
        ) == MediaProbedNavigation.REPORT_TO_SESSION &&
            mediaProbedNavigation(
                MediaHeadDisposition.PROBE_FAILED,
            ) == MediaProbedNavigation.REPORT_TO_SESSION
    }
    check("probe owed for object http/https candidates") {
        mediaLinkProbeOwed(
            objectMedia = true,
            "https://media.example/file.zip",
        ) &&
            mediaLinkProbeOwed(
                objectMedia = true,
                " http://media.example/page ",
            ) &&
            mediaLinkProbeOwed(
                objectMedia = true,
                "HTTPS://media.example/page",
            )
    }
    check("parcel and other schemes owe no probe") {
        !mediaLinkProbeOwed(
            objectMedia = false,
            "https://media.example/file.zip",
        ) &&
            !mediaLinkProbeOwed(
                objectMedia = true, "mailto:a@example",
            ) &&
            !mediaLinkProbeOwed(objectMedia = true, null) &&
            !mediaLinkProbeOwed(objectMedia = true, "  ")
    }
    check("refusal reuses step 420 line, never the URL") {
        mediaDownloadStatusLine(
            3, objectMedia = true,
            MediaDownloadRefusal.UNSUPPORTED,
        ) == "FACE 3 DOWNLOAD REFUSED"
    }
    check("disposition prober seam answers or fails") {
        val prober = MediaDispositionProber { url ->
            when {
                url.contains("zip") ->
                    MediaHeadDisposition.ATTACHMENT
                url.contains("page") ->
                    MediaHeadDisposition.INLINE_OR_ABSENT
                else -> MediaHeadDisposition.PROBE_FAILED
            }
        }
        prober.headDisposition(
            "https://m.example/file.zip",
        ) == MediaHeadDisposition.ATTACHMENT &&
            prober.headDisposition(
                "https://m.example/page",
            ) == MediaHeadDisposition.INLINE_OR_ABSENT &&
            prober.headDisposition(
                "https://m.example/gone",
            ) == MediaHeadDisposition.PROBE_FAILED
    }
    val probe = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/session/" +
            "MediaHeadProbe.kt",
    ).readText()
    check("url prober HEADs disposition, bounded, no body") {
        probe.contains("MediaDispositionProber") &&
            probe.contains("\"Content-Disposition\"") &&
            probe.contains("requestMethod = \"HEAD\"") &&
            probe.contains("instanceFollowRedirects = true") &&
            probe.contains("connectTimeout = timeoutMs") &&
            probe.contains("readTimeout = timeoutMs") &&
            probe.contains("PROBE_FAILED") &&
            !probe.contains("inputStream")
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform probes before reporting, refuses attachment") {
        val body = platform.substringAfter(
            "private fun probeThenReport(",
        ).substringBefore("private fun postCapture(")
        platform.contains("probeThenReport(\n") &&
            body.isNotEmpty() &&
            body.contains("mediaLinkProbeOwed(") &&
            body.contains("headDisposition(candidateUrl)") &&
            body.contains("REFUSE_AS_DOWNLOAD") &&
            body.contains("onDownload(") &&
            body.contains("REPORT_TO_SESSION") &&
            body.contains("onPageNavigation(") &&
            !body.contains("navigateMedia") &&
            !platform.contains("DownloadManager")
    }
    check("stale, superseded and paused answers move nothing") {
        val body = platform.substringAfter(
            "private fun probeThenReport(",
        ).substringBefore("private fun postCapture(")
        body.contains("if (!current(decoder)) return@post") &&
            body.contains("decoder.linkProbeCandidate !=") &&
            body.contains("paused = decoder.paused") &&
            body.contains("isDaemon = true")
    }
    check("page-start escape still reports unprobed") {
        val started = platform.substringAfter(
            "override fun onPageStarted(",
        ).substringBefore("override fun onPageFinished(")
        started.isNotEmpty() &&
            started.contains("onPageNavigation(") &&
            !started.contains("probeThenReport(")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity refusal and navigation wiring stands") {
        activity.contains("onDownload = {") &&
            activity.contains("onMediaDownload(") &&
            activity.contains("onPageNavigation = {") &&
            activity.contains("onMediaPageNavigation(")
    }
}

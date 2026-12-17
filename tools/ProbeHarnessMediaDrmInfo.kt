package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaDrmInfo
import app.linkpoint.quest.session.mediaDrmInfo
import app.linkpoint.quest.session.mediaDrmInfoStatusLine
import java.io.File

/**
 * ProbeHarness section 518 (M6 step 464)
 * lives in its own file, like sections
 * 332-517. UNVERIFIED-ON-DEVICE.
 *
 * A VIDEO decoder's DRM-info call is
 * reported on the wearer's status line
 * the first time a decoder is told;
 * repeats stay silent, the info the
 * call carries is never read, no DRM
 * preparation is started, and the
 * decoder is not stopped. No check
 * claims a player ran. Docs:
 * docs/M6-MEDIA-DRM-INFO.md.
 */
internal fun mediaDrmInfoChecks(seed: File) {
    // --- 518. M6, media DRM info,
    // step 464
    // (docs/M6-MEDIA-DRM-INFO.md).
    check("first DRM info reported both kinds") {
        mediaDrmInfo(false, true, false) ==
            MediaDrmInfo.REPORTED &&
            mediaDrmInfo(false, false, false) ==
                MediaDrmInfo.REPORTED
    }
    check("repeat DRM info stays silent") {
        mediaDrmInfo(true, true, false) ==
            MediaDrmInfo.IGNORED &&
            mediaDrmInfo(true, false, false) ==
                MediaDrmInfo.IGNORED
    }
    check("paused and kind change nothing") {
        mediaDrmInfo(false, true, true) ==
            MediaDrmInfo.REPORTED &&
            mediaDrmInfo(false, false, true) ==
                MediaDrmInfo.REPORTED &&
            mediaDrmInfo(true, true, true) ==
                MediaDrmInfo.IGNORED &&
            mediaDrmInfo(true, false, true) ==
                MediaDrmInfo.IGNORED
    }
    check("DRM info lines name face and parcel") {
        mediaDrmInfoStatusLine(
            2, true, MediaDrmInfo.REPORTED,
        ) == "FACE 2 DRM INFO" &&
            mediaDrmInfoStatusLine(
                0, true, MediaDrmInfo.REPORTED,
            ) == "FACE 0 DRM INFO" &&
            mediaDrmInfoStatusLine(
                0, false, MediaDrmInfo.REPORTED,
            ) == "PARCEL DRM INFO"
    }
    check("ignored DRM info has no line") {
        mediaDrmInfoStatusLine(
            2, true, MediaDrmInfo.IGNORED,
        ) == "" &&
            mediaDrmInfoStatusLine(
                0, false, MediaDrmInfo.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports first current only") {
        val body = platform.substringAfter(
            "player.setOnDrmInfoListener",
        ).substringBefore(
            "player.addOnRoutingChangedListener",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("mediaDrmInfo(") &&
            body.contains(
                "MediaDrmInfo.REPORTED",
            ) &&
            body.contains("drmInfoReported") &&
            body.contains("onDrmInfo(")
    }
    check("DRM info never read, none prepared") {
        val body = platform.substringAfter(
            "player.setOnDrmInfoListener",
        ).substringBefore(
            "player.addOnRoutingChangedListener",
        )
        body.contains("{ _, _ ->") &&
            !body.contains("getSupportedSchemes") &&
            !body.contains("prepareDrm") &&
            !body.contains("getKeyRequest") &&
            !body.contains("provideKeyResponse") &&
            !body.contains(
                "setOnDrmPreparedListener",
            ) &&
            !body.contains("setOnDrmConfigHelper") &&
            !body.contains("Log")
    }
    check("decoder not stopped by DRM info") {
        val body = platform.substringAfter(
            "player.setOnDrmInfoListener",
        ).substringBefore(
            "player.addOnRoutingChangedListener",
        )
        !body.contains("fail(") &&
            !body.contains(".stop") &&
            !body.contains(".pause()") &&
            !body.contains(".reset") &&
            !body.contains(".release") &&
            !body.contains("seekTo")
    }
    check("exactly one DRM info listener") {
        platform.split(
            "setOnDrmInfoListener",
        ).size - 1 == 1 &&
            platform.split(
                "drmInfoReported",
            ).size - 1 == 3
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaDrmInfo(",
        ).substringBefore(
            "private fun onMediaRoutingChange(",
        )
        activity.contains("onDrmInfo = {") &&
            body.contains(
                "mediaDrmInfoStatusLine(",
            ) &&
            body.contains("mediaControlsStatus = line") &&
            body.contains(
                "mediaControlsStatusError = false",
            ) &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
    check("DRM info carries no media content") {
        val body = platform.substringAfter(
            "player.setOnDrmInfoListener",
        ).substringBefore(
            "player.addOnRoutingChangedListener",
        )
        !body.contains("url") &&
            !body.contains(" title") &&
            !body.contains("getTrackInfo") &&
            !body.contains("metrics")
    }
    check("info buffering error listeners stand") {
        platform.contains("setOnErrorListener") &&
            platform.contains("setOnInfoListener") &&
            platform.contains(
                "setOnBufferingUpdateListener",
            ) &&
            platform.contains("setOnPreparedListener") &&
            platform.contains("setOnCompletionListener") &&
            platform.contains(
                "addOnRoutingChangedListener",
            )
    }
    check("DRM info listener before prepare") {
        platform.indexOf(
            "player.setOnDrmInfoListener",
        ) in 0 until platform.indexOf(
            "player.prepareAsync()",
        )
    }
}

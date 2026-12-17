package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaTimedMetadata
import app.linkpoint.quest.session.mediaTimedMetadata
import app.linkpoint.quest.session.mediaTimedMetadataStatusLine
import java.io.File

/**
 * ProbeHarness section 514 (M6 step 460)
 * lives in its own file, like sections
 * 332-513. UNVERIFIED-ON-DEVICE.
 *
 * A VIDEO decoder's timed-metadata call is
 * reported on the wearer's status line
 * the first time a decoder is told;
 * repeats stay silent, the metadata
 * the call carries is never read, and
 * the decoder is not stopped. No check
 * claims a player ran. Docs:
 * docs/M6-MEDIA-TIMED-METADATA.md.
 */
internal fun mediaTimedMetadataChecks(seed: File) {
    // --- 514. M6, media timed metadata,
    // step 460 (docs/M6-MEDIA-
    // TIMED-METADATA.md).
    check("first timed metadata reported both kinds") {
        mediaTimedMetadata(false, true, false) ==
            MediaTimedMetadata.REPORTED &&
            mediaTimedMetadata(false, false, false) ==
                MediaTimedMetadata.REPORTED
    }
    check("repeat timed metadata stays silent") {
        mediaTimedMetadata(true, true, false) ==
            MediaTimedMetadata.IGNORED &&
            mediaTimedMetadata(true, false, false) ==
                MediaTimedMetadata.IGNORED
    }
    check("paused and kind change nothing") {
        mediaTimedMetadata(false, true, true) ==
            MediaTimedMetadata.REPORTED &&
            mediaTimedMetadata(false, false, true) ==
                MediaTimedMetadata.REPORTED &&
            mediaTimedMetadata(true, true, true) ==
                MediaTimedMetadata.IGNORED &&
            mediaTimedMetadata(true, false, true) ==
                MediaTimedMetadata.IGNORED
    }
    check("timed metadata lines name face and parcel") {
        mediaTimedMetadataStatusLine(
            2, true, MediaTimedMetadata.REPORTED,
        ) == "FACE 2 TIMED METADATA" &&
            mediaTimedMetadataStatusLine(
                0, true, MediaTimedMetadata.REPORTED,
            ) == "FACE 0 TIMED METADATA" &&
            mediaTimedMetadataStatusLine(
                0, false, MediaTimedMetadata.REPORTED,
            ) == "PARCEL TIMED METADATA"
    }
    check("ignored timed metadata has no line") {
        mediaTimedMetadataStatusLine(
            2, true, MediaTimedMetadata.IGNORED,
        ) == "" &&
            mediaTimedMetadataStatusLine(
                0, false, MediaTimedMetadata.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports first current only") {
        val body = platform.substringAfter(
            "player.setOnTimedMetaDataAvailableListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("mediaTimedMetadata(") &&
            body.contains(
                "MediaTimedMetadata.REPORTED",
            ) &&
            body.contains("timedMetadataReported") &&
            body.contains("onTimedMetadata(")
    }
    check("timed metadata never read") {
        val body = platform.substringAfter(
            "player.setOnTimedMetaDataAvailableListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.contains("{ _, _ ->") &&
            !body.contains("getMetaData") &&
            !body.contains("getTimestamp") &&
            !body.contains("Log")
    }
    check("decoder not stopped by timed metadata") {
        val body = platform.substringAfter(
            "player.setOnTimedMetaDataAvailableListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        !body.contains("fail(") &&
            !body.contains(".stop") &&
            !body.contains(".pause()") &&
            !body.contains(".reset") &&
            !body.contains(".release") &&
            !body.contains("seekTo")
    }
    check("exactly one timed metadata listener") {
        platform.split(
            "setOnTimedMetaDataAvailableListener",
        ).size - 1 == 1 &&
            platform.split(
                "timedMetadataReported",
            ).size - 1 == 3
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaTimedMetadata(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onTimedMetadata = {") &&
            body.contains(
                "mediaTimedMetadataStatusLine(",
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
    check("timed metadata carries no media content") {
        val body = platform.substringAfter(
            "player.setOnTimedMetaDataAvailableListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        !body.contains("url") &&
            !body.contains("title") &&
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
            platform.contains("setOnCompletionListener")
    }
    check("timed metadata listener before prepare") {
        platform.indexOf(
            "player.setOnTimedMetaDataAvailableListener",
        ) in 0 until platform.indexOf(
            "player.prepareAsync()",
        )
    }
}

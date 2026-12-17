package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaRoutingChange
import app.linkpoint.quest.session.mediaRoutingChange
import app.linkpoint.quest.session.mediaRoutingChangeStatusLine
import java.io.File

/**
 * ProbeHarness section 517 (M6 step 463)
 * lives in its own file, like sections
 * 332-516. UNVERIFIED-ON-DEVICE.
 *
 * A VIDEO decoder's routing-change call
 * is reported on the wearer's status
 * line the first time a decoder is
 * told; repeats stay silent, the router
 * the call carries is never read, and
 * the decoder is not stopped. No check
 * claims a player ran. Docs:
 * docs/M6-MEDIA-ROUTING-CHANGE.md.
 */
internal fun mediaRoutingChangeChecks(seed: File) {
    // --- 517. M6, media routing
    // change, step 463
    // (docs/M6-MEDIA-ROUTING-
    // CHANGE.md).
    check("first routing change reported both kinds") {
        mediaRoutingChange(false, true, false) ==
            MediaRoutingChange.REPORTED &&
            mediaRoutingChange(false, false, false) ==
                MediaRoutingChange.REPORTED
    }
    check("repeat routing change stays silent") {
        mediaRoutingChange(true, true, false) ==
            MediaRoutingChange.IGNORED &&
            mediaRoutingChange(true, false, false) ==
                MediaRoutingChange.IGNORED
    }
    check("paused and kind change nothing") {
        mediaRoutingChange(false, true, true) ==
            MediaRoutingChange.REPORTED &&
            mediaRoutingChange(false, false, true) ==
                MediaRoutingChange.REPORTED &&
            mediaRoutingChange(true, true, true) ==
                MediaRoutingChange.IGNORED &&
            mediaRoutingChange(true, false, true) ==
                MediaRoutingChange.IGNORED
    }
    check("routing lines name face and parcel") {
        mediaRoutingChangeStatusLine(
            2, true, MediaRoutingChange.REPORTED,
        ) == "FACE 2 ROUTING CHANGE" &&
            mediaRoutingChangeStatusLine(
                0, true, MediaRoutingChange.REPORTED,
            ) == "FACE 0 ROUTING CHANGE" &&
            mediaRoutingChangeStatusLine(
                0, false, MediaRoutingChange.REPORTED,
            ) == "PARCEL ROUTING CHANGE"
    }
    check("ignored routing change has no line") {
        mediaRoutingChangeStatusLine(
            2, true, MediaRoutingChange.IGNORED,
        ) == "" &&
            mediaRoutingChangeStatusLine(
                0, false, MediaRoutingChange.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports first current only") {
        val body = platform.substringAfter(
            "player.addOnRoutingChangedListener",
        ).substringBefore(
            "player.setOnSubtitleDataListener",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("mediaRoutingChange(") &&
            body.contains(
                "MediaRoutingChange.REPORTED",
            ) &&
            body.contains("routingChangeReported") &&
            body.contains("onRoutingChange(")
    }
    check("router never read") {
        val body = platform.substringAfter(
            "player.addOnRoutingChangedListener",
        ).substringBefore(
            "player.setOnSubtitleDataListener",
        )
        body.contains("({ _ ->") &&
            body.contains("}, null)") &&
            !body.contains("getRoutedDevice") &&
            !body.contains("setPreferredDevice") &&
            !body.contains("Log")
    }
    check("decoder not stopped by routing change") {
        val body = platform.substringAfter(
            "player.addOnRoutingChangedListener",
        ).substringBefore(
            "player.setOnSubtitleDataListener",
        )
        !body.contains("fail(") &&
            !body.contains(".stop") &&
            !body.contains(".pause()") &&
            !body.contains(".reset") &&
            !body.contains(".release") &&
            !body.contains("seekTo")
    }
    check("exactly one routing listener") {
        platform.split(
            "addOnRoutingChangedListener",
        ).size - 1 == 1 &&
            platform.split(
                "routingChangeReported",
            ).size - 1 == 3
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaRoutingChange(",
        ).substringBefore(
            "private fun onMediaTimeDiscontinuity(",
        )
        activity.contains("onRoutingChange = {") &&
            body.contains(
                "mediaRoutingChangeStatusLine(",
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
    check("routing carries no media content") {
        val body = platform.substringAfter(
            "player.addOnRoutingChangedListener",
        ).substringBefore(
            "player.setOnSubtitleDataListener",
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
            platform.contains("setOnCompletionListener")
    }
    check("routing listener before prepare") {
        platform.indexOf(
            "player.addOnRoutingChangedListener",
        ) in 0 until platform.indexOf(
            "player.prepareAsync()",
        )
    }
}

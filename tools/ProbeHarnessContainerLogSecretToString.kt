package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.session.RegionChange
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.xr.ScriptDialogEntry
import app.linkpoint.quest.xr.SitCamera
import app.linkpoint.quest.xr.SitPose
import app.linkpoint.quest.xr.TeleportLureEntry
import app.linkpoint.quest.xr.TeleportRequestEntry
import app.linkpoint.quest.xr.TeleportRetryRequest
import app.linkpoint.quest.xr.TeleportRetryState
import app.linkpoint.quest.xr.VrLureLog
import app.linkpoint.quest.xr.VrScriptDialogs
import app.linkpoint.quest.xr.VrSitState
import app.linkpoint.quest.xr.VrTeleportRequestLog
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 588 (M6 step 534)
 * lives in its own file, like sections
 * 332-587. UNVERIFIED-ON-DEVICE.
 *
 * The entry words hid their message text
 * (steps 503/505), but the log / queue /
 * state containers still used generated
 * toStrings and nested every entry whole
 * — sender, object and owner names, map
 * keys and all. The sit state printed
 * its full object ids beside the nested
 * sit camera, the teleport-retry state
 * nested the stored request whole, and
 * the two region Failed words printed
 * a reason that can carry grid /
 * simulator text (a kick reason).
 * Docs: docs/M6-CONTAINER-LOG-SECRET-TOSTRING.md.
 */
internal fun containerLogSecretToStringChecks(
    seed: File,
) {
    // --- 588. M6, container log secret
    // toString, step 534
    // (docs/M6-CONTAINER-LOG-SECRET-TOSTRING.md).
    val sessionId = UUID(0L, 534001L)
    val fromId = UUID(0L, 534002L)
    val lure = TeleportLureEntry(
        sessionId, fromId, "LureSender534",
        "lure-text-534",
    )
    check("lure log word hides entries, count stays") {
        val log = VrLureLog(
            mapOf(sessionId to lure), sessionId,
        )
        val word = log.toString()
        !word.contains("LureSender534") &&
            !word.contains("lure-text-534") &&
            word.contains("entries=<redacted:1>") &&
            word.contains("latestSessionId=$sessionId") &&
            word.contains("totalUnanswered=1") &&
            log.latestEntry == lure
    }
    val request = TeleportRequestEntry(
        fromId, "RequestSender534",
        "request-text-534",
    )
    check("request log word hides entries, count stays") {
        val log = VrTeleportRequestLog(
            mapOf(fromId to request), fromId,
        )
        val word = log.toString()
        !word.contains("RequestSender534") &&
            !word.contains("request-text-534") &&
            word.contains("entries=<redacted:1>") &&
            word.contains("latestFromId=$fromId") &&
            word.contains("totalUnanswered=1") &&
            log.latestEntry == request
    }
    val dialog = ScriptDialogEntry(
        UUID(0L, 534003L), "DialogObject534",
        "DialogOwner534", "dialog-text-534",
        channel = -534,
        buttons = listOf("button-534"),
        seq = 534L,
    )
    check("dialog queue word hides entries, count stays") {
        val queue = VrScriptDialogs(listOf(dialog))
        val word = queue.toString()
        !word.contains("DialogObject534") &&
            !word.contains("DialogOwner534") &&
            !word.contains("dialog-text-534") &&
            word == "VrScriptDialogs(entries=<redacted:1>)" &&
            queue.current == dialog
    }
    check("sit state word hides ids and camera, pose stays") {
        val sit = VrSitState(
            pose = SitPose.SITTING_OBJECT,
            sittingObjectId = UUID(0L, 534004L),
            sittingObjectLocalId = 534004L,
            touchedObjectId = UUID(0L, 534005L),
            touchedObjectLocalId = 534005L,
            confirmedPose = SitPose.SITTING_OBJECT,
            confirmedAtMs = 534006L,
            sitCamera = SitCamera(
                Vec3(534.25f, 0f, 0f),
                Vec3(0f, 534.5f, 0f),
                forceMouselook = true,
            ),
        )
        val word = sit.toString()
        !word.contains(
            "00000000-0000-0000-0000-0000000825f4",
        ) &&
            !word.contains("534.25") &&
            word.contains("pose=SITTING_OBJECT") &&
            word.contains("sittingObjectId=<redacted:true>") &&
            word.contains("sittingObjectLocalId=534004") &&
            word.contains("sitCamera=<redacted:true>") &&
            sit.sittingObjectId == UUID(0L, 534004L)
    }
    check("retry state word hides request, retries stay") {
        val retry = TeleportRetryState(
            lastRequest = TeleportRetryRequest.Landmark(
                UUID(0L, 534007L),
            ),
            retriesLeft = 1,
            retriedAtMs = 534008L,
            awaitingRetryStart = true,
        )
        val word = retry.toString()
        !word.contains("Landmark") &&
            word.contains("lastRequest=<redacted:true>") &&
            word.contains("retriesLeft=1") &&
            word.contains("awaitingRetryStart=true") &&
            retry.retryAvailable
    }
    check("connect Failed word hides reason, length stays") {
        val failed = RegionConnectResult.Failed(
            "kick-reason-534",
        )
        val word = failed.toString()
        !word.contains("kick-reason-534") &&
            word == "Failed(reason=<redacted:15>)" &&
            failed.reason == "kick-reason-534"
    }
    check("crossing Failed word hides reason, length stays") {
        val failed = RegionChange.Failed(
            "crossing-reason-534",
        )
        val word = failed.toString()
        !word.contains("crossing-reason-534") &&
            word == "Failed(reason=<redacted:19>)" &&
            failed.reason == "crossing-reason-534"
    }
    check("all seven overrides stand in source") {
        val base = "app/src/main/kotlin/app/linkpoint/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        // Lure / request logs: the entry word
        // plus the log. Script dialogs: entry,
        // answer, queue. Sit: camera + state.
        // Retry: location + state. Region
        // connect: facts, info, crossed facts,
        // queued re-enter, both Failed words.
        overrides(base + "quest/xr/VrTeleportLure.kt") == 2 &&
            overrides(
                base + "quest/xr/VrTeleportRequest.kt",
            ) == 3 &&
            overrides(base + "quest/xr/VrScriptDialog.kt") == 3 &&
            overrides(base + "quest/xr/VrSit.kt") == 2 &&
            overrides(
                base + "quest/xr/VrTeleportRetry.kt",
            ) == 2 &&
            overrides(
                base + "quest/session/RegionConnect.kt",
            ) == 6
    }
}

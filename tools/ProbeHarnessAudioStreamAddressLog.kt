package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.audioStreamErrorLog
import app.linkpoint.quest.xr.audioStreamOpenFailureLog
import java.io.File

/**
 * ProbeHarness section 541 (M6 step 487)
 * lives in its own file, like sections
 * 332-540. UNVERIFIED-ON-DEVICE.
 *
 * The ported StreamPlayer logged the
 * full parcel stream address on a
 * player error and on a failed open,
 * and surfaced the open exception's
 * message as the status word — text
 * that can carry the address itself.
 * Media addresses are compare-only
 * in this shell, never logged. The
 * pure log lines are built from the
 * error codes alone. No check claims
 * a stream played.
 * Docs: docs/M6-AUDIO-STREAM-ADDRESS-LOG.md.
 */
internal fun audioStreamAddressLogChecks(seed: File) {
    // --- 541. M6, audio stream address
    // never logged, step 487
    // (docs/M6-AUDIO-STREAM-ADDRESS-LOG.md).
    check("error log carries both codes") {
        audioStreamErrorLog(1, -1004) ==
            "Stream error 1/-1004"
    }
    check("error log is codes only, no address slot") {
        audioStreamErrorLog(100, 0) ==
            "Stream error 100/0" &&
            !audioStreamErrorLog(100, 0).contains("://")
    }
    check("negative and zero codes log verbatim") {
        audioStreamErrorLog(-38, -2147483648) ==
            "Stream error -38/-2147483648"
    }
    check("open failure line is fixed and address-free") {
        audioStreamOpenFailureLog() ==
            "Could not open the stream" &&
            !audioStreamOpenFailureLog().contains("://")
    }
    val source = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("no log line interpolates the address") {
        source.lines()
            .filter { it.contains("Log.") }
            .none { it.contains("address") }
    }
    check("no log line interpolates exception text") {
        source.lines()
            .filter { it.contains("Log.") }
            .none { it.contains("e.message") }
    }
    check("error listener logs through the pure rule") {
        val body = source.substringAfter(
            "m.setOnErrorListener",
        ).substringBefore("m.setOnSeekCompleteListener")
        body.contains(
            "Log.w(TAG, audioStreamErrorLog(what, extra))",
        )
    }
    check("failed open logs through the pure rule") {
        val body = source.substringAfter(
            "} catch (e: Exception) {",
        ).substringBefore("private fun callbackStands")
        body.contains(
            "Log.w(TAG, audioStreamOpenFailureLog())",
        )
    }
    check("status word is the fixed line, not e.message") {
        source.contains(
            "set(StreamStatus.ERROR, audioStreamOpenFailureLog())",
        ) && !source.contains("e.message")
    }
    check("address still reaches the player itself") {
        source.contains("m.setDataSource(address)")
    }
    check("both pure rules are imported") {
        source.contains(
            "import app.linkpoint.quest.xr.audioStreamErrorLog",
        ) && source.contains(
            "import app.linkpoint.quest.xr." +
                "audioStreamOpenFailureLog",
        )
    }
    check("the rules are pure in the parcel music file") {
        val rule = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrParcelMusic.kt",
        ).readText()
        rule.contains("fun audioStreamErrorLog(") &&
            rule.contains("fun audioStreamOpenFailureLog()")
    }
    check("seam records the divergence and new blob") {
        val seam = File(seed, "docs/SEAM.md").readText()
        seam.contains("M6 step 487") &&
            seam.contains("address-never-logged")
    }
}

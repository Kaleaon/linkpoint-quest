package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.RingerModeState
import app.linkpoint.quest.audio.ringerModeIsWarning
import app.linkpoint.quest.audio.ringerModeLoopLine
import app.linkpoint.quest.audio.ringerModeState
import app.linkpoint.quest.audio.ringerModeStatusWord
import java.io.File

/**
 * ProbeHarness section 991 (M6 step 937)
 * lives in its own file, like sections
 * 332-990. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-936 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard and
 * do-not-disturb; whether the
 * ringer mode lets ring and
 * notification sounds sound,
 * vibrate, or stay silent was
 * still unclaimed — nothing read
 * ringerMode or listened for
 * RINGER_MODE_CHANGED_ACTION, so
 * platform-silenced alerts had
 * no word for the cause, distinct
 * from volume (how loud) and DND
 * (whether interruptions may
 * sound at all). Fix: ringerMode
 * read at create, re-read on the
 * mode-changed broadcast and on
 * resume, flat status always names
 * it, in-world line speaks only
 * while silent/vibrate, unknown
 * never alarms and is not normal,
 * nothing gated and no
 * mode-setting ask. Shell-owned,
 * no SEAM, no wire, no permission.
 * Docs: docs/M6-RINGER-MODE-STATE.md.
 */
internal fun ringerModeStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val manifest = read(
        "app/src/main/AndroidManifest.xml",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/RingerModeState.kt",
    )

    // --- 991. M6, ringer mode state,
    // step 937
    // (docs/M6-RINGER-MODE-STATE.md).
    check("ringer mode state: doc exists") {
        File(
            seed,
            "docs/M6-RINGER-MODE-STATE.md",
        ).exists()
    }
    check("ringer mode state: reads classify") {
        ringerModeState(0) ==
            RingerModeState.SILENT &&
            ringerModeState(1) ==
            RingerModeState.VIBRATE &&
            ringerModeState(2) ==
            RingerModeState.NORMAL
    }
    check("ringer mode state: unread is unknown, not normal") {
        ringerModeState(null) ==
            RingerModeState.UNKNOWN &&
            ringerModeState(99) ==
            RingerModeState.UNKNOWN &&
            ringerModeState(-1) ==
            RingerModeState.UNKNOWN &&
            ringerModeState(null) !=
            RingerModeState.NORMAL
    }
    check("ringer mode state: warning only silent/vibrate") {
        !ringerModeIsWarning(
            RingerModeState.UNKNOWN,
        ) &&
            !ringerModeIsWarning(
                RingerModeState.NORMAL,
            ) &&
            ringerModeIsWarning(
                RingerModeState.SILENT,
            ) &&
            ringerModeIsWarning(
                RingerModeState.VIBRATE,
            )
    }
    check("ringer mode state: flat word names state") {
        ringerModeStatusWord(
            RingerModeState.UNKNOWN,
        ) == "unknown" &&
            ringerModeStatusWord(
                RingerModeState.SILENT,
            ) == "silent" &&
            ringerModeStatusWord(
                RingerModeState.VIBRATE,
            ) == "vibrate" &&
            ringerModeStatusWord(
                RingerModeState.NORMAL,
            ) == "normal"
    }
    check("ringer mode state: loop line speaks only silent/vibrate") {
        ringerModeLoopLine(
            RingerModeState.UNKNOWN,
        ) == "" &&
            ringerModeLoopLine(
                RingerModeState.NORMAL,
            ) == "" &&
            ringerModeLoopLine(
                RingerModeState.SILENT,
            ) == " — RINGER SILENT" &&
            ringerModeLoopLine(
                RingerModeState.VIBRATE,
            ) == " — RINGER VIBRATE"
    }
    check("ringer mode state: initial read at create") {
        // UNKNOWN until a read lands;
        // the register stands after
        // the DND register, before
        // first render.
        activity.contains(
            "private var ringerModeStateValue: " +
                "RingerModeState =\n" +
                "        RingerModeState.UNKNOWN",
        ) &&
            activity.contains(
                "ringerMode",
            ) &&
            activity.substringAfter(
                "registerDoNotDisturbReceiver()\n" +
                    "        // M6 step 937",
            ).let { tail ->
                tail.indexOf(
                    "registerRingerModeReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("ringer mode state: broadcast and resume re-read") {
        activity.contains(
            "RINGER_MODE_CHANGED_ACTION",
        ) &&
            activity.contains(
                "unregisterRingerModeReceiver()",
            ) &&
            activity.substringAfter(
                "override fun onResume()",
            ).contains("applyRingerModeRead()")
    }
    check("ringer mode state: status lines carry it") {
        activity.contains("\"Ringer: \" +") &&
            activity.contains(
                "ringerModeStatusWord(",
            ) &&
            activity.contains(
                "ringerModeLoopLine(",
            )
    }
    check("ringer mode state: no permission, nothing gated") {
        !manifest.contains(
            "MODIFY_AUDIO_SETTINGS",
        ) &&
            !model.contains("import android") &&
            !activity.contains(
                "setRingerMode",
            )
    }
    check("ringer mode state: silent is not DND or volume") {
        // A silent ringer warns on
        // its own word even though DND
        // may be off and the volume up.
        ringerModeState(0) !=
            RingerModeState.NORMAL &&
            ringerModeLoopLine(
                ringerModeState(0),
            ) != ""
    }
    check("ringer mode state: each mode own word") {
        ringerModeLoopLine(
            RingerModeState.SILENT,
        ) != ringerModeLoopLine(
            RingerModeState.VIBRATE,
        ) &&
            ringerModeStatusWord(
                RingerModeState.SILENT,
            ) != ringerModeStatusWord(
                RingerModeState.VIBRATE,
            )
    }
    wifiStateChecks(seed)
}

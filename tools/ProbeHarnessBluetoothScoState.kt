package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.BluetoothScoState
import app.linkpoint.quest.audio.bluetoothScoIsWarning
import app.linkpoint.quest.audio.bluetoothScoLoopLine
import app.linkpoint.quest.audio.bluetoothScoState
import app.linkpoint.quest.audio.bluetoothScoStatusWord
import java.io.File

/**
 * ProbeHarness section 995 (M6 step 941)
 * lives in its own file, like sections
 * 332-994. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-940 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode,
 * Wi-Fi radio, microphone mute
 * and audio mode; whether voice
 * rides a Bluetooth SCO link was
 * still unclaimed — nothing read
 * isBluetoothScoOn, so a
 * narrowband call route degrading
 * voice had no word, distinct
 * from audio mode (who holds the
 * path), microphone mute (whether
 * voice leaves) and volume (how
 * loud). The Bluetooth radio
 * state was passed over: querying
 * the adapter needs the runtime
 * BLUETOOTH_CONNECT permission.
 * Fix: read at create, re-read on
 * ACTION_SCO_AUDIO_STATE_UPDATED
 * and on resume, flat status
 * always names it, in-world line
 * speaks only while on, unknown
 * never alarms and is not off,
 * nothing gated, no route-setting
 * ask, no permission or manifest
 * change. Shell-owned, no SEAM,
 * no wire. Docs:
 * docs/M6-BLUETOOTH-SCO-STATE.md.
 */
internal fun bluetoothScoStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/BluetoothScoState.kt",
    )

    // --- 995. M6, Bluetooth SCO state,
    // step 941
    // (docs/M6-BLUETOOTH-SCO-STATE.md).
    check("bluetooth sco: doc exists") {
        File(
            seed,
            "docs/M6-BLUETOOTH-SCO-STATE.md",
        ).exists()
    }
    check("bluetooth sco: reads classify") {
        bluetoothScoState(true) ==
            BluetoothScoState.ON &&
            bluetoothScoState(false) ==
            BluetoothScoState.OFF
    }
    check("bluetooth sco: unread is unknown, not off") {
        bluetoothScoState(null) ==
            BluetoothScoState.UNKNOWN &&
            bluetoothScoState(null) !=
            BluetoothScoState.OFF
    }
    check("bluetooth sco: warning only on") {
        !bluetoothScoIsWarning(
            BluetoothScoState.UNKNOWN,
        ) &&
            !bluetoothScoIsWarning(
                BluetoothScoState.OFF,
            ) &&
            bluetoothScoIsWarning(
                BluetoothScoState.ON,
            )
    }
    check("bluetooth sco: flat word names state") {
        bluetoothScoStatusWord(
            BluetoothScoState.UNKNOWN,
        ) == "unknown" &&
            bluetoothScoStatusWord(
                BluetoothScoState.ON,
            ) == "on" &&
            bluetoothScoStatusWord(
                BluetoothScoState.OFF,
            ) == "off"
    }
    check("bluetooth sco: loop line speaks only on") {
        bluetoothScoLoopLine(
            BluetoothScoState.UNKNOWN,
        ) == "" &&
            bluetoothScoLoopLine(
                BluetoothScoState.OFF,
            ) == "" &&
            bluetoothScoLoopLine(
                BluetoothScoState.ON,
            ) == " — BLUETOOTH SCO ON"
    }
    check("bluetooth sco: initial read at create") {
        // UNKNOWN until a read lands;
        // the register stands after
        // the audio-mode read, before
        // first render.
        activity.contains(
            "private var bluetoothScoStateValue: " +
                "BluetoothScoState =\n" +
                "        BluetoothScoState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyAudioModeRead()\n" +
                    "        // M6 step 941",
            ).let { tail ->
                tail.indexOf(
                    "registerBluetoothScoReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("bluetooth sco: receiver, resume, unregister") {
        activity.contains(
            "ACTION_SCO_AUDIO_STATE_UPDATED",
        ) &&
            activity.substringAfter(
                "override fun onResume()",
            ).contains("applyBluetoothScoRead()") &&
            activity.contains(
                "unregisterBluetoothScoReceiver()",
            )
    }
    check("bluetooth sco: status lines carry it") {
        activity.contains("\"Bluetooth SCO: \" +") &&
            activity.contains(
                "bluetoothScoStatusWord(",
            ) &&
            activity.contains(
                "bluetoothScoLoopLine(",
            )
    }
    check("bluetooth sco: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "startBluetoothSco(",
            ) &&
            !activity.contains(
                "stopBluetoothSco(",
            ) &&
            !activity.contains(
                "setBluetoothScoOn(",
            )
    }
    check("bluetooth sco: route is not mode or mute") {
        // An SCO-held route warns on
        // its own word even though
        // mode, volume and microphone
        // may read fine.
        bluetoothScoState(true) !=
            BluetoothScoState.OFF &&
            bluetoothScoLoopLine(
                bluetoothScoState(true),
            ) != ""
    }
    check("bluetooth sco: each state own word") {
        bluetoothScoLoopLine(
            BluetoothScoState.ON,
        ) != bluetoothScoLoopLine(
            BluetoothScoState.OFF,
        ) &&
            bluetoothScoStatusWord(
                BluetoothScoState.OFF,
            ) != bluetoothScoStatusWord(
                BluetoothScoState.UNKNOWN,
            )
    }
    speakerphoneStateChecks(seed)
}

package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.BluetoothA2dpState
import app.linkpoint.quest.audio.bluetoothA2dpIsWarning
import app.linkpoint.quest.audio.bluetoothA2dpLoopLine
import app.linkpoint.quest.audio.bluetoothA2dpState
import app.linkpoint.quest.audio.bluetoothA2dpStatusWord
import java.io.File

/**
 * ProbeHarness section 997 (M6 step 943)
 * lives in its own file, like sections
 * 332-996. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-942 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode,
 * Wi-Fi radio, microphone mute,
 * audio mode, Bluetooth SCO and
 * speakerphone; whether media
 * audio routes over Bluetooth
 * A2DP was still unclaimed —
 * nothing read
 * isBluetoothA2dpOn, so world
 * sound playing into paired
 * headphones instead of the
 * headset speakers had no word,
 * distinct from SCO (voice
 * route), speakerphone (voice
 * out loud), audio mode (who
 * holds the path) and volume
 * (how loud). Sensor-privacy
 * passed over: its read is not
 * public API in android-34.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * profile broadcast sits behind
 * the runtime Bluetooth-connect
 * permission), flat status
 * always names it, in-world line
 * speaks only while on, unknown
 * never alarms and is not off,
 * nothing gated, no route-setting
 * ask, no permission or manifest
 * change. Shell-owned, no SEAM,
 * no wire. Docs:
 * docs/M6-BLUETOOTH-A2DP-STATE.md.
 */
internal fun bluetoothA2dpStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/BluetoothA2dpState.kt",
    )

    // --- 997. M6, Bluetooth A2DP state,
    // step 943
    // (docs/M6-BLUETOOTH-A2DP-STATE.md).
    check("bluetooth a2dp: doc exists") {
        File(
            seed,
            "docs/M6-BLUETOOTH-A2DP-STATE.md",
        ).exists()
    }
    check("bluetooth a2dp: reads classify") {
        bluetoothA2dpState(true) ==
            BluetoothA2dpState.ON &&
            bluetoothA2dpState(false) ==
            BluetoothA2dpState.OFF
    }
    check("bluetooth a2dp: unread is unknown, not off") {
        bluetoothA2dpState(null) ==
            BluetoothA2dpState.UNKNOWN &&
            bluetoothA2dpState(null) !=
            BluetoothA2dpState.OFF
    }
    check("bluetooth a2dp: warning only on") {
        !bluetoothA2dpIsWarning(
            BluetoothA2dpState.UNKNOWN,
        ) &&
            !bluetoothA2dpIsWarning(
                BluetoothA2dpState.OFF,
            ) &&
            bluetoothA2dpIsWarning(
                BluetoothA2dpState.ON,
            )
    }
    check("bluetooth a2dp: flat word names state") {
        bluetoothA2dpStatusWord(
            BluetoothA2dpState.UNKNOWN,
        ) == "unknown" &&
            bluetoothA2dpStatusWord(
                BluetoothA2dpState.ON,
            ) == "on" &&
            bluetoothA2dpStatusWord(
                BluetoothA2dpState.OFF,
            ) == "off"
    }
    check("bluetooth a2dp: loop line speaks only on") {
        bluetoothA2dpLoopLine(
            BluetoothA2dpState.UNKNOWN,
        ) == "" &&
            bluetoothA2dpLoopLine(
                BluetoothA2dpState.OFF,
            ) == "" &&
            bluetoothA2dpLoopLine(
                BluetoothA2dpState.ON,
            ) == " — BLUETOOTH A2DP ON"
    }
    check("bluetooth a2dp: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the speakerphone register,
        // before
        // first render.
        activity.contains(
            "private var bluetoothA2dpStateValue: " +
                "BluetoothA2dpState =\n" +
                "        BluetoothA2dpState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "registerSpeakerphoneReceiver()\n" +
                    "        // M6 step 943",
            ).let { tail ->
                tail.indexOf(
                    "applyBluetoothA2dpRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("bluetooth a2dp: resume re-read, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyBluetoothA2dpRead()") &&
            !activity.contains(
                "bluetoothA2dpReceiver",
            )
    }
    check("bluetooth a2dp: status lines carry it") {
        activity.contains("\"Bluetooth A2DP: \" +") &&
            activity.contains(
                "bluetoothA2dpStatusWord(",
            ) &&
            activity.contains(
                "bluetoothA2dpLoopLine(",
            )
    }
    check("bluetooth a2dp: pure model, nothing gated") {
        !model.contains("import android") &&
            !activity.contains(
                "setBluetoothA2dpOn(",
            )
    }
    check("bluetooth a2dp: route is not sco or speakerphone") {
        // An A2DP-held media route
        // warns on
        // its own word even though
        // SCO, speakerphone and
        // volume may read fine.
        bluetoothA2dpState(true) !=
            BluetoothA2dpState.OFF &&
            bluetoothA2dpLoopLine(
                bluetoothA2dpState(true),
            ) != ""
    }
    check("bluetooth a2dp: each state own word") {
        bluetoothA2dpLoopLine(
            BluetoothA2dpState.ON,
        ) != bluetoothA2dpLoopLine(
            BluetoothA2dpState.OFF,
        ) &&
            bluetoothA2dpStatusWord(
                BluetoothA2dpState.OFF,
            ) != bluetoothA2dpStatusWord(
                BluetoothA2dpState.UNKNOWN,
            )
    }
    streamMuteStateChecks(seed)
}

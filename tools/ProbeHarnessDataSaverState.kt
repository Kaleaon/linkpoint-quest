package app.linkpoint.quest.tools

import app.linkpoint.quest.network.DataSaverState
import app.linkpoint.quest.network.dataSaverIsWarning
import app.linkpoint.quest.network.dataSaverLoopLine
import app.linkpoint.quest.network.dataSaverState
import app.linkpoint.quest.network.dataSaverStatusWord
import java.io.File

/**
 * ProbeHarness section 985 (M6 step 931)
 * lives in its own file, like sections
 * 332-984. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-930 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle and
 * airplane mode; data saver was
 * still unclaimed — nothing read
 * the restrict-background status,
 * so online-but-restricted
 * background fetches stalled with
 * no word for the cause. Fix:
 * restrictBackgroundStatus read
 * at create, re-read on
 * ACTION_RESTRICT_BACKGROUND_CHANGED,
 * flat status always names it,
 * in-world line speaks only while
 * this app is actually restricted
 * (whitelisted does not warn),
 * unknown never alarms and is not
 * disabled, nothing gated and no
 * exemption ask claimed.
 * Shell-owned, no SEAM, no wire,
 * no permission.
 * Docs: docs/M6-DATA-SAVER-STATE.md.
 */
internal fun dataSaverStateChecks(seed: File) {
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
            "quest/network/DataSaverState.kt",
    )

    // --- 985. M6, data saver state,
    // step 931 (docs/M6-DATA-SAVER-STATE.md).
    check("data saver state: doc exists") {
        File(seed, "docs/M6-DATA-SAVER-STATE.md")
            .exists()
    }
    check("data saver state: reads classify") {
        dataSaverState(1) ==
            DataSaverState.DISABLED &&
            dataSaverState(2) ==
            DataSaverState.ENABLED &&
            dataSaverState(3) ==
            DataSaverState.WHITELISTED
    }
    check("data saver state: unread is unknown, not disabled") {
        dataSaverState(null) ==
            DataSaverState.UNKNOWN &&
            dataSaverState(0) ==
            DataSaverState.UNKNOWN &&
            dataSaverState(4) ==
            DataSaverState.UNKNOWN &&
            dataSaverState(null) !=
            DataSaverState.DISABLED
    }
    check("data saver state: warning only enabled") {
        !dataSaverIsWarning(DataSaverState.UNKNOWN) &&
            !dataSaverIsWarning(DataSaverState.DISABLED) &&
            !dataSaverIsWarning(DataSaverState.WHITELISTED) &&
            dataSaverIsWarning(DataSaverState.ENABLED)
    }
    check("data saver state: flat word names state") {
        dataSaverStatusWord(
            DataSaverState.UNKNOWN,
        ) == "unknown" &&
            dataSaverStatusWord(
                DataSaverState.DISABLED,
            ) == "off" &&
            dataSaverStatusWord(
                DataSaverState.ENABLED,
            ) == "on" &&
            dataSaverStatusWord(
                DataSaverState.WHITELISTED,
            ) == "whitelisted"
    }
    check("data saver state: loop line speaks only enabled") {
        dataSaverLoopLine(DataSaverState.UNKNOWN) ==
            "" &&
            dataSaverLoopLine(DataSaverState.DISABLED) ==
            "" &&
            dataSaverLoopLine(DataSaverState.WHITELISTED) ==
            "" &&
            dataSaverLoopLine(DataSaverState.ENABLED) ==
            " — DATA SAVER"
    }
    check("data saver state: initial read at create") {
        // UNKNOWN until a read lands;
        // the register stands after
        // airplane mode, before first
        // render.
        activity.contains(
            "private var dataSaverStateValue: " +
                "DataSaverState =\n" +
                "        DataSaverState.UNKNOWN",
        ) &&
            activity.contains("restrictBackgroundStatus") &&
            activity.substringAfter(
                "registerAirplaneModeReceiver()\n" +
                    "        // M6 step 931",
            ).let { tail ->
                tail.indexOf(
                    "registerDataSaverReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("data saver state: broadcast re-reads, destroy unregisters") {
        activity.contains(
            "ACTION_RESTRICT_BACKGROUND_CHANGED",
        ) &&
            activity.contains(
                "unregisterDataSaverReceiver()",
            ) &&
            activity.substringAfter(
                "private fun registerDataSaverReceiver()",
            ).substringBefore(
                "private fun unregisterDataSaverReceiver()",
            ).contains("applyDataSaverRead()")
    }
    check("data saver state: status lines carry data saver") {
        activity.contains("\"Data saver: \" +") &&
            activity.contains("dataSaverStatusWord(") &&
            activity.contains("dataSaverLoopLine(")
    }
    check("data saver state: no permission, nothing gated") {
        !manifest.contains("RESTRICT_BACKGROUND") &&
            !model.contains("import android") &&
            !activity.contains(
                "ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS",
            )
    }
    check("data saver state: whitelisted is not disabled") {
        // Saver on with this app
        // exempt is its own answer:
        // no warning, but not off.
        dataSaverState(3) !=
            DataSaverState.DISABLED &&
            dataSaverStatusWord(dataSaverState(3)) !=
            "off"
    }
    backgroundRestrictedStateChecks(seed)
}

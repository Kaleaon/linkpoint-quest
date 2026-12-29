package app.linkpoint.quest.tools

import app.linkpoint.quest.network.DataSaverState
import app.linkpoint.quest.network.dataSaverIsWarning
import app.linkpoint.quest.network.dataSaverLoopLine
import app.linkpoint.quest.network.dataSaverState
import app.linkpoint.quest.network.dataSaverStatusWord
import java.io.File

/**
 * ProbeHarness section 1038 (M6 step 984)
 * lives in its own file, like sections
 * 332-1037. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 983 surveyed the
 * remaining ConnectivityManager
 * getters; re-checking the claimed
 * ones against javap -constants
 * (android-34) found step 931's
 * data-saver mapping swapped:
 * RESTRICT_BACKGROUND_STATUS_
 * WHITELISTED is 2 and _ENABLED
 * is 3, but the model read 2 as
 * ENABLED and 3 as WHITELISTED.
 * So the in-world DATA SAVER
 * warning fired while this app
 * was exempt and stayed silent
 * while actually restricted —
 * exactly backwards.
 * Fix: 2 -> WHITELISTED,
 * 3 -> ENABLED in the pure model,
 * the step-931 harness pins and
 * doc corrected to match.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-DATA-SAVER-CONSTANTS-FIX.md.
 */
internal fun dataSaverConstantsFixChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/DataSaverState.kt",
    )
    val oldHarness = read(
        "tools/ProbeHarnessDataSaverState.kt",
    )
    val oldDoc = read("docs/M6-DATA-SAVER-STATE.md")

    // --- 1038. M6, data saver constants
    // fix, step 984
    // (docs/M6-DATA-SAVER-CONSTANTS-FIX.md).
    check("data saver fix: doc exists") {
        File(
            seed,
            "docs/M6-DATA-SAVER-CONSTANTS-FIX.md",
        ).exists()
    }
    check("data saver fix: disabled is 1") {
        dataSaverState(1) ==
            DataSaverState.DISABLED
    }
    check("data saver fix: whitelisted is 2") {
        dataSaverState(2) ==
            DataSaverState.WHITELISTED &&
            dataSaverState(2) !=
            DataSaverState.ENABLED
    }
    check("data saver fix: enabled is 3") {
        dataSaverState(3) ==
            DataSaverState.ENABLED &&
            dataSaverState(3) !=
            DataSaverState.WHITELISTED
    }
    check("data saver fix: unread unknown") {
        dataSaverState(null) ==
            DataSaverState.UNKNOWN &&
            dataSaverState(0) ==
            DataSaverState.UNKNOWN &&
            dataSaverState(4) ==
            DataSaverState.UNKNOWN
    }
    check("data saver fix: warning only restricted") {
        dataSaverIsWarning(dataSaverState(3)) &&
            !dataSaverIsWarning(dataSaverState(2)) &&
            !dataSaverIsWarning(dataSaverState(1)) &&
            !dataSaverIsWarning(dataSaverState(null))
    }
    check("data saver fix: loop line only restricted") {
        dataSaverLoopLine(dataSaverState(3)) ==
            " — DATA SAVER" &&
            dataSaverLoopLine(dataSaverState(2)) == "" &&
            dataSaverLoopLine(dataSaverState(1)) == ""
    }
    check("data saver fix: flat words follow raw") {
        dataSaverStatusWord(dataSaverState(1)) ==
            "off" &&
            dataSaverStatusWord(dataSaverState(2)) ==
            "whitelisted" &&
            dataSaverStatusWord(dataSaverState(3)) ==
            "on" &&
            dataSaverStatusWord(dataSaverState(null)) ==
            "unknown"
    }
    check("data saver fix: model names constants") {
        model.contains("2 whitelisted") &&
            model.contains("3 enabled") &&
            model.contains("corrected step") &&
            !model.contains("import android")
    }
    check("data saver fix: old pins corrected") {
        oldHarness.contains(
            "dataSaverState(2) ==\n" +
                "            DataSaverState.WHITELISTED",
        ) &&
            oldHarness.contains(
                "dataSaverState(3) ==\n" +
                    "            DataSaverState.ENABLED",
            )
    }
    check("data saver fix: old doc corrected") {
        oldDoc.contains("2 WHITELISTED") &&
            oldDoc.contains("3 ENABLED") &&
            oldDoc.contains("corrected step 984")
    }
    check("data saver fix: own words") {
        DataSaverState.entries
            .map { dataSaverStatusWord(it) }
            .distinct().size ==
            DataSaverState.entries.size
    }
    networkPreferenceStateChecks(seed)
}

package app.linkpoint.quest.tools

import app.linkpoint.quest.storage.STORAGE_CRITICAL_BYTES
import app.linkpoint.quest.storage.STORAGE_LOW_BYTES
import app.linkpoint.quest.storage.StorageState
import app.linkpoint.quest.storage.storageIsWarning
import app.linkpoint.quest.storage.storageLoopLine
import app.linkpoint.quest.storage.storageState
import app.linkpoint.quest.storage.storageStatusWord
import java.io.File

/**
 * ProbeHarness section 982 (M6 step 928)
 * lives in its own file, like sections
 * 332-981. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-927 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal and power-save;
 * device storage was still
 * unclaimed — nothing read usable
 * space, so a filling headset
 * failed texture/mesh/cache writes
 * silently. Fix: filesDir usable
 * space read at create and
 * refreshed onResume (space changes
 * while the wearer is in Horizon
 * settings), flat status always
 * names the free space, in-world
 * line speaks only low/critical,
 * unknown never alarms and is not
 * OK, nothing gated and no cache
 * purge claimed. Shell-owned, no
 * SEAM, no wire, no permission.
 * Docs: docs/M6-STORAGE-STATE.md.
 */
internal fun storageStateChecks(seed: File) {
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
            "quest/storage/StorageState.kt",
    )

    // --- 982. M6, device storage state,
    // step 928 (docs/M6-STORAGE-STATE.md).
    check("storage state: doc exists") {
        File(seed, "docs/M6-STORAGE-STATE.md")
            .exists()
    }
    check("storage state: thresholds classify") {
        STORAGE_CRITICAL_BYTES ==
            256L * 1024L * 1024L &&
            STORAGE_LOW_BYTES ==
            1024L * 1024L * 1024L &&
            storageState(STORAGE_LOW_BYTES) ==
            StorageState.OK &&
            storageState(STORAGE_LOW_BYTES - 1L) ==
            StorageState.LOW &&
            storageState(STORAGE_CRITICAL_BYTES) ==
            StorageState.LOW &&
            storageState(
                STORAGE_CRITICAL_BYTES - 1L,
            ) == StorageState.CRITICAL
    }
    check("storage state: full volume is critical") {
        // Zero is a real answer, not a
        // failed read.
        storageState(0L) == StorageState.CRITICAL
    }
    check("storage state: unread is unknown, not OK") {
        // A read that could not answer
        // is not evidence there is room;
        // a negative value is a broken
        // read, never a full volume.
        storageState(null) == StorageState.UNKNOWN &&
            storageState(null) != StorageState.OK &&
            storageState(-1L) == StorageState.UNKNOWN
    }
    check("storage state: warning only low/critical") {
        !storageIsWarning(StorageState.UNKNOWN) &&
            !storageIsWarning(StorageState.OK) &&
            storageIsWarning(StorageState.LOW) &&
            storageIsWarning(StorageState.CRITICAL)
    }
    check("storage state: flat word names free space") {
        storageStatusWord(
            StorageState.UNKNOWN, null,
        ) == "unknown" &&
            storageStatusWord(
                StorageState.OK,
                12L * 1024L * 1024L * 1024L +
                    375809638L,
            ) == "12.3 GB free" &&
            storageStatusWord(
                StorageState.LOW,
                512L * 1024L * 1024L,
            ) == "512 MB free" &&
            storageStatusWord(
                StorageState.CRITICAL, 0L,
            ) == "0 B free"
    }
    check("storage state: loop line speaks only low/critical") {
        storageLoopLine(StorageState.UNKNOWN) ==
            "" &&
            storageLoopLine(StorageState.OK) ==
            "" &&
            storageLoopLine(StorageState.LOW) ==
            " — STORAGE LOW" &&
            storageLoopLine(StorageState.CRITICAL) ==
            " — STORAGE CRITICAL"
    }
    check("storage state: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after
        // power-save, before first
        // render.
        activity.contains(
            "private var storageStateValue: " +
                "StorageState =\n" +
                "        StorageState.UNKNOWN",
        ) &&
            activity.contains("filesDir.usableSpace") &&
            activity.substringAfter(
                "registerPowerSaveReceiver()\n" +
                    "        // M6 step 928",
            ).let { tail ->
                tail.indexOf(
                    "applyStorageRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("storage state: refreshed on resume") {
        // Space changes while the
        // wearer is in Horizon settings
        // deleting apps; returning
        // re-reads it.
        activity.substringAfter(
            "override fun onResume()",
        ).substringBefore(
            "override fun onDestroy()",
        ).contains("applyStorageRead()") &&
            // Create + resume + the
            // definition: three mentions,
            // no polling loop.
            activity.split("applyStorageRead()")
                .size - 1 == 3
    }
    check("storage state: status lines carry storage") {
        activity.contains("\"Storage: \" +") &&
            activity.contains("storageStatusWord(") &&
            activity.contains("storageLoopLine(")
    }
    check("storage state: no permission, nothing gated") {
        !manifest.contains("STORAGE") &&
            // The decision half is pure:
            // no platform import, no
            // purge claim to make.
            !model.contains("import android") &&
            !activity.contains("StatFs") &&
            !activity.contains("deleteRecursively")
    }
    deviceIdleStateChecks(seed)
}

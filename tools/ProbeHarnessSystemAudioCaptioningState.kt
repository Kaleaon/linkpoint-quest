package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.SystemAudioCaptioningState
import app.linkpoint.quest.accessibility.systemAudioCaptioningIsNoted
import app.linkpoint.quest.accessibility.systemAudioCaptioningLoopLine
import app.linkpoint.quest.accessibility.systemAudioCaptioningState
import app.linkpoint.quest.accessibility.systemAudioCaptioningStatusWord
import java.io.File

/**
 * ProbeHarness section 1055 (M6 step 1001)
 * lives in its own file, like sections
 * 332-1054. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1000 read captioning
 * enabled and named the remaining
 * CaptioningManager getters next;
 * isSystemAudioCaptioningEnabled
 * (since API 33, above minSdk 29,
 * so guarded) was still unread; a
 * refused read, a missing service
 * or below API 33 is unknown,
 * never disabled; no state speaks
 * in-world.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-SYSTEM-AUDIO-CAPTIONING-STATE.md.
 */
internal fun systemAudioCaptioningStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/SystemAudioCaptioningState.kt",
    )

    // --- 1055. M6, system audio
    // captioning state, step 1001
    // (docs/M6-SYSTEM-AUDIO-CAPTIONING-STATE.md).
    check("system audio captioning: doc exists") {
        File(
            seed,
            "docs/M6-SYSTEM-AUDIO-CAPTIONING-STATE.md",
        ).exists()
    }
    check("system audio captioning: enabled") {
        systemAudioCaptioningState(true) ==
            SystemAudioCaptioningState.ENABLED
    }
    check("system audio captioning: disabled") {
        systemAudioCaptioningState(false) ==
            SystemAudioCaptioningState.DISABLED
    }
    check("system audio captioning: unread unknown") {
        systemAudioCaptioningState(null) ==
            SystemAudioCaptioningState.UNKNOWN &&
            systemAudioCaptioningState(null) !=
            SystemAudioCaptioningState.DISABLED
    }
    check("system audio captioning: noted set") {
        SystemAudioCaptioningState.entries.filter {
            systemAudioCaptioningIsNoted(it)
        } == emptyList<SystemAudioCaptioningState>()
    }
    check("system audio captioning: flat word") {
        systemAudioCaptioningStatusWord(
            SystemAudioCaptioningState.UNKNOWN,
        ) == "unknown" &&
            systemAudioCaptioningStatusWord(
                SystemAudioCaptioningState.ENABLED,
            ) == "enabled" &&
            systemAudioCaptioningStatusWord(
                SystemAudioCaptioningState.DISABLED,
            ) == "disabled"
    }
    check("system audio captioning: loop line") {
        SystemAudioCaptioningState.entries.all {
            systemAudioCaptioningLoopLine(it) == ""
        }
    }
    check("system audio captioning: initial read") {
        activity.contains(
            "SystemAudioCaptioningState =\n" +
                "        SystemAudioCaptioningState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyCaptioningEnabledRead()\n" +
                    "        // M6 step 1001",
            ).let { tail ->
                tail.indexOf(
                    "applySystemAudioCaptioningRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("system audio captioning: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applySystemAudioCaptioningRead()",
        ) &&
            !activity.contains(
                "systemAudioCaptioningListener",
            )
    }
    check("system audio captioning: status lines") {
        activity.contains(
            "\"System audio captioning: \" +",
        ) &&
            activity.contains(
                "systemAudioCaptioningStatusWord(",
            ) &&
            activity.contains(
                "systemAudioCaptioningLoopLine(",
            )
    }
    check("system audio captioning: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "isSystemAudioCaptioningEnabled",
            ) &&
            activity.contains(
                "Build.VERSION.SDK_INT >= 33",
            )
    }
    check("system audio captioning: own words") {
        SystemAudioCaptioningState.entries
            .map { systemAudioCaptioningStatusWord(it) }
            .distinct().size ==
            SystemAudioCaptioningState.entries.size
    }
    systemAudioCaptioningUiStateChecks(seed)
}

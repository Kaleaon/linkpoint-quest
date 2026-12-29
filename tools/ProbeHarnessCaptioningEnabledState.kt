package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.CaptioningEnabledState
import app.linkpoint.quest.accessibility.captioningEnabledIsNoted
import app.linkpoint.quest.accessibility.captioningEnabledLoopLine
import app.linkpoint.quest.accessibility.captioningEnabledState
import app.linkpoint.quest.accessibility.captioningEnabledStatusWord
import java.io.File

/**
 * ProbeHarness section 1054 (M6 step 1000)
 * lives in its own file, like sections
 * 332-1053. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 999 exhausted the
 * AccessibilityManager surface
 * except service lists, unread
 * by design; CaptioningManager
 * isEnabled (since API 19,
 * below minSdk 29, so no
 * guard) was still unread; a
 * refused read or a missing
 * service is unknown, never
 * disabled; no state speaks
 * in-world.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-CAPTIONING-ENABLED-STATE.md.
 */
internal fun captioningEnabledStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/CaptioningEnabledState.kt",
    )

    // --- 1054. M6, captioning
    // enabled state, step 1000
    // (docs/M6-CAPTIONING-ENABLED-STATE.md).
    check("captioning: doc exists") {
        File(
            seed,
            "docs/M6-CAPTIONING-ENABLED-STATE.md",
        ).exists()
    }
    check("captioning: enabled") {
        captioningEnabledState(true) ==
            CaptioningEnabledState.ENABLED
    }
    check("captioning: disabled") {
        captioningEnabledState(false) ==
            CaptioningEnabledState.DISABLED
    }
    check("captioning: unread unknown") {
        captioningEnabledState(null) ==
            CaptioningEnabledState.UNKNOWN &&
            captioningEnabledState(null) !=
            CaptioningEnabledState.DISABLED
    }
    check("captioning: noted set") {
        CaptioningEnabledState.entries.filter {
            captioningEnabledIsNoted(it)
        } == emptyList<CaptioningEnabledState>()
    }
    check("captioning: flat word") {
        captioningEnabledStatusWord(
            CaptioningEnabledState.UNKNOWN,
        ) == "unknown" &&
            captioningEnabledStatusWord(
                CaptioningEnabledState.ENABLED,
            ) == "enabled" &&
            captioningEnabledStatusWord(
                CaptioningEnabledState.DISABLED,
            ) == "disabled"
    }
    check("captioning: loop line") {
        CaptioningEnabledState.entries.all {
            captioningEnabledLoopLine(it) == ""
        }
    }
    check("captioning: initial read") {
        activity.contains(
            "CaptioningEnabledState =\n" +
                "        CaptioningEnabledState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyAccessibilityToolRequestRead()\n" +
                    "        // M6 step 1000",
            ).let { tail ->
                tail.indexOf(
                    "applyCaptioningEnabledRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("captioning: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyCaptioningEnabledRead()",
        ) &&
            !activity.contains(
                "captioningEnabledListener",
            )
    }
    check("captioning: status lines") {
        activity.contains(
            "\"Captioning: \" +",
        ) &&
            activity.contains(
                "captioningEnabledStatusWord(",
            ) &&
            activity.contains(
                "captioningEnabledLoopLine(",
            )
    }
    check("captioning: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "Context.CAPTIONING_SERVICE",
            ) &&
            activity.contains(
                "as? CaptioningManager",
            )
    }
    check("captioning: own words") {
        CaptioningEnabledState.entries
            .map { captioningEnabledStatusWord(it) }
            .distinct().size ==
            CaptioningEnabledState.entries.size
    }
    systemAudioCaptioningStateChecks(seed)
}

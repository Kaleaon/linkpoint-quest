package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.CallCaptioningState
import app.linkpoint.quest.accessibility.callCaptioningIsNoted
import app.linkpoint.quest.accessibility.callCaptioningLoopLine
import app.linkpoint.quest.accessibility.callCaptioningState
import app.linkpoint.quest.accessibility.callCaptioningStatusWord
import java.io.File

/**
 * ProbeHarness section 1057 (M6 step 1003)
 * lives in its own file, like sections
 * 332-1056. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1002 read system
 * audio captioning UI and named the
 * remaining CaptioningManager
 * getters next;
 * isCallCaptioningEnabled (since
 * API 33, above minSdk 29, so
 * guarded) was still unread; a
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
 * Docs: docs/M6-CALL-CAPTIONING-STATE.md.
 */
internal fun callCaptioningStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/CallCaptioningState.kt",
    )

    // --- 1057. M6, call captioning
    // state, step 1003
    // (docs/M6-CALL-CAPTIONING-STATE.md).
    check("call captioning: doc exists") {
        File(
            seed,
            "docs/M6-CALL-CAPTIONING-STATE.md",
        ).exists()
    }
    check("call captioning: enabled") {
        callCaptioningState(true) ==
            CallCaptioningState.ENABLED
    }
    check("call captioning: disabled") {
        callCaptioningState(false) ==
            CallCaptioningState.DISABLED
    }
    check("call captioning: unread unknown") {
        callCaptioningState(null) ==
            CallCaptioningState.UNKNOWN &&
            callCaptioningState(null) !=
            CallCaptioningState.DISABLED
    }
    check("call captioning: noted set") {
        CallCaptioningState.entries.filter {
            callCaptioningIsNoted(it)
        } == emptyList<CallCaptioningState>()
    }
    check("call captioning: flat word") {
        callCaptioningStatusWord(
            CallCaptioningState.UNKNOWN,
        ) == "unknown" &&
            callCaptioningStatusWord(
                CallCaptioningState.ENABLED,
            ) == "enabled" &&
            callCaptioningStatusWord(
                CallCaptioningState.DISABLED,
            ) == "disabled"
    }
    check("call captioning: loop line") {
        CallCaptioningState.entries.all {
            callCaptioningLoopLine(it) == ""
        }
    }
    check("call captioning: initial read") {
        activity.contains(
            "CallCaptioningState =\n" +
                "        CallCaptioningState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applySystemAudioCaptioningUiRead()\n" +
                    "        // M6 step 1003",
            ).let { tail ->
                tail.indexOf(
                    "applyCallCaptioningRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("call captioning: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyCallCaptioningRead()",
        ) &&
            !activity.contains(
                "callCaptioningListener",
            )
    }
    check("call captioning: status lines") {
        activity.contains(
            "\"Call captioning: \" +",
        ) &&
            activity.contains(
                "callCaptioningStatusWord(",
            ) &&
            activity.contains(
                "callCaptioningLoopLine(",
            )
    }
    check("call captioning: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "isCallCaptioningEnabled",
            ) &&
            activity.contains(
                "Build.VERSION.SDK_INT >= 33",
            )
    }
    check("call captioning: own words") {
        CallCaptioningState.entries
            .map { callCaptioningStatusWord(it) }
            .distinct().size ==
            CallCaptioningState.entries.size
    }
    locationServicesStateChecks(seed)
}

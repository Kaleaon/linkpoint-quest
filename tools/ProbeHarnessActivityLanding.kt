package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 923 (M6 step 869)
 * lives in its own file, like sections
 * 332-922. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 868's candidate — the
 * activity's transient state across
 * re-login (follow / sit target /
 * mediaTap / mediaTouch / walk-to-sit).
 * Most already clear: follow + walk-
 * to-sit on fresh login, Exit VR and
 * region change; sit pose/target/status
 * on fresh login and Exit VR; the touch
 * result on fresh login. The real set:
 * the media hold's two local ids cleared
 * only on release, so a hold ended by
 * re-login or Exit VR left the old
 * region's numbering judging the next
 * login's objects. Fix: both ids clear
 * on fresh login and Exit VR, and Exit
 * VR cancels the standing session's
 * page touch. Shell-owned, no SEAM.
 * Docs: docs/M6-ACTIVITY-LANDING.md.
 */
internal fun activityLandingChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val session = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "session/ViewerSession.kt",
    ).readText()

    // --- 923. M6, activity landing, step 869
    // (docs/M6-ACTIVITY-LANDING.md).
    check("activity landing: doc referenced") {
        activity.contains("M6-ACTIVITY-LANDING")
    }
    check("activity landing: fresh login clears media ids") {
        activity.contains(
            "touchStatus = \"\"\n" +
                "                        mediaTapLocalId = null\n" +
                "                        mediaTouchLocalId = null",
        )
    }
    check("activity landing: exit VR cancels + clears") {
        activity.contains(
            "viewerSession?.endMediaTouch(cancel = true)\n" +
                "                    mediaTapLocalId = null\n" +
                "                    mediaTouchLocalId = null",
        )
    }
    check("activity landing: grab overwrite stands") {
        activity.contains("mediaTapLocalId = if (") &&
            activity.contains("mediaTouchLocalId = if (")
    }
    check("activity landing: release clear stands") {
        activity.contains(
            "val mediaTap = mediaTapLocalId == event.hit.localId\n" +
                "                mediaTapLocalId = null",
        ) && activity.contains(
            "mediaTouchLocalId == event.hit.localId\n" +
                "                mediaTouchLocalId = null",
        )
    }
    check("activity landing: disconnect cancel stands") {
        session.contains("endMediaTouch(cancel = true)") &&
            activity.contains("viewerSession?.disconnect()")
    }
    check("activity landing: follow clear stands") {
        activity.contains(
            "followState = FollowState.IDLE\n" +
                "                        followControl = null\n" +
                "                        followWaiting = false\n" +
                "                        followRunning = false\n" +
                "                        cancelWalkToSit()",
        )
    }
    check("activity landing: walk-to-sit clear stands") {
        activity.contains(
            "private fun cancelWalkToSit() {\n" +
                "        walkToSitState = null\n" +
                "        walkToSitWaiting = false\n" +
                "        walkToSitRunning = false\n" +
                "    }",
        )
    }
    check("activity landing: sit clear stands") {
        activity.contains(
            "sitOpen = false\n" +
                "                        sitState = VrSitState.EMPTY\n" +
                "                        sitStatus = \"\"",
        ) && activity.contains("sitState = VrSitState.EMPTY")
    }
    check("activity landing: exit VR follow clear stands") {
        activity.contains(
            "followState = FollowState.IDLE\n" +
                "                    followControl = null\n" +
                "                    followWaiting = false\n" +
                "                    followRunning = false\n" +
                "                    cancelWalkToSit()",
        )
    }
}

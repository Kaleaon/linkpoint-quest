package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.SitCamera
import app.linkpoint.quest.xr.SitPose
import app.linkpoint.quest.xr.VrSitState
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 924 (M6 step 870)
 * lives in its own file, like sections
 * 332-923. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 869's candidate — the
 * same transient family across region
 * change / kick / teleport arrival
 * within one login. Follow + walk-to-
 * sit already cleared on all three;
 * sitState, sitStatus, touchStatus and
 * the media ids cleared on none, so
 * the old region's local-id numbering
 * judged the new region's objects.
 * Wider: the teleport-retry return leg
 * cleared none either, the kick never
 * cancelled the session's page touch,
 * and the connect's staged sit pulse /
 * pending sit target survived a
 * re-enter's direct circuit close. A
 * crossing keeps the seat pose (a
 * vehicle can carry it); teleport /
 * kick / failed / retry keep nothing.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-REGION-TRANSIENT.md.
 */
internal fun regionTransientChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val connect = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "session/RegionConnect.kt",
    ).readText()
    val session = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "session/ViewerSession.kt",
    ).readText()

    // --- 924. M6, region transient, step 870
    // (docs/M6-REGION-TRANSIENT.md).
    check("region transient: doc referenced") {
        activity.contains("M6-REGION-TRANSIENT") &&
            connect.contains("M6-REGION-TRANSIENT")
    }
    check("region transient: helper clears whole family") {
        activity.contains(
            "private fun clearRegionTransientState(nextSitState: VrSitState) {\n" +
                "        sitState = nextSitState\n" +
                "        sitStatus = \"\"\n" +
                "        sitStatusError = false\n" +
                "        touchStatus = \"\"\n" +
                "        viewerSession?.endMediaTouch(cancel = true)\n" +
                "        mediaTapLocalId = null\n" +
                "        mediaTouchLocalId = null\n" +
                "    }",
        )
    }
    check("region transient: crossed keeps seat, failed empties") {
        activity.contains(
            "clearRegionTransientState(\n" +
                "                                        if (change is RegionChange.Crossed) {\n" +
                "                                            sitState.afterRegionChange()\n" +
                "                                        } else {\n" +
                "                                            VrSitState.EMPTY\n" +
                "                                        },\n" +
                "                                    )",
        )
    }
    check("region transient: kick clears whole") {
        activity.contains(
            "clearRegionTransientState(VrSitState.EMPTY)\n" +
                "                                    worldSoundScene?.stopAll()\n" +
                "                                    stopParcelMusic()\n" +
                "                                    runOnUiThread {",
        )
    }
    check("region transient: teleport arrival clears whole") {
        activity.contains(
            "clearRegionTransientState(VrSitState.EMPTY)\n" +
                "                                    // The arrival stops the world sounds",
        )
    }
    check("region transient: retry return clears whole") {
        activity.contains(
            "clearRegionTransientState(VrSitState.EMPTY)\n" +
                "                                    setTeleportStatus(\"RETRYING TELEPORT...\", false)",
        )
    }
    check("region transient: crossing model keeps seat only") {
        val seat = UUID.randomUUID()
        val touched = UUID.randomUUID()
        val camera = SitCamera(Vec3(0f, 1f, 2f), Vec3(0f, 0f, 1f), false)
        val crossed = VrSitState(
            pose = SitPose.SITTING_OBJECT,
            sittingObjectId = seat,
            sittingObjectLocalId = 4242L,
            touchedObjectId = touched,
            touchedObjectLocalId = 777L,
            confirmedPose = SitPose.SITTING_OBJECT,
            confirmedAtMs = 123L,
            sitCamera = camera,
        ).afterRegionChange()
        crossed.pose == SitPose.SITTING_OBJECT &&
            crossed.sittingObjectId == seat &&
            crossed.sittingObjectLocalId == null &&
            crossed.touchedObjectId == null &&
            crossed.touchedObjectLocalId == null &&
            crossed.confirmedPose == SitPose.SITTING_OBJECT &&
            crossed.confirmedAtMs == 123L &&
            crossed.sitCamera == camera &&
            crossed.sitButtonLabel == "STAND UP"
    }
    check("region transient: closeCircuit drops pending sit") {
        connect.contains(
            "pendingSitFlags = 0L\n" +
                "        pendingSitTargetId = null\n" +
                "        // The task-inventory fetch belongs to this circuit too",
        ) && connect.contains("teleportRetry = TeleportRetryState.EMPTY")
    }
    check("region transient: follow + walk clears stand") {
        activity.contains("cancelWalkToSit()") &&
            activity.split("followState = FollowState.IDLE").size >= 4
    }
    check("region transient: clearWorld + step 869 clears stand") {
        session.contains("fun clearWorld()") &&
            session.contains("endMediaTouch(cancel = true)") &&
            activity.contains(
                "touchStatus = \"\"\n" +
                    "                        mediaTapLocalId = null\n" +
                    "                        mediaTouchLocalId = null",
            ) &&
            activity.contains(
                "viewerSession?.endMediaTouch(cancel = true)\n" +
                    "                    mediaTapLocalId = null\n" +
                    "                    mediaTouchLocalId = null",
            )
    }
}

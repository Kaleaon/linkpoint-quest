package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 921 (M6 step 867)
 * lives in its own file, like sections
 * 332-920. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 866's candidate — the
 * frame-loop mirrors across re-login
 * (lastObjectHighlight /
 * lastObjectTouchLaser /
 * lastCaptureIndicator / lastDriven) plus
 * the scene's ownPlate and the
 * avatarMeshFailed latch. Exit VR already
 * stops/nulls the loop and destroys the
 * renderer with the scene; lastDriven is
 * the wearer's own pose, replanned per
 * sample and expired past the gap window,
 * its appearance providers reading the
 * standing login. The real set: the
 * highlight + touch-laser providers
 * judged no session (a logout inside the
 * drag's dropout window drew the old
 * outline/beam), the indicator mirror
 * stood on a malformed pose even after
 * both toggles flipped off, the own-plate
 * merge judged no identity, and the
 * mesh-failure latch outlived its login.
 * Fix: session-gated providers, empty
 * plan when nothing is live, identity
 * judge at the plate merge, latch clears
 * on the provider/fetcher identity
 * switches. Shell-owned, no SEAM.
 * Docs: docs/M6-MIRROR-LANDING.md.
 */
internal fun mirrorLandingChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val scene = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "render/SyncedWorldScene.kt",
    ).readText()
    val loop = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "xr/FrameLoop.kt",
    ).readText()

    // --- 921. M6, mirror landing, step 867
    // (docs/M6-MIRROR-LANDING.md).
    check("mirror landing: doc referenced") {
        activity.contains("M6-MIRROR-LANDING") &&
            scene.contains("M6-MIRROR-LANDING") &&
            loop.contains("M6-MIRROR-LANDING")
    }
    check("mirror landing: highlight provider gated") {
        activity.contains(
            "highlightProvider = { if (viewerSession != null) " +
                "frameLoop?.lastObjectHighlight else null }",
        )
    }
    check("mirror landing: touch laser gated, panel stands") {
        activity.contains(
            "if (panelController?.visible == true) " +
                "frameLoop?.lastPanelPointer?.laser " +
                "else if (viewerSession != null) " +
                "frameLoop?.lastObjectTouchLaser else null",
        )
    }
    check("mirror landing: indicator clears when nothing live") {
        loop.contains(
            "val eyeLive = toggles.eyeBones && " +
                "solvedThisFrame?.gaze != null",
        ) && loop.contains(
            "val faceLive = toggles.face && lastFace != null",
        ) && loop.contains(
            "lastCaptureIndicator = if (!eyeLive && !faceLive && !handLive && !bodyLive) {\n" +
                "            CaptureIndicatorPlan(emptyList())",
        )
    }
    check("mirror landing: malformed-pose guard stands") {
        loop.contains(
            "eyeLive = eyeLive,\n" +
                "                faceLive = faceLive,",
        ) && loop.contains("?: lastCaptureIndicator")
    }
    check("mirror landing: own plate judged at merge") {
        scene.contains(
            "ownPlate\n" +
                "                ?.takeIf { it.agentId == " +
                "ownAgentIdProvider?.invoke() }",
        )
    }
    check("mirror landing: mesh latch clears on identity switches") {
        scene.split("avatarMeshFailed = false").size - 1 == 2 &&
            scene.contains(
                "standingProvider = provider",
            ) && scene.contains("fetcher !== gpuFetcher")
    }
    check("mirror landing: mesh latch still latches") {
        scene.contains(
            "if (!meshOk) {\n" +
                "                avatarMeshFailed = true\n" +
                "                avatarMesh.destroy()",
        )
    }
    check("mirror landing: driven pose stands") {
        loop.contains(
            "if (drivenPoseExpired(lastDriven, " +
                "wait.predictedDisplayTimeNs)) {",
        ) && activity.contains(
            "avatarPoseProvider = { frameLoop?.lastDriven }",
        )
    }
    check("mirror landing: exit VR teardown stands") {
        val stop = activity.indexOf("frameLoop?.requestStop()")
        val nulled = activity.indexOf("frameLoop = null")
        val destroy = activity.indexOf("renderer?.destroy()")
        stop >= 0 && nulled > stop && destroy > nulled
    }
}

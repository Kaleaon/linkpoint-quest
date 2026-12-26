package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 922 (M6 step 868)
 * lives in its own file, like sections
 * 332-921. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 867's candidate — the
 * remaining frame-loop mirrors across
 * re-login (lastSolved / lastLocomotion
 * snap-turn offset / lastFace /
 * lastPanelPointer / lastRigPlacement /
 * lastObjectDrag + poseCalibration).
 * Most stand: wearer's own pose/face,
 * expired past the gap window, toggles
 * are the wearer's; pointer expires and
 * must stand pre-login; rig placement
 * replans per iteration, null pre-login;
 * drag idles on null snapshot/panel and
 * expires; calibration + snap-turn are
 * LOCAL-origin state, dying on Exit VR.
 * The real set: the locomotion intent's
 * transient half (flags/flying/jump/move
 * magnitude) never expired — status
 * claimed flight from a dead feed and a
 * stale stick magnitude blocked the
 * follow merge. Fix: expireStale-
 * Locomotion past the gap window, offset
 * + sample time + model toggle stand.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MIRROR-EXPIRY.md.
 */
internal fun mirrorExpiryChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val sampler = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "xr/CaptureSampler.kt",
    ).readText()
    val loop = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "xr/FrameLoop.kt",
    ).readText()

    // --- 922. M6, mirror expiry, step 868
    // (docs/M6-MIRROR-EXPIRY.md).
    check("mirror expiry: doc referenced") {
        sampler.contains("M6-MIRROR-EXPIRY") &&
            loop.contains("M6-MIRROR-EXPIRY")
    }
    check("mirror expiry: transient half clears") {
        sampler.contains(
            "lastLocomotion = intent.copy(\n" +
                "            controlFlags = 0L,\n" +
                "            flying = false,\n" +
                "            jumpPressed = false,\n" +
                "            moveMagnitude = 0f,\n" +
                "        )",
        )
    }
    check("mirror expiry: gap window judged") {
        sampler.contains(
            "val ageNs = nowNs - intent.sampledAtNs\n" +
                "        if (ageNs in 0..DRIVEN_POSE_MAX_SAMPLE_GAP_NS) return false",
        )
    }
    check("mirror expiry: idle intent counts nothing") {
        sampler.contains(
            "if (intent.controlFlags == 0L && !intent.flying &&\n" +
                "            !intent.jumpPressed && intent.moveMagnitude == 0f",
        )
    }
    check("mirror expiry: loop wiring + counter") {
        loop.contains(
            "if (capture.expireStaleLocomotion(wait.predictedDisplayTimeNs)) {\n" +
                "                framesLocomotionExpired++\n" +
                "                lastLocomotion = capture.lastLocomotion",
        )
    }
    check("mirror expiry: solved stands") {
        sampler.contains("fun expireStaleSolved(nowNs: Long): Boolean") &&
            activity.contains("poseSource = { frameLoop?.lastSolved }")
    }
    check("mirror expiry: face stands") {
        loop.contains("if (face.expireStale(wait.predictedDisplayTimeNs))") &&
            loop.contains("} else if (!toggles.face) {\n            lastFace = null")
    }
    check("mirror expiry: panel pointer stands") {
        loop.contains(
            "if (capture.expireStalePointer(wait.predictedDisplayTimeNs))",
        ) && activity.contains(
            "frameLoop?.lastPanelPointer?.laser",
        )
    }
    check("mirror expiry: rig placement stands") {
        loop.contains(
            "val rigPlacement = rigPlacementProvider?.invoke()\n" +
                "        lastRigPlacement = rigPlacement",
        ) && activity.contains(
            "val rc = regionConnect ?: return null",
        )
    }
    check("mirror expiry: drag + calibration stand") {
        loop.contains(
            "val release = objectDrag.expireStale(wait.predictedDisplayTimeNs)",
        ) && activity.contains(
            "poseCalibration = PoseCalibration.NONE",
        ) && activity.contains("touchStatus = \"\"")
    }
}

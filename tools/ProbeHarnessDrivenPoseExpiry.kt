package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.DRIVEN_POSE_MAX_SAMPLE_GAP_NS
import app.linkpoint.quest.xr.LocalAvatarPose
import app.linkpoint.quest.xr.drivenPoseExpired
import java.io.File

/**
 * ProbeHarness section 895 (M6 step 841)
 * lives in its own file, like sections
 * 332-894. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the last candidate from steps
 * 838-840's stale-capture audit. The
 * local avatar drive only runs on a
 * solved frame, so a capture feed that
 * failed for good left the driven pose
 * frozen forever — the scene kept
 * drawing it, eyes still claiming
 * tracked, and the status line still
 * counting its bones; the solved mirror
 * likewise fed calibration and the
 * follow / sound ticks a head nobody
 * sampled. Step 841 expires both after
 * DRIVEN_POSE_MAX_SAMPLE_GAP_NS without
 * a fresh sample. Shell-owned, no SEAM.
 * Docs: docs/M6-DRIVEN-POSE-EXPIRY.md.
 */
private fun expiryDrivenPose(atNs: Long): LocalAvatarPose =
    LocalAvatarPose(
        bones = emptyMap(),
        rootPosition = null,
        rootRotation = null,
        eyesTracked = true,
        faceDriven = false,
        drivenAtNs = atNs,
    )

internal fun drivenPoseExpiryChecks(seed: File) {
    // --- 895. M6, driven pose expiry, step 841
    // (docs/M6-DRIVEN-POSE-EXPIRY.md).
    check("driven expiry: the sample-gap window is half a second") {
        DRIVEN_POSE_MAX_SAMPLE_GAP_NS == 500_000_000L
    }
    check("driven expiry: a brief dropout keeps the pose, boundary included") {
        !drivenPoseExpired(
            expiryDrivenPose(1_000_000_000L),
            1_000_000_000L + DRIVEN_POSE_MAX_SAMPLE_GAP_NS,
        )
    }
    check("driven expiry: a lost feed expires the pose") {
        drivenPoseExpired(
            expiryDrivenPose(1_000_000_000L),
            1_000_000_001L + DRIVEN_POSE_MAX_SAMPLE_GAP_NS,
        )
    }
    check("driven expiry: no pose standing is never expired") {
        !drivenPoseExpired(null, 5_000_000_000L)
    }
    check("driven expiry: a clock that ran backwards expires the pose") {
        drivenPoseExpired(expiryDrivenPose(1_000_000_000L), 999_999_999L)
    }
    check("driven expiry: a fresher drive refreshes the window") {
        val old = expiryDrivenPose(1_000_000_000L)
        val fresh = expiryDrivenPose(1_400_000_000L)
        drivenPoseExpired(old, 1_800_000_000L) &&
            !drivenPoseExpired(fresh, 1_800_000_000L) &&
            drivenPoseExpired(fresh, 1_900_000_001L)
    }
    check("driven expiry: the sampler drops its solved mirror past the window") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/CaptureSampler.kt",
        ).readText()
        src.contains("fun expireStaleSolved(nowNs: Long): Boolean") &&
            src.contains("nowNs - solved.sampledAtNs") &&
            src.contains("DRIVEN_POSE_MAX_SAMPLE_GAP_NS") &&
            src.contains("lastSolved = null")
    }
    check("driven expiry: the frame loop expires after the drive, before the indicator") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/FrameLoop.kt",
        ).readText()
        val drive = src.indexOf("LocalAvatarDrive.drive(solvedThisFrame")
        val expire = src.indexOf(
            "drivenPoseExpired(lastDriven, wait.predictedDisplayTimeNs)",
        )
        val indicator = src.indexOf("// 6e. Capture indicator")
        drive >= 0 && expire > drive && indicator > expire &&
            src.contains("framesDrivenExpired++") &&
            src.contains("lastDriven = null")
    }
    check("driven expiry: the solved mirror clears only on a failed sample") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/FrameLoop.kt",
        ).readText()
        src.contains("solvedThisFrame == null &&") &&
            src.contains(
                "capture?.expireStaleSolved(wait.predictedDisplayTimeNs) == true",
            ) && src.contains("lastSolved = null")
    }
    check("driven expiry: the pose is dated by its solved frame") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/LocalAvatarDrive.kt",
        ).readText()
        src.contains("val drivenAtNs: Long") &&
            src.contains("nowNs - pose.drivenAtNs")
    }
}

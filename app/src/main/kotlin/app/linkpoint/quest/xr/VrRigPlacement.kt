package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.aimRotation
import app.linkpoint.core.tracking.yawQuat

/**
 * M2 follow-up — rig placement: the tracked head + controllers
 * live in the runtime's LOCAL space (Y-up, -Z forward, origin at
 * the tracking origin), while the world the renderer draws lives
 * in region space (SL world, z-up, metres from the region
 * corner). Until this step landed, the frame loop fed the raw
 * LOCAL head pose straight into [StereoHeadPose] — whose contract
 * is SL world — so the camera sat near the LOCAL origin while
 * the objects stood at region coordinates: ~180 m away for a
 * typical spawn, past the 128 m draw distance, and the world
 * culled to sky. The head orientation was misread the same way
 * (a LOCAL identity looks along -Z with +Y up; the rig reads it
 * as SL identity, +X with +Z up — a 90° error). Nothing in-world
 * could be in the right place until the rig was placed.
 * (docs/M2-RIG-PLACEMENT.md.)
 *
 * The placement: the avatar's region position (feet, from
 * `RegionConnect.cameraPosition` — the simulator's word, via
 * `followOwnAvatar`) plus the frame rotation that carries
 * avatar-local directions into region directions. Avatar-local
 * is the pose solvers' space (z-up, +X facing, origin on the
 * tracking-origin floor — docs/M3-SAMPLING.md): a point there
 * is the wearer's offset from their own feet, and the region
 * image is the feet plus that offset rotated by the frame
 * rotation. The frame rotation is the snap-turn offset plus the
 * pose-calibration offset — exactly the rotation the grid
 * egress already applies to the body yaw
 * (`PoseAgentUpdate.poseRotations`: body yaw = torso yaw +
 * snap-turn + calibration) — so the wearer sees the world from
 * the same facing the grid sees, and the local avatar body
 * (whose entity rotation carries the same offset, M4 step 2)
 * faces the same way as the camera. The torso yaw cancels out
 * of the placement (region yaw − torso yaw = snap-turn +
 * calibration), so the placement needs no solved pose — only
 * the located head pose, the avatar's region position, and the
 * frame offset.
 *
 * What stays LOCAL: the panel quad layer (the runtime places
 * it in LOCAL space), the panel pointer (the quad is LOCAL),
 * and the capture sampler (it converts LOCAL to avatar-local
 * itself). Only the render camera, the laser, and the capture
 * indicator dots move into region space — the three things the
 * Filament scene draws. The scene's cull distances, nameplate
 * ranges, and body anchor all read the placed eye position, so
 * they are region-consistent now too.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The rig's placement in the region for one frame: the avatar's
 * feet in region space, and the Z-rotation (radians) that
 * carries avatar-local directions into region directions
 * (snap-turn offset + calibration offset). A null placement
 * (before login — no region connect yet) means "draw as
 * before": the camera stays on the raw LOCAL pose and the
 * world is sky-only anyway.
 */
data class RigPlacement(
    val avatarPosition: Vec3,
    val frameOffsetRadians: Float,
) {
    // The avatar's region position and frame
    // offset never ride a toString (M6 step 518).
    override fun toString(): String =
        "RigPlacement(avatarPosition=<redacted>, " +
            "frameOffsetRadians=<redacted>)"
}

/** The LOCAL → avatar-local basis change, as a [Vec3] (the same mapping as [xrPositionToAvatarLocal]). */
private fun localPointToAvatarLocal(point: Vec3): Vec3 =
    Vec3(-point.z, -point.x, point.y)

/**
 * The LOCAL → avatar-local basis change, as a [Quat] (the same
 * mapping as [xrOrientationToAvatarLocal]: rebuild the rotation
 * from its forward (-Z) and up (+Y) axes through the same basis
 * change as the positions, so a LOCAL identity stays identity
 * in avatar-local space).
 */
private fun localRotationToAvatarLocal(rotation: Quat): Quat {
    val forward = localPointToAvatarLocal(rotation.rotate(Vec3(0f, 0f, -1f)))
    val up = localPointToAvatarLocal(rotation.rotate(Vec3(0f, 1f, 0f)))
    return aimRotation(forward, up)
}

/** A LOCAL point in region space: feet plus its avatar-local offset rotated by the frame offset. */
fun placePointInRegion(localPoint: Vec3, rig: RigPlacement): Vec3 {
    if (!localPoint.isFinite() || !rig.avatarPosition.isFinite() ||
        !rig.frameOffsetRadians.isFinite()
    ) {
        // A bad placement never throws and never invents a
        // position: the point stays where it was (LOCAL), so the
        // frame renders on — the placement is re-tried next
        // frame, when the values may be good again.
        return localPoint
    }
    return rig.avatarPosition +
        yawQuat(rig.frameOffsetRadians).rotate(localPointToAvatarLocal(localPoint))
}

/**
 * A LOCAL rotation in region space: the frame offset composed
 * over its avatar-local image. A degenerate rotation (norm
 * under the step-543 floor — a zero quaternion rotates as
 * identity in the trunk math, so placing it would invent a
 * facing nobody reported) or a non-finite frame offset stays
 * where it was, the standing malformed rule; a non-unit
 * rotation is normalised first (M6 step 545,
 * docs/M6-RIG-PLACEMENT-QUAT.md), so the basis change reads
 * the stated rotation whatever scale it arrived at.
 */
fun placeRotationInRegion(localRotation: Quat, rig: RigPlacement): Quat {
    if (!rig.frameOffsetRadians.isFinite()) return localRotation
    val unit = normalizedPanelQuat(
        doubleArrayOf(
            localRotation.x.toDouble(), localRotation.y.toDouble(),
            localRotation.z.toDouble(), localRotation.w.toDouble(),
        ),
    ) ?: return localRotation
    return yawQuat(rig.frameOffsetRadians) * localRotationToAvatarLocal(unit)
}

private fun Vec3.isFinite(): Boolean = x.isFinite() && y.isFinite() && z.isFinite()

/**
 * The frame's head pose in region space: the head + both eye
 * poses placed, FOVs + predicted time carried through. Null
 * when any input is malformed (wrong array sizes, a non-finite
 * entry, a position past the Float range the placement
 * computes in, a degenerate head or eye quaternion — step
 * 545: a zero one would place as an invented identity facing
 * — or a non-finite placement) — the caller then renders the
 * verbatim LOCAL pose, the pre-placement behaviour, never a
 * crash and never a guessed pose. A non-unit quaternion is
 * normalised on its way through, huge finite entries
 * included (the step-543 normaliser never overflows).
 */
fun placeHeadPose(pose: StereoHeadPose, rig: RigPlacement): StereoHeadPose? {
    if (pose.position.size != 3 || pose.orientation.size != 4) return null
    if (!pose.position.all { it.isFinite() && it.toFloat().isFinite() }) return null
    if (normalizedPanelQuat(pose.orientation) == null) return null
    if (!rig.avatarPosition.isFinite() || !rig.frameOffsetRadians.isFinite()) return null
    val leftEye = pose.leftEyePose
    val rightEye = pose.rightEyePose
    if ((leftEye == null) != (rightEye == null)) return null
    if (leftEye != null && (leftEye.position.size != 3 || leftEye.orientation.size != 4 ||
            !leftEye.position.all { it.isFinite() && it.toFloat().isFinite() } ||
            normalizedPanelQuat(leftEye.orientation) == null)
    ) return null
    if (rightEye != null && (rightEye.position.size != 3 || rightEye.orientation.size != 4 ||
            !rightEye.position.all { it.isFinite() && it.toFloat().isFinite() } ||
            normalizedPanelQuat(rightEye.orientation) == null)
    ) return null
    fun placePosition(position: DoubleArray): DoubleArray {
        val local = Vec3(
            position[0].toFloat(), position[1].toFloat(), position[2].toFloat(),
        )
        val placed = placePointInRegion(local, rig)
        return doubleArrayOf(placed.x.toDouble(), placed.y.toDouble(), placed.z.toDouble())
    }
    fun placeOrientation(orientation: DoubleArray): DoubleArray {
        // Validated above, so the normaliser cannot refuse;
        // normalising here (not toFloat first) is what keeps
        // a huge finite entry from overflowing to infinity.
        val local = normalizedPanelQuat(orientation) ?: Quat(0f, 0f, 0f, 1f)
        val placed = placeRotationInRegion(local, rig)
        return doubleArrayOf(
            placed.x.toDouble(), placed.y.toDouble(),
            placed.z.toDouble(), placed.w.toDouble(),
        )
    }
    return StereoHeadPose(
        position = placePosition(pose.position),
        orientation = placeOrientation(pose.orientation),
        leftFov = pose.leftFov,
        rightFov = pose.rightFov,
        leftEyePose = leftEye?.let {
            StereoEyePose(placePosition(it.position), placeOrientation(it.orientation))
        },
        rightEyePose = rightEye?.let {
            StereoEyePose(placePosition(it.position), placeOrientation(it.orientation))
        },
        predictedDisplayTimeNs = pose.predictedDisplayTimeNs,
    )
}

/**
 * The panel pointer's laser in region space: both endpoints
 * placed, so the beam the scene draws ends at the panel (or at
 * max length) in the same space as the camera. A malformed
 * endpoint stays where it was — the beam draws unplaced rather
 * than not at all.
 */
fun placeLaserInRegion(laser: PanelLaser, rig: RigPlacement): PanelLaser =
    PanelLaser(
        start = placePointInRegion(laser.start, rig),
        end = placePointInRegion(laser.end, rig),
        hit = laser.hit,
    )

/**
 * The capture indicator's plan in region space: each dot's
 * centre placed like a point and its rotation composed with
 * the frame offset, so the dots stay head-locked in front of
 * the wearer once the camera is placed. Scale + kind carried
 * through; a malformed dot stays where it was.
 */
fun placeCaptureIndicatorPlan(plan: CaptureIndicatorPlan, rig: RigPlacement): CaptureIndicatorPlan =
    CaptureIndicatorPlan(
        dots = plan.dots.map { dot ->
            CaptureIndicatorDot(
                center = placePointInRegion(dot.center, rig),
                rotation = placeRotationInRegion(dot.rotation, rig),
                scale = dot.scale,
                kind = dot.kind,
            )
        },
    )

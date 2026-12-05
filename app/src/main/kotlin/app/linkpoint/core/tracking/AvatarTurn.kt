package app.linkpoint.core.tracking

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3

/**
 * M4 snap-turn applied to the local avatar (docs/M4-TOUCH-LOCOMOTION.md, step 2):
 * the wearer's own body in-world turns by the same yaw offset the
 * grid already sees (`PoseAgentUpdate` turns the posed body yaw by
 * the same offset, docs/M4-TOUCH-LOCOMOTION.md step 1).
 *
 * The turn pivots on the tracked head's vertical line: the mesh
 * head stays pinned to the tracked head position while the body
 * turns beneath it, so the head's world direction does not change
 * when the wearer snap-turns without turning their head — the
 * same rule the grid side keeps. That is the price of the head
 * anchor (`BridgedPose.anchorFor` lands the mesh head on the rig
 * head): the feet swing by the head–pelvis horizontal offset
 * (a few centimetres while standing), where the grid avatar turns
 * about its position instead. A zero offset is exact identity —
 * the avatar faces play-space +X, as before.
 *
 * Pure Kotlin, no Android imports. The scene (`SyncedWorldScene`)
 * owns the Filament entities; this file only computes numbers.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
object AvatarTurn {

    /** The rotation for a snap-turn yaw offset (avatar-local convention: yaw from +X toward +Y). */
    fun rotation(yawOffsetRadians: Float): Quat = yawQuat(yawOffsetRadians)

    /**
     * [point] rotated about the vertical (Z) line through [pivot]
     * by [yawOffsetRadians]. The pivot itself does not move; a
     * zero offset returns the point unchanged.
     */
    fun rotateAboutVertical(point: Vec3, pivot: Vec3, yawOffsetRadians: Float): Vec3 =
        pivot + yawQuat(yawOffsetRadians).rotate(point - pivot)

    /**
     * A world rotation turned by the snap-turn yaw. The yaw
     * composes on the outside — the turned rotation's forward
     * is the old forward turned by the offset, so
     * `yawOf(rotateRotation(q, t)) == wrapAngle(yawOf(q) + t)`.
     */
    fun rotateRotation(rotation: Quat, yawOffsetRadians: Float): Quat =
        yawQuat(yawOffsetRadians) * rotation
}

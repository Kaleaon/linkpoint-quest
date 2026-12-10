package app.linkpoint.quest.xr

import app.linkpoint.core.audio.Listener
import app.linkpoint.core.audio.SoundEvent
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.JointPose
import app.linkpoint.core.tracking.yawQuat

/**
 * M6 parity, step 182 — world sounds from VR (docs/M6-WORLD-SOUND.md).
 *
 * Pure Kotlin, no Android imports: the model behind the region's
 * sounds. The inventory preview (step 181) plays one sound, flat,
 * from a tap — but the region itself stayed silent: the simulator's
 * SoundTrigger / AttachedSound / Preload events arrived on the
 * circuit and nobody played them. This step wires them through the
 * trunk's [app.linkpoint.core.audio.SoundScene] (the 3D mixer the
 * preview vendored but left undriven) to the same SoundPool backend
 * the preview rides — the flat viewer's own shape, adapted for a
 * VR listener:
 *
 * - The events reach the scene through the region connect's
 *   `onSoundEvent` listener, mapped from the trunk's `Incoming`
 *   the flat viewer's `ViewerSession` way (gains clamped to
 *   0..1, a preload's sound ids are its entries' third UUIDs,
 *   deduplicated).
 * - The listener is the wearer's HEAD, not the avatar's body
 *   yaw: the head joint from the frame loop's latest solved
 *   frame, placed into region space by the rig placement, so a
 *   sound pans as the wearer turns their head. Before the first
 *   solved frame — or before login, when there is no placement —
 *   there is no listener and the tick is skipped, never a
 *   guessed position.
 * - The scene ticks about ten times a second (the flat viewer's
 *   cadence), on the frame loop's `onFrameTick` hook beside the
 *   record-request tick — only while the loop runs, in VR, so
 *   sounds that arrive before Enter VR wait in the scene (a
 *   one-shot ages out after 8 s, an attached sound starts when
 *   VR starts). A region change, a cross-region teleport
 *   arrival, a fresh login, or Exit VR stops the scene outright:
 *   the old region's sounds never follow the wearer.
 * - The scene's channels start at 1, above the preview's
 *   channel 0, and it takes at most [WORLD_SOUND_MAX_CHANNELS]
 *   of the pool's 16 streams — a preview tap while the world is
 *   at its loudest never finds the pool full.
 *
 * No sound settings ride this step: the scene runs enabled at
 * full volume, the flat viewer's AudioSettings being the later
 * chunk the step-181 doc named. Everything here is
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How often the scene re-places its sounds (the flat viewer's SoundController TICK_MS). */
const val WORLD_SOUND_TICK_MS: Long = 100L

/**
 * How many channels the scene may hold at once. The SoundPool
 * holds 16 streams and the inventory preview keeps channel 0,
 * so the scene takes at most 15 — a preview tap while the world
 * is at its loudest never finds the pool full.
 */
const val WORLD_SOUND_MAX_CHANNELS: Int = 15

/**
 * The simulator's sound message as the scene's event — the flat
 * viewer's `ViewerSession` mapping, field-for-field: a trigger
 * carries its position and gain, an attached sound its flags, a
 * gain change its new gain, a preload the distinct sound ids of
 * its entries (the third UUID of each triple). Anything else is
 * not a sound event and reads null, so the connect drops it
 * without a listener ever seeing it.
 */
fun soundEventOf(m: Incoming): SoundEvent? = when (m) {
    is Incoming.SoundTrigger -> SoundEvent.Trigger(
        m.soundId, m.objectId, m.ownerId,
        Vec3(m.position[0], m.position[1], m.position[2]),
        m.gain.coerceIn(0f, 1f),
    )
    is Incoming.AttachedSound -> SoundEvent.Attached(
        m.soundId, m.objectId, m.gain.coerceIn(0f, 1f), m.flags,
    )
    is Incoming.AttachedSoundGainChange -> SoundEvent.GainChange(
        m.objectId, m.gain.coerceIn(0f, 1f),
    )
    is Incoming.PreloadSound -> SoundEvent.Preload(
        m.entries.map { it.third }.distinct(),
    )
    else -> null
}

/**
 * The listener for one tick: the wearer's head in region space.
 * The head joint is avatar-local — the wearer's offset from
 * their own feet — so its region image is the rig's feet plus
 * that offset rotated by the frame offset (the rig-placement
 * doc's rule, docs/M2-RIG-PLACEMENT.md), and its rotation is
 * the frame offset composed over the joint's own rotation. This
 * is NOT `placePointInRegion` / `placeRotationInRegion`: those
 * take LOCAL points and apply the LOCAL → avatar-local basis
 * change first, which would rotate an already avatar-local
 * joint a second time. A null head or a null rig reads null —
 * before the first solved frame, or before login — and the tick
 * is skipped, never a guessed listener. A non-finite joint or
 * placement reads null too: NaN never reaches the speakers.
 */
fun listenerFromHead(head: JointPose?, rig: RigPlacement?): Listener? {
    if (head == null || rig == null) return null
    if (!head.position.isFinite() || !head.rotation.isFinite() ||
        !rig.avatarPosition.isFinite() || !rig.frameOffsetRadians.isFinite()
    ) return null
    val frame = yawQuat(rig.frameOffsetRadians)
    val position = rig.avatarPosition + frame.rotate(head.position)
    val rotation = frame * head.rotation
    return Listener(
        position = position,
        forward = rotation.rotate(Vec3(1f, 0f, 0f)),
        up = rotation.rotate(Vec3(0f, 0f, 1f)),
    )
}

/** True when the scene's tick is due (the flat viewer's 100 ms cadence). */
fun worldSoundTickDue(lastTickMs: Long, nowMs: Long): Boolean =
    nowMs - lastTickMs >= WORLD_SOUND_TICK_MS

private fun Vec3.isFinite(): Boolean = x.isFinite() && y.isFinite() && z.isFinite()

private fun Quat.isFinite(): Boolean =
    x.isFinite() && y.isFinite() && z.isFinite() && w.isFinite()

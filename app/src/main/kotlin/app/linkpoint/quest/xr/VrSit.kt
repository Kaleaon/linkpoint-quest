package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 31 — sit down / stand up (docs/M6-SIT.md).
 *
 * Pure Kotlin, no Android imports: the avatar's sit pose as
 * the wearer last asked for it — the base's sit verbs
 * (linkpoint-base ViewerSession.sitOnGround / standUp /
 * requestSitOnObject, U-55) rebuilt for VR. Sitting on the
 * ground and standing are one-pulse AgentUpdate control flags
 * (SIT_ON_GROUND / STAND_UP, the vendored trunk's
 * AgentControl) — the simulator latches the transition on
 * receipt, and a lost unreliable packet means the sit did not
 * happen, so tapping again re-sends the pulse (the base's
 * retry rule). Sitting on an object is a reliable
 * AgentRequestSit carrying the object's full id.
 *
 * The state is the *requested* state, not a grid-confirmed
 * one: the simulator answers a sit through the AvatarAnimation
 * echo (the base tracks sittingOnPrim from the seat root),
 * and the shell does not listen for that echo yet — so the
 * view says what the wearer asked for, and a send that
 * failed (NOT CONNECTED) never changes it. The echo
 * confirmation is the named follow-up in the doc.
 *
 * The sit target is the last object a controller grabbed
 * (the drag step's Grabbed event carries the full id) — the
 * wearer touches a chair, then sits on it. The target stands
 * until the next grab replaces it or a fresh login clears it.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The avatar's sit pose as the wearer last asked for it. */
enum class SitPose {
    /** Standing (or walking) — the avatar's normal pose. */
    STANDING,
    /** Sitting on the ground — the SIT_ON_GROUND pulse went out. */
    SITTING_GROUND,
    /** Sitting on an object — the AgentRequestSit went out for it. */
    SITTING_OBJECT,
}

/**
 * One snapshot of the sit state: the requested pose, the
 * object the pose sits on (when [pose] is SITTING_OBJECT),
 * and the last object a controller grabbed (the sit-on-object
 * target). Immutable — the activity reassigns on every change,
 * the same discipline as the chat / IM / offer logs.
 */
data class VrSitState(
    val pose: SitPose = SitPose.STANDING,
    /** The object the avatar sits on — only meaningful when [pose] is SITTING_OBJECT. */
    val sittingObjectId: UUID? = null,
    /** The sitting object's local id — the label the view shows. */
    val sittingObjectLocalId: Long? = null,
    /** The last grabbed object's full id — the sit-on-object request carries this. */
    val touchedObjectId: UUID? = null,
    /** The last grabbed object's local id — the label the view shows. */
    val touchedObjectLocalId: Long? = null,
) {
    companion object {
        val EMPTY = VrSitState()
    }

    /** The main button's label: sit while standing, stand while sitting (on the ground or on an object). */
    val sitButtonLabel: String
        get() = if (pose == SitPose.STANDING) "SIT ON GROUND" else "STAND UP"

    /** The state line the view shows under its title. */
    val stateLine: String
        get() = when (pose) {
            SitPose.STANDING -> "STANDING"
            SitPose.SITTING_GROUND -> "SITTING ON THE GROUND"
            SitPose.SITTING_OBJECT -> "SITTING ON OBJECT ${sittingObjectLocalId ?: "?"}"
        }

    /** The sit-on-object button's label: the target's local id when one is touched, plain otherwise. */
    val objectButtonLabel: String
        get() = if (touchedObjectLocalId != null) "SIT ON OBJECT $touchedObjectLocalId" else "SIT ON OBJECT"

    /** A grab landed on an object — it becomes the sit-on-object target (replacing any earlier one). */
    fun withTouchedObject(objectId: UUID, localId: Long): VrSitState =
        copy(touchedObjectId = objectId, touchedObjectLocalId = localId)

    /** The SIT_ON_GROUND pulse went out — the avatar sits on the ground now (any object seat is left behind). */
    fun afterSitOnGround(): VrSitState =
        copy(pose = SitPose.SITTING_GROUND, sittingObjectId = null, sittingObjectLocalId = null)

    /** The STAND_UP pulse went out — the avatar stands now (any object seat is left behind). */
    fun afterStandUp(): VrSitState =
        copy(pose = SitPose.STANDING, sittingObjectId = null, sittingObjectLocalId = null)

    /** The AgentRequestSit went out for [objectId] — the avatar sits on that object now. */
    fun afterSitOnObject(objectId: UUID, localId: Long): VrSitState =
        copy(pose = SitPose.SITTING_OBJECT, sittingObjectId = objectId, sittingObjectLocalId = localId)
}

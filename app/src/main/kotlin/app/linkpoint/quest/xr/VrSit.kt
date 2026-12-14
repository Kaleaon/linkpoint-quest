package app.linkpoint.quest.xr

import app.linkpoint.core.scene.AvatarAnimations
import app.linkpoint.core.scene.AvatarMotionPose
import java.util.UUID

/**
 * M6 parity, step 31 — sit down / stand up (docs/M6-SIT.md);
 * step 32 adds the grid confirmation below.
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
 * Step 32 — the state is no longer the *requested* state
 * alone: the simulator answers a sit through the
 * AvatarAnimation echo (High 20 — the active animation set
 * for our own avatar), and the shell listens for it now
 * (the region connect's `onAvatarAnimation`, the activity
 * feeding the echo into [withEcho]). The echo classifies
 * through the trunk's `AvatarAnimations` (SIT / SIT_GROUND
 * ids, the same table the flat viewer's posture display
 * reads) — SIT_GROUND confirms sitting on the ground, SIT
 * confirms sitting on an object, any other set confirms
 * standing. An empty set confirms nothing: the simulator
 * sends the full active set, and an empty one carries no
 * posture information, so it leaves the last confirmation
 * standing rather than claiming the avatar stands. A new
 * request clears the confirmation until the next echo, so
 * the view never shows a stale "CONFIRMED" for a pose the
 * wearer has already re-asked. The flat status line reads
 * the confirmed pose when one stands, else the requested
 * one — the grid is the truth about the avatar, the request
 * is a hope.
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
 * target) — plus, since step 32, the pose the simulator's
 * AvatarAnimation echo last confirmed ([confirmedPose], null
 * while no echo has confirmed anything since the last
 * request) and when that echo arrived ([confirmedAtMs], wall
 * clock, as the activity passes it). Immutable — the activity
 * reassigns on every change, the same discipline as the chat /
 * IM / offer logs.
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
    /** The pose the AvatarAnimation echo last confirmed, or null while unconfirmed. */
    val confirmedPose: SitPose? = null,
    /** Wall-clock ms the last confirming echo arrived, or 0 while unconfirmed. */
    val confirmedAtMs: Long = 0L,
) {
    companion object {
        val EMPTY = VrSitState()
    }

    /** The main button's label: sit while standing, stand while sitting (on the ground or on an object). */
    val sitButtonLabel: String
        get() = if (pose == SitPose.STANDING) "SIT ON GROUND" else "STAND UP"

    /** The state line the view shows under its title. */
    val stateLine: String
        get() = lineFor(pose)

    /** The state line for one pose — the requested line and the confirmed line share it. */
    private fun lineFor(p: SitPose): String = when (p) {
        SitPose.STANDING -> "STANDING"
        SitPose.SITTING_GROUND -> "SITTING ON THE GROUND"
        SitPose.SITTING_OBJECT -> "SITTING ON OBJECT ${sittingObjectLocalId ?: "?"}"
    }

    /**
     * The confirmation line the view shows under the state
     * line (step 32): "" while standing with nothing to
     * confirm, "WAITING FOR THE GRID" while a sit or stand
     * is requested but no echo has confirmed it yet,
     * "CONFIRMED BY THE GRID" once the echo agrees with the
     * request, and "GRID SAYS ..." when the echo disagrees —
     * the grid's word, not the request's.
     */
    val confirmationLine: String
        get() = when {
            confirmedPose == null -> if (pose == SitPose.STANDING) "" else "WAITING FOR THE GRID"
            confirmedPose == pose -> "CONFIRMED BY THE GRID"
            else -> "GRID SAYS ${lineFor(confirmedPose)}"
        }

    /** The sit-on-object button's label: the target's local id when one is touched, plain otherwise. */
    val objectButtonLabel: String
        get() = if (touchedObjectLocalId != null) "SIT ON OBJECT $touchedObjectLocalId" else "SIT ON OBJECT"

    /** A grab landed on an object — it becomes the sit-on-object target (replacing any earlier one). */
    fun withTouchedObject(objectId: UUID, localId: Long): VrSitState =
        copy(touchedObjectId = objectId, touchedObjectLocalId = localId)

    /**
     * The simulator's AvatarAnimation echo for our own avatar
     * (step 32): the active animation set, classified through
     * the trunk's `AvatarAnimations` — a SIT_GROUND id
     * confirms sitting on the ground, a SIT id confirms
     * sitting on an object, any other set confirms standing
     * (the echo carries no speed, so the classification runs
     * at 0 m/s — the animation ids alone decide). An empty
     * set confirms nothing and leaves the state untouched.
     * The confirmation stands until the next request clears
     * it — an echo is the grid's last word, not a guess.
     */
    fun withEcho(animations: List<UUID>, nowMs: Long): VrSitState {
        if (animations.isEmpty()) return this
        val confirmed = when (AvatarAnimations.classify(animations, 0f)) {
            AvatarMotionPose.SIT_GROUND -> SitPose.SITTING_GROUND
            AvatarMotionPose.SIT -> SitPose.SITTING_OBJECT
            else -> SitPose.STANDING
        }
        return copy(confirmedPose = confirmed, confirmedAtMs = nowMs)
    }

    /** The SIT_ON_GROUND pulse went out — the avatar sits on the ground now (any object seat is left behind). A new request clears the old confirmation until the next echo. */
    fun afterSitOnGround(): VrSitState =
        copy(pose = SitPose.SITTING_GROUND, sittingObjectId = null, sittingObjectLocalId = null, confirmedPose = null, confirmedAtMs = 0L)

    /** The STAND_UP pulse went out — the avatar stands now (any object seat is left behind). A new request clears the old confirmation until the next echo. */
    fun afterStandUp(): VrSitState =
        copy(pose = SitPose.STANDING, sittingObjectId = null, sittingObjectLocalId = null, confirmedPose = null, confirmedAtMs = 0L)

    /** The AgentRequestSit went out for [objectId] — the avatar sits on that object now. A new request clears the old confirmation until the next echo. */
    fun afterSitOnObject(objectId: UUID, localId: Long): VrSitState =
        copy(pose = SitPose.SITTING_OBJECT, sittingObjectId = objectId, sittingObjectLocalId = localId, confirmedPose = null, confirmedAtMs = 0L)

    /**
     * The simulator refused the object sit (step 351): an
     * AvatarSitResponse with a null target. The requested
     * pose falls back to standing and the grid's refusal
     * itself confirms standing, so the view never keeps
     * claiming a seat the grid denied. The touched target
     * stands, so the wearer can retry from the same view.
     */
    fun withSitRefused(nowMs: Long): VrSitState =
        copy(
            pose = SitPose.STANDING,
            sittingObjectId = null,
            sittingObjectLocalId = null,
            confirmedPose = SitPose.STANDING,
            confirmedAtMs = nowMs,
        )
}

/** What an AvatarSitResponse (High 21) means for the pending object-sit request (step 351). */
enum class SitResponseOutcome {
    /** The grid approved the pending target — answer with AgentSit (High 7) to complete the sit. */
    CONFIRM,
    /** The grid refused (null target) — no AgentSit, the pose falls back to standing. */
    REFUSED,
    /** No pending request, or a target nobody asked for — send nothing, keep any pending request standing. */
    STALE,
}

/** The status line a refused object sit shows (step 351) — the trunk's notice wording, panel-cased. */
const val SIT_REFUSED_STATUS: String = "UNABLE TO SIT ON OBJECT"

/**
 * Classify an AvatarSitResponse against the pending
 * AgentRequestSit target (step 351). The handshake the
 * trunk runs (ViewerSession.onAvatarSitResponse /
 * confirmSit): a null target is the refusal; an approval
 * is answered with AgentSit. This shell additionally
 * requires the approval to name the pending target — an
 * unsolicited or mismatched approval confirms nothing,
 * so a stale reply can never seat the avatar on an
 * object the wearer no longer asks for.
 */
fun sitResponseOutcome(pendingTargetId: UUID?, responseTargetId: UUID): SitResponseOutcome = when {
    responseTargetId == UUID(0L, 0L) -> SitResponseOutcome.REFUSED
    pendingTargetId != null && responseTargetId == pendingTargetId -> SitResponseOutcome.CONFIRM
    else -> SitResponseOutcome.STALE
}

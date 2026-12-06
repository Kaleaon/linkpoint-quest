package app.linkpoint.quest.xr

import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.Vec3
import java.util.UUID
import kotlin.math.abs
import kotlin.math.min

/**
 * M6 grab-and-hold / drag in-world — the laser pointer grabs a
 * world object and moves it (docs/M6-OBJECT-DRAG.md, step 24).
 * This supersedes the step-23 tap: a tap was a grab followed at
 * once by a degrab, so the object could never be held. The
 * official viewer has no separate tap message — mouse-down
 * sends ObjectGrab, mouse-up sends ObjectDeGrab, and the moves
 * in between send ObjectGrabUpdate — so this model is the same
 * hold: the press edge grabs, the release degrabs, and the drag
 * updates ride in between. A quick press-release is still a
 * touch (the script sees grab then degrab, as before); a held
 * press is a drag. The ray–OBB pick, the face numbers, the UV /
 * st and the laser all stay the step-23 helpers in
 * `VrObjectTouch.kt` — only the trigger state machine changed.
 *
 * Space: everything here is region space (SL world, z-up) — the
 * space the snapshot's objects live in, with world transforms
 * already resolved (linkset parents composed, see
 * `WorldSnapshot`'s contract). The frame loop places the LOCAL
 * aim rays before stepping this model, and builds the LOCAL
 * laser for the scene from the drag distance afterwards — the
 * placement is a rigid transform, so the distance is the same
 * in both spaces.
 *
 * The drag plane is fixed at grab time: through the grab point,
 * with the aim ray's direction at grab time as its normal — the
 * plane facing the viewer when the grab started, the standard
 * drag plane. Each frame the held hand's current ray is
 * intersected with that plane; the intersection is the new grab
 * position. The plane never follows the object (the sim moves
 * the object under the hand); the grab offset initial never
 * changes for the hold.
 *
 * What the wire needs: ObjectGrabUpdate (Low 118) takes the
 * object's FULL id, per the template — unlike the grab, which
 * takes the local id. The snapshot's `SimObject.fullId` carries
 * it (populated from ObjectUpdate); when it is null the grab
 * still holds and still releases, but no update is ever sent —
 * an update with no id to address is never invented.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** An update is sent only once the grab point moved this far from the last sent position. */
const val OBJECT_DRAG_MIN_MOVE_M: Float = 0.01f

/** `timeSinceLastMs` on an update is capped here — the sim caps it at 100 (see the base's `Messages.objectGrabUpdate`). */
const val OBJECT_DRAG_MAX_DT_MS: Long = 100L

/**
 * One drag event, delivered once to the activity (loop thread),
 * which sends it on the region connect. [Grabbed] is the press
 * edge while hovering; [Moved] is a plane intersection far
 * enough from the last sent position; [Released] is the trigger
 * release (or the panel opening, which cancels the hold). The
 * [hit] is the grab's hit throughout — the update's surface is
 * the grab's surface, unchanged (the moving point is
 * [Moved.grabPosition]); the release's surface is the grab's
 * too, the same rule the degrab follows.
 */
sealed interface ObjectDragEvent {
    val hit: ObjectTouchHit
    val hand: PanelPointerHand
    val sampledAtNs: Long

    data class Grabbed(
        override val hit: ObjectTouchHit,
        override val hand: PanelPointerHand,
        /** The object's full id, or null when the snapshot never carried one (updates are then skipped). */
        val objectId: UUID?,
        /** Region-space offset from the object's position to the grab point, at grab time. */
        val grabOffsetInitial: Vec3,
        override val sampledAtNs: Long,
    ) : ObjectDragEvent

    data class Moved(
        override val hit: ObjectTouchHit,
        override val hand: PanelPointerHand,
        val objectId: UUID?,
        val grabOffsetInitial: Vec3,
        /** The current grab position: this frame's ray ∩ the grab plane, in region space. */
        val grabPosition: Vec3,
        /** Milliseconds since the last update (or the grab, for the first), capped at [OBJECT_DRAG_MAX_DT_MS]. */
        val timeSinceLastMs: Long,
        override val sampledAtNs: Long,
    ) : ObjectDragEvent

    data class Released(
        override val hit: ObjectTouchHit,
        override val hand: PanelPointerHand,
        /** Updates sent during this hold — 0 means the hold was a tap, not a drag. */
        val updatesSent: Int,
        override val sampledAtNs: Long,
    ) : ObjectDragEvent
}

/**
 * The drag state for one frame: whether a hand hovers an
 * object (and with what hit), whether a grab is held (and
 * which hit + hand), the event counts, and the latest event.
 * The frame loop delivers each new event once (by [events])
 * and mirrors this state for the status line + laser.
 * [dragDistanceM] is the distance from the held hand's ray
 * origin to the current drag point, for the laser — null when
 * nothing is held.
 */
data class ObjectDragState(
    val hovering: Boolean,
    val hand: PanelPointerHand?,
    val hit: ObjectTouchHit?,
    val held: Boolean,
    val heldHit: ObjectTouchHit?,
    val heldHand: PanelPointerHand?,
    val dragDistanceM: Float?,
    val grabs: Int,
    val updates: Int,
    val releases: Int,
    val events: Int,
    val lastEvent: ObjectDragEvent?,
    val sampledAtNs: Long,
)

/**
 * The intersection of a ray with a plane, or null when the ray
 * is parallel to the plane or the plane is behind the ray's
 * origin. A null is no update, never a guess — the hold stands
 * and the next frame tries again.
 */
fun rayPlaneHit(origin: Vec3, direction: Vec3, planePoint: Vec3, planeNormal: Vec3): Vec3? {
    if (!origin.isFiniteVec() || !direction.isFiniteVec()) return null
    if (!planePoint.isFiniteVec() || !planeNormal.isFiniteVec()) return null
    val denom = direction.dot(planeNormal)
    if (abs(denom) < 1e-6f) return null
    val t = (planePoint - origin).dot(planeNormal) / denom
    if (t < 0f || !t.isFinite()) return null
    return origin + direction * t
}

private fun Vec3.isFiniteVec(): Boolean = x.isFinite() && y.isFinite() && z.isFinite()

/**
 * The object-drag state machine. One instance per frame loop
 * (owned by the loop, not the sampler — the drag needs the rig
 * placement, which only the loop has); [step] is called once
 * per rendered frame while no panel is up, [idle] while a panel
 * is up (or there is no world yet).
 *
 * Hand rule: when both hands hover, the nearer hit points; a
 * tie goes to the right hand, the conventional pointer hand —
 * the same rule as the panel pointer and the step-23 touch.
 * While a grab is held, the held hand owns the pointer: the
 * other hand's press is tracked (so it cannot fire when the
 * hold ends) but starts no second grab — one grab at a time,
 * as the official viewer holds one object.
 *
 * Grab rule: the trigger's press edge (rising past
 * [PANEL_TRIGGER_PRESS]) while the same hand hovers starts the
 * grab; a press that starts before the hand hovers starts
 * nothing — the edge, not the level, is the grab. A held
 * trigger never re-grabs, and the trigger must fall under
 * [PANEL_TRIGGER_RELEASE] before the next press counts.
 *
 * Update rule: while held, each frame intersects the held
 * hand's current ray with the grab plane; an intersection at
 * least [OBJECT_DRAG_MIN_MOVE_M] from the last sent position
 * emits one update. A parallel ray, a ray pointing away, or
 * a null full id emits nothing — the hold stands.
 *
 * Release rule: the held hand's trigger falling under
 * [PANEL_TRIGGER_RELEASE] releases; [idle] releases too, so a
 * panel opening cancels the hold (the panel pointer owns the
 * trigger while a panel is shown, and a grab must never
 * outlive the world's attention). A release always sends —
 * even a hold that never moved, which is the tap.
 */
class ObjectDrag {
    /** Grabs started so far this session. */
    var grabs: Int = 0
        private set

    /** Drag updates emitted so far this session. */
    var updates: Int = 0
        private set

    /** Releases so far this session. */
    var releases: Int = 0
        private set

    /** Events emitted so far (grabs + updates + releases) — the delivery counter. */
    var events: Int = 0
        private set

    /** The latest event, null before the first. */
    var lastEvent: ObjectDragEvent? = null
        private set

    /** The latest state, null before the first step. */
    var lastState: ObjectDragState? = null
        private set

    private var leftPressed: Boolean = false
    private var rightPressed: Boolean = false

    private var heldHit: ObjectTouchHit? = null
    private var heldHand: PanelPointerHand? = null
    private var heldObjectId: UUID? = null
    private var grabOffsetInitial: Vec3 = Vec3.ZERO
    private var grabPlanePoint: Vec3 = Vec3.ZERO
    private var grabPlaneNormal: Vec3 = Vec3(0f, 0f, 1f)
    private var lastSentPosition: Vec3 = Vec3.ZERO
    private var lastDragPoint: Vec3? = null
    private var lastUpdateNs: Long = 0L
    private var updatesSentForHold: Int = 0

    /** Forget all state (holds, counts, trigger edges) — the harness / re-enter path. */
    fun reset() {
        grabs = 0
        updates = 0
        releases = 0
        events = 0
        lastEvent = null
        lastState = null
        leftPressed = false
        rightPressed = false
        clearHold()
    }

    private fun clearHold() {
        heldHit = null
        heldHand = null
        heldObjectId = null
        grabOffsetInitial = Vec3.ZERO
        grabPlanePoint = Vec3.ZERO
        grabPlaneNormal = Vec3(0f, 0f, 1f)
        lastSentPosition = Vec3.ZERO
        lastDragPoint = null
        lastUpdateNs = 0L
        updatesSentForHold = 0
    }

    private fun emit(event: ObjectDragEvent) {
        events++
        lastEvent = event
        when (event) {
            is ObjectDragEvent.Grabbed -> grabs++
            is ObjectDragEvent.Moved -> updates++
            is ObjectDragEvent.Released -> releases++
        }
    }

    /**
     * Tracks the triggers' edges while the drag is not stepping
     * (a panel is up, or there is no world yet): a press held
     * through the gap is already pressed when the drag returns,
     * so it grabs nothing — and a grab held when the gap opens
     * is released here, so the hold never outlives the world's
     * attention. Returns the release when one fired, else null.
     */
    fun idle(leftTrigger: Float, rightTrigger: Float, sampledAtNs: Long): ObjectDragEvent.Released? {
        trackTrigger(PanelPointerHand.LEFT, triggerOf(leftTrigger))
        trackTrigger(PanelPointerHand.RIGHT, triggerOf(rightTrigger))
        val hit = heldHit
        val hand = heldHand
        if (hit == null || hand == null) {
            lastState = null
            return null
        }
        val release = ObjectDragEvent.Released(hit, hand, updatesSentForHold, sampledAtNs)
        clearHold()
        emit(release)
        lastState = null
        return release
    }

    /**
     * One frame's aim rays + triggers become the next drag
     * state. The rays are region-space ([regionTouchRay]);
     * [objects] is the snapshot's list (world transforms
     * resolved). [sampledAtNs] is the frame's monotonic time.
     */
    fun step(
        leftRay: ObjectTouchRay,
        rightRay: ObjectTouchRay,
        leftTrigger: Float,
        rightTrigger: Float,
        objects: List<SimObject>,
        sampledAtNs: Long,
    ): ObjectDragState {
        val leftHit = if (leftRay.valid) {
            pickObjectTouch(leftRay.origin, leftRay.direction, objects)
        } else {
            null
        }
        val rightHit = if (rightRay.valid) {
            pickObjectTouch(rightRay.origin, rightRay.direction, objects)
        } else {
            null
        }
        // The pointing hand: the nearer hit wins; a tie goes right.
        val (hand, hit) = when {
            leftHit != null && rightHit != null ->
                if (rightHit.distanceM <= leftHit.distanceM) {
                    PanelPointerHand.RIGHT to rightHit
                } else {
                    PanelPointerHand.LEFT to leftHit
                }
            leftHit != null -> PanelPointerHand.LEFT to leftHit
            rightHit != null -> PanelPointerHand.RIGHT to rightHit
            else -> null to null
        }
        // Both hands' edges are tracked every frame whether or
        // not they hover — a press that starts off-object grabs
        // nothing when the hand wanders onto an object still
        // holding it; only a fresh edge while hovering is a grab.
        val leftEdge = trackTrigger(PanelPointerHand.LEFT, triggerOf(leftTrigger))
        val rightEdge = trackTrigger(PanelPointerHand.RIGHT, triggerOf(rightTrigger))
        val held = heldHit
        val heldHandNow = heldHand
        var dragDistanceM: Float? = null
        if (held != null && heldHandNow != null) {
            // Held: the trigger falling releases; otherwise the
            // held hand's ray against the grab plane moves the
            // grab point. The held hand stays the pointer even
            // if the other hand now hovers nearer.
            if (!pressedOf(heldHandNow)) {
                val release = ObjectDragEvent.Released(held, heldHandNow, updatesSentForHold, sampledAtNs)
                clearHold()
                emit(release)
            } else {
                val ray = if (heldHandNow == PanelPointerHand.LEFT) leftRay else rightRay
                if (ray.valid) {
                    val point = rayPlaneHit(ray.origin, ray.direction, grabPlanePoint, grabPlaneNormal)
                    if (point != null) {
                        lastDragPoint = point
                        dragDistanceM = (point - ray.origin).length()
                        val moved = (point - lastSentPosition).length()
                        if (moved >= OBJECT_DRAG_MIN_MOVE_M && heldObjectId != null) {
                            val dtMs = min((sampledAtNs - lastUpdateNs) / 1_000_000L, OBJECT_DRAG_MAX_DT_MS)
                            val update = ObjectDragEvent.Moved(
                                held, heldHandNow, heldObjectId, grabOffsetInitial,
                                point, dtMs, sampledAtNs,
                            )
                            lastSentPosition = point
                            lastUpdateNs = sampledAtNs
                            updatesSentForHold++
                            emit(update)
                        }
                    }
                }
            }
        } else if (hand != null && hit != null) {
            // Not held: the hovering hand's fresh edge grabs.
            val edge = if (hand == PanelPointerHand.LEFT) leftEdge else rightEdge
            if (edge) {
                val ray = if (hand == PanelPointerHand.LEFT) leftRay else rightRay
                val obj = objects.firstOrNull { it.localId == hit.localId }
                if (obj != null && ray.valid) {
                    heldHit = hit
                    heldHand = hand
                    heldObjectId = obj.fullId
                    grabOffsetInitial = hit.point - obj.position
                    grabPlanePoint = hit.point
                    grabPlaneNormal = ray.direction.normalized()
                    lastSentPosition = hit.point
                    lastDragPoint = hit.point
                    lastUpdateNs = sampledAtNs
                    updatesSentForHold = 0
                    emit(ObjectDragEvent.Grabbed(hit, hand, obj.fullId, grabOffsetInitial, sampledAtNs))
                    // The drag point is the hit point at grab time.
                    dragDistanceM = hit.distanceM
                }
            }
        }
        val nowHeld = heldHit
        val nowHeldHand = heldHand
        if (nowHeld != null && dragDistanceM == null && lastDragPoint != null) {
            // Held with no fresh plane hit this frame: the laser
            // stays on the last drag point.
            val ray = if (nowHeldHand == PanelPointerHand.LEFT) leftRay else rightRay
            if (ray.valid) dragDistanceM = (lastDragPoint!! - ray.origin).length()
        }
        val state = ObjectDragState(
            hovering = hit != null || nowHeld != null,
            hand = if (nowHeld != null) nowHeldHand else hand,
            hit = nowHeld ?: hit,
            held = nowHeld != null,
            heldHit = nowHeld,
            heldHand = nowHeldHand,
            dragDistanceM = dragDistanceM,
            grabs = grabs,
            updates = updates,
            releases = releases,
            events = events,
            lastEvent = lastEvent,
            sampledAtNs = sampledAtNs,
        )
        lastState = state
        return state
    }

    private fun triggerOf(trigger: Float): Float =
        if (trigger.isFinite()) trigger else 0f

    private fun pressedOf(hand: PanelPointerHand): Boolean =
        if (hand == PanelPointerHand.LEFT) leftPressed else rightPressed

    private fun setPressed(hand: PanelPointerHand, pressed: Boolean) {
        if (hand == PanelPointerHand.LEFT) leftPressed = pressed else rightPressed = pressed
    }

    /**
     * Tracks one hand's trigger edge: true on the rising edge
     * (released → pressed past [PANEL_TRIGGER_PRESS]); false
     * otherwise. Falling under [PANEL_TRIGGER_RELEASE] re-arms.
     */
    private fun trackTrigger(hand: PanelPointerHand, trigger: Float): Boolean {
        if (!pressedOf(hand) && trigger >= PANEL_TRIGGER_PRESS) {
            setPressed(hand, true)
            return true
        }
        if (pressedOf(hand) && trigger <= PANEL_TRIGGER_RELEASE) setPressed(hand, false)
        return false
    }
}

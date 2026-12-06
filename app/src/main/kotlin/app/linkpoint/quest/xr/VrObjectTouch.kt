package app.linkpoint.quest.xr

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.PCode
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.Vec3
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * M6 object touch in-world — the laser pointer touches world
 * objects (docs/M6-OBJECT-TOUCH.md, step 23).
 *
 * Pure Kotlin, no Android imports: the Touch controllers' aim
 * rays (placed into region space by the frame loop — the
 * placement carries LOCAL into region space, docs/M2-RIG-
 * PLACEMENT.md) become a ray–OBB hit against the snapshot's
 * objects, a hover, and a tap on the trigger's press edge. A tap
 * is a grab followed at once by a degrab — the pair Lumiya's
 * TouchObjectFace sends (`Messages.objectGrab` /
 * `objectDeGrab`, Low 117 / 119) — and the region connect sends
 * it; this model only finds the hit and tracks the edge.
 *
 * Space: everything here is region space (SL world, z-up) — the
 * space the snapshot's objects live in, with world transforms
 * already resolved (linkset parents composed, see
 * `WorldSnapshot`'s contract). The frame loop places the LOCAL
 * aim rays before stepping this model, and builds the LOCAL
 * laser for the scene from the hit distance afterwards — the
 * placement is a rigid transform, so the distance is the same
 * in both spaces.
 *
 * What a hit is (honestly): the object's oriented bounding box
 * — the prim's scale as its full size, its position + rotation
 * as the box's frame. A sculpt or mesh prim is still a box
 * here: the hit may land on empty space inside the box, and a
 * thin sculpt may be missed where its mesh sticks out of the
 * box — the box is the first touch surface, not the final one.
 * Only plain prims are candidates (`pcode == PCode.PRIM`,
 * not an avatar, not worn on an attachment point — HUDs have
 * their own touch path, avatars are selected, not grabbed).
 * Linkset children are touchable: the snapshot carries their
 * world transform and their own local id, which is the id the
 * grab sends.
 *
 * Face numbering is the SL box order (wiki.secondlife.com/wiki/
 * Face — "Box: top (+z), -y, +x, +y, -x, hollow, bottom (-z),
 * path cut begin, path cut end", the first existing face being
 * face zero): +Z → 0, -Y → 1, +X → 2, +Y → 3, -X → 4, -Z → 5.
 * That is the uncut box's numbering — a path cut or a hollow
 * removes faces and shifts the numbers after it, which this
 * step does not account for (the OBB is the uncut box); a
 * cut/hollow prim's touch may name the wrong face, and that is
 * an on-device check item, not a silent correction. Twist is
 * the same: the faces are numbered in the prim's local frame
 * assuming no twist.
 *
 * The hit's `uv` is the raw face coordinate (0..1 across the
 * face: u along the first in-plane axis in x/y/z order, v along
 * the second — for a +Z face u is x and v is y; for a +X face u
 * is y and v is z; for a +Y face u is x and v is z). Whether a
 * face reads mirrored against the official viewer's mesh UVs is
 * an on-device check item. `st` is the texture coordinate after
 * the face's TE transform — the viewer's texture-matrix order
 * (translate(offset) · rotate(rotation) · scale(repeat) applied
 * to the uv), from the face's `FaceAppearance`; a face with no
 * TextureEntry reads st = uv (identity TE, never invented).
 * `objectLocalPoint` is the hit in the prim's local frame, in
 * metres — the frame `llDetectedTouchPos` reports.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How far the touch ray reaches (32 m — past arm's reach, inside the 128 m draw distance). */
const val OBJECT_TOUCH_MAX_DISTANCE_M: Float = 32f

/** One touch ray: an origin + a direction in region space, from one controller's aim pose. */
data class ObjectTouchRay(
    val origin: Vec3,
    val direction: Vec3,
    val valid: Boolean,
)

/**
 * One ray–OBB hit: the object the ray struck, the face it
 * entered, the distance along the ray, the hit point in region
 * space, the hit in the object's local frame (metres), and the
 * raw + TE-transformed face coordinates.
 */
data class ObjectTouchHit(
    val localId: Long,
    val faceIndex: Int,
    val distanceM: Float,
    val point: Vec3,
    val objectLocalPoint: Vec3,
    val uv: Vec3,
    val st: Vec3,
)

/** One tap: the trigger's press edge while hovering an object. */
data class ObjectTouchEvent(
    val hit: ObjectTouchHit,
    val hand: PanelPointerHand,
    val sampledAtNs: Long,
)

/**
 * The touch state for one frame: whether a hand hovers an
 * object (and with what hit), the latest tap, and the tap
 * count. [lastTouch] is the latest tap (null before the first);
 * [touches] is cumulative — the activity reads it for the
 * status line, the frame loop reads it to deliver each tap
 * once.
 */
data class ObjectTouchState(
    val hovering: Boolean,
    val hand: PanelPointerHand?,
    val hit: ObjectTouchHit?,
    val lastTouch: ObjectTouchEvent?,
    val touches: Int,
    val sampledAtNs: Long,
)

/**
 * The SL box face number for the OBB face the ray entered,
 * from the entry slab's axis + sign — the wiki's box order
 * (top +z, -y, +x, +y, -x, bottom -z), for the uncut box.
 */
fun boxFaceIndexForAxis(axis: Int, sign: Int): Int = when {
    axis == 2 && sign > 0 -> 0 // top (+z)
    axis == 1 && sign < 0 -> 1 // -y
    axis == 0 && sign > 0 -> 2 // +x
    axis == 1 && sign > 0 -> 3 // +y
    axis == 0 && sign < 0 -> 4 // -x
    axis == 2 && sign < 0 -> 5 // bottom (-z)
    else -> 0 // unreachable for a real slab entry — never a crash
}

/**
 * The raw face coordinate (0..1) for a hit point in the
 * object's local frame, on the given box face: u along the
 * first in-plane axis in x/y/z order, v along the second.
 */
fun boxFaceUv(localPoint: Vec3, half: Vec3, faceIndex: Int): Vec3 {
    val (a, ha, b, hb) = when (faceIndex) {
        2, 4 -> // +x / -x: the face is the YZ plane
            arrayOf(localPoint.y, half.y, localPoint.z, half.z)
        1, 3 -> // -y / +y: the face is the XZ plane
            arrayOf(localPoint.x, half.x, localPoint.z, half.z)
        else -> // +z / -z: the face is the XY plane
            arrayOf(localPoint.x, half.x, localPoint.y, half.y)
    }
    val u = (a + ha) / (2f * ha)
    val v = (b + hb) / (2f * hb)
    return Vec3(u, v, 0f)
}

/**
 * The face's texture coordinate after its TE transform — the
 * viewer's texture-matrix order: translate(offset) ·
 * rotate(rotation) · scale(repeat), applied to the raw uv.
 * A null appearance reads as the identity transform (st = uv).
 */
fun applyTextureTransform(uv: Vec3, appearance: FaceAppearance?): Vec3 {
    if (appearance == null) return uv
    val r = appearance.rotation
    val cosR = cos(r)
    val sinR = sin(r)
    val su = uv.x * appearance.repeatU
    val sv = uv.y * appearance.repeatV
    return Vec3(
        appearance.offsetU + cosR * su - sinR * sv,
        appearance.offsetV + sinR * su + cosR * sv,
        0f,
    )
}

private fun Vec3.isFiniteVec(): Boolean = x.isFinite() && y.isFinite() && z.isFinite()

/**
 * The ray–OBB intersection for one object: the slab test in
 * the object's local frame (the ray carried there by the
 * inverse rotation), the entry face from the slab the ray
 * entered through, the face UV + the TE-transformed st.
 * Returns null when the ray is malformed, the object has no
 * volume (a zero scale component), the ray misses the box, or
 * the hit is past [OBJECT_TOUCH_MAX_DISTANCE_M]. A ray that
 * starts inside the box hits the exit face — the wearer
 * standing inside a big prim still touches its far wall.
 * Never throws for a bad pose — a malformed ray is no hit,
 * never a crash.
 */
fun rayObjectHit(origin: Vec3, direction: Vec3, obj: SimObject): ObjectTouchHit? {
    if (!origin.isFiniteVec() || !direction.isFiniteVec()) return null
    val dirLength = direction.length()
    if (dirLength < 1e-6f) return null
    val dir = direction * (1f / dirLength)
    val half = Vec3(obj.scale.x * 0.5f, obj.scale.y * 0.5f, obj.scale.z * 0.5f)
    if (half.x <= 0f || half.y <= 0f || half.z <= 0f) return null
    val invRot = obj.rotation.inverse()
    val localOrigin = invRot.rotate(origin - obj.position)
    val localDir = invRot.rotate(dir)
    val o = floatArrayOf(localOrigin.x, localOrigin.y, localOrigin.z)
    val d = floatArrayOf(localDir.x, localDir.y, localDir.z)
    val h = floatArrayOf(half.x, half.y, half.z)
    var tmin = -Float.MAX_VALUE
    var tmax = Float.MAX_VALUE
    var entryAxis = -1
    var entrySign = 0
    var exitAxis = -1
    var exitSign = 0
    for (i in 0..2) {
        if (abs(d[i]) < 1e-9f) {
            // Parallel to this slab: inside it or missing it outright.
            if (o[i] < -h[i] || o[i] > h[i]) return null
            continue
        }
        var t1 = (-h[i] - o[i]) / d[i] // the -h plane
        var t2 = (h[i] - o[i]) / d[i] // the +h plane
        var s1 = -1
        if (t1 > t2) {
            val tmp = t1
            t1 = t2
            t2 = tmp
            s1 = 1
        }
        if (t1 > tmin) {
            tmin = t1
            entryAxis = i
            entrySign = s1
        }
        if (t2 < tmax) {
            tmax = t2
            exitAxis = i
            exitSign = -s1
        }
    }
    if (tmax < 0f || tmin > tmax) return null
    // The entry face when the ray starts outside, the exit face
    // when it starts inside (tmin < 0 then).
    val (t, axis, sign) = if (tmin >= 0f) {
        Triple(tmin, entryAxis, entrySign)
    } else {
        Triple(tmax, exitAxis, exitSign)
    }
    if (axis < 0 || t > OBJECT_TOUCH_MAX_DISTANCE_M) return null
    val faceIndex = boxFaceIndexForAxis(axis, sign)
    val localPoint = localOrigin + localDir * t
    val uv = boxFaceUv(localPoint, half, faceIndex)
    val st = applyTextureTransform(uv, obj.textures?.face(faceIndex))
    return ObjectTouchHit(
        localId = obj.localId,
        faceIndex = faceIndex,
        distanceM = t,
        point = origin + dir * t,
        objectLocalPoint = localPoint,
        uv = uv,
        st = st,
    )
}

/**
 * Whether an object is a touch candidate: a plain prim, not
 * an avatar, not worn on an attachment point. Linkset children
 * count (their world transform + own local id are in the
 * snapshot); avatars are selected, not grabbed, and HUDs have
 * their own touch path.
 */
fun isObjectTouchCandidate(obj: SimObject): Boolean =
    obj.pcode == PCode.PRIM && obj.attachmentPoint == 0

/**
 * The nearest ray–OBB hit among the snapshot's objects, or null
 * when no candidate is struck within range. A nearer object
 * always wins; a tie is the first in snapshot order — the
 * snapshot is store order, so the tie is stable per frame.
 */
fun pickObjectTouch(origin: Vec3, direction: Vec3, objects: List<SimObject>): ObjectTouchHit? {
    var best: ObjectTouchHit? = null
    for (obj in objects) {
        if (!isObjectTouchCandidate(obj)) continue
        val hit = rayObjectHit(origin, direction, obj) ?: continue
        if (best == null || hit.distanceM < best.distanceM) best = hit
    }
    return best
}

/**
 * The touch laser in the caller's space: from the aim start
 * along the aim direction to the hit (or to [maxLengthM] when
 * nothing is hit), so the wearer sees where they point even
 * off-object. The frame loop calls this with the LOCAL aim
 * pose + the hit distance — the placement is rigid, so the
 * distance is the same there. Returns null for a degenerate
 * ray (no start, no direction) — the scene draws nothing
 * rather than a zero-length box.
 */
fun objectTouchLaser(
    start: Vec3,
    direction: Vec3,
    hitDistanceM: Float?,
    maxLengthM: Float = PANEL_LASER_MAX_LENGTH_M,
): PanelLaser? {
    if (!start.isFiniteVec() || !direction.isFiniteVec()) return null
    val dirLength = direction.length()
    if (dirLength < 1e-6f) return null
    val dir = direction * (1f / dirLength)
    val length = hitDistanceM ?: maxLengthM
    if (length < 1e-4f || !length.isFinite()) return null
    return PanelLaser(start, start + dir * length)
}

/**
 * One controller's aim pose as a region-space touch ray: the
 * LOCAL aim position placed by the frame loop's rig placement,
 * and the aim direction — the orientation's -Z in LOCAL —
 * carried into region space through the placed rotation's +X
 * (the region forward: `placeRotationInRegion` maps the LOCAL
 * forward onto region +X, so the placed rotation is applied
 * to +X, never to -Z). Returns an invalid ray for a
 * malformed aim — the step then treats that hand as not
 * pointing, never as a crash.
 */
fun regionTouchRay(aim: XrSamplePose, rig: RigPlacement): ObjectTouchRay {
    if (!aim.valid) return ObjectTouchRay(Vec3.ZERO, Vec3(0f, 0f, -1f), false)
    if (aim.position.size != 3 || aim.orientation.size != 4) {
        return ObjectTouchRay(Vec3.ZERO, Vec3(0f, 0f, -1f), false)
    }
    if (!aim.position.all { it.isFinite() } || !aim.orientation.all { it.isFinite() }) {
        return ObjectTouchRay(Vec3.ZERO, Vec3(0f, 0f, -1f), false)
    }
    val origin = placePointInRegion(
        Vec3(aim.position[0].toFloat(), aim.position[1].toFloat(), aim.position[2].toFloat()),
        rig,
    )
    val direction = placeRotationInRegion(
        Quat(
            aim.orientation[0].toFloat(), aim.orientation[1].toFloat(),
            aim.orientation[2].toFloat(), aim.orientation[3].toFloat(),
        ),
        rig,
    ).rotate(Vec3(1f, 0f, 0f)).normalized()
    return ObjectTouchRay(origin, direction, true)
}

/**
 * The object-touch state machine. One instance per frame loop
 * (owned by the loop, not the sampler — the touch needs the
 * rig placement, which only the loop has); [step] is called
 * once per rendered frame while no panel is up, [idle] while
 * a panel is up (or there is no world yet).
 *
 * Hand rule: when both hands hover, the nearer hit points;
 * a tie goes to the right hand, the conventional pointer
 * hand — the same rule as the panel pointer. When neither
 * hovers there is no tap, only the laser (the loop builds it
 * from the hit distance).
 *
 * Tap rule: the trigger's press edge (rising past
 * [PANEL_TRIGGER_PRESS]) while the same hand hovers fires one
 * tap; a held trigger never repeats, and the trigger must fall
 * under [PANEL_TRIGGER_RELEASE] before the next press counts.
 * A press that starts before the hand hovers fires nothing —
 * the edge, not the level, is the tap. [idle] tracks the
 * triggers' edges while the touch is not stepping, so a press
 * held through a panel show / hide fires nothing when the
 * world returns — the same edge discipline as the panel
 * pointer's idle.
 */
class ObjectTouch {
    /** Taps fired so far this session. */
    var touches: Int = 0
        private set

    /** The latest tap, null before the first. */
    var lastTouch: ObjectTouchEvent? = null
        private set

    /** The latest state, null before the first step. */
    var lastState: ObjectTouchState? = null
        private set

    private var leftPressed: Boolean = false
    private var rightPressed: Boolean = false

    /** Forget all state (taps, trigger edges) — the harness / re-enter path. */
    fun reset() {
        touches = 0
        lastTouch = null
        lastState = null
        leftPressed = false
        rightPressed = false
    }

    /**
     * Tracks the triggers' edges while the touch is not
     * stepping (a panel is up, or there is no world yet): a
     * press held through the gap is already pressed when the
     * touch returns, so it fires nothing — the same edge rule
     * as [step], kept across the gap.
     */
    fun idle(leftTrigger: Float, rightTrigger: Float) {
        trackTrigger(PanelPointerHand.LEFT, triggerOf(leftTrigger))
        trackTrigger(PanelPointerHand.RIGHT, triggerOf(rightTrigger))
        lastState = null
    }

    /**
     * One frame's aim rays + triggers become the next touch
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
    ): ObjectTouchState {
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
        // The tap: the hovering hand's trigger edge, with
        // hysteresis. Both hands' edges are tracked every frame
        // whether or not they hover — a press that starts
        // off-object fires nothing when the hand wanders onto an
        // object still holding it; only a fresh edge while
        // hovering is a tap. A held trigger never repeats, and
        // the trigger must fall under PANEL_TRIGGER_RELEASE
        // before the next press counts.
        val leftEdge = trackTrigger(PanelPointerHand.LEFT, triggerOf(leftTrigger))
        val rightEdge = trackTrigger(PanelPointerHand.RIGHT, triggerOf(rightTrigger))
        if (hand != null && hit != null) {
            val edge = if (hand == PanelPointerHand.LEFT) leftEdge else rightEdge
            if (edge) {
                val tap = ObjectTouchEvent(hit, hand, sampledAtNs)
                touches++
                lastTouch = tap
            }
        }
        val state = ObjectTouchState(
            hovering = hit != null,
            hand = hand,
            hit = hit,
            lastTouch = lastTouch,
            touches = touches,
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

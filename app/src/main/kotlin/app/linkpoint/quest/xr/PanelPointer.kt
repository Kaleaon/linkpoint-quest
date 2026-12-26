package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.aimRotation
import kotlin.math.abs

/**
 * M4 panel interaction — the laser pointer + click on the M2 quad
 * panels (docs/M4-TOUCH-LOCOMOTION.md, step 3).
 *
 * Pure Kotlin, no Android imports: the Touch controllers' aim poses
 * ([XrControllerSample.aim]) + trigger floats become a ray against
 * the login panel, a hover in panel UV, a click event on the
 * trigger's press edge, and the laser beam the world scene draws.
 * The capture sampler steps one [PanelPointer] per sampled frame;
 * the frame loop mirrors the latest [PanelPointerState] for the
 * activity (status line) and the scene (laser).
 *
 * Space: everything here is OpenXR LOCAL space (Y-up, -Z forward),
 * the same space the panel pose ([VrPanelPose]) and the aim poses
 * live in — no avatar-local conversion, so the hit the pointer
 * reports is the hit against the quad layer the frame loop submits
 * for the same head pose.
 *
 * What a click does (honestly): M4 step 4 wires clicks to the
 * form's fields — the frame loop delivers each click to the
 * activity, which focuses the field under it, toggles the
 * checkbox, or logs in from the button (see LoginFormPixels.kt
 * + QuestVrActivity.onPanelClick). The panel shows the live form
 * now, so a click on a field does what the field says; a click
 * on a text field also opens the VR keyboard (VrKeyboard.kt,
 * M4 step 5) — typing is the keyboard, the system keyboard
 * on-device (unverified), or the flat form.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One ray–panel hit: UV in [0, 1]² (u left → right, v top → bottom), distance along the ray. */
data class PanelRayHit(
    val u: Float,
    val v: Float,
    val distanceM: Float,
    val point: Vec3,
) {
    // The hit UV and point never ride a
    // toString (M6 step 518).
    override fun toString(): String =
        "PanelRayHit(u=<redacted>, v=<redacted>, " +
            "distanceM=<redacted>, point=<redacted>)"
}

/** Which hand is pointing (the hand whose aim pose the ray comes from). */
enum class PanelPointerHand {
    LEFT,
    RIGHT,
}

/** One click: the trigger's press edge while hovering the panel. */
data class PanelClick(
    val u: Float,
    val v: Float,
    val hand: PanelPointerHand,
    val sampledAtNs: Long,
) {
    // The click UV never rides a toString
    // (M6 step 518).
    override fun toString(): String =
        "PanelClick(u=<redacted>, v=<redacted>, " +
            "hand=$hand, sampledAtNs=$sampledAtNs)"
}

/**
 * The laser beam for the scene: from the controller to the
 * hit (or to max length). [hit] is true only when the beam
 * ends on the panel / object it strikes (M6 step 535) —
 * a beam at max length struck nothing, and the scene
 * colours it apart so the wearer can tell pointing at
 * something from pointing past it.
 */
data class PanelLaser(
    val start: Vec3,
    val end: Vec3,
    val hit: Boolean = false,
) {
    // The laser endpoints never ride a
    // toString (M6 step 518); the hit
    // flag stays.
    override fun toString(): String =
        "PanelLaser(start=<redacted>, " +
            "end=<redacted>, hit=$hit)"
}

/**
 * The pointer's state for one frame: whether a hand hovers the
 * panel (and with what hit), the laser to draw, and the click
 * record. [lastClick] is the latest click (null before the first);
 * [click] counts are cumulative — the activity reads them for the
 * status line, the form-content chunk reads [lastClick] for its
 * fields.
 */
data class PanelPointerState(
    val hovering: Boolean,
    val hand: PanelPointerHand?,
    val hit: PanelRayHit?,
    val laser: PanelLaser?,
    val lastClick: PanelClick?,
    val clicks: Int,
    val sampledAtNs: Long,
) {
    // The hit, laser and last click whole never
    // ride a toString (M6 step 518).
    override fun toString(): String =
        "PanelPointerState(hovering=$hovering, " +
            "hand=$hand, " +
            "hit=<redacted:${hit != null}>, " +
            "laser=<redacted:${laser != null}>, " +
            "lastClick=<redacted:${lastClick != null}>, " +
            "clicks=$clicks, sampledAtNs=$sampledAtNs)"
}

/** The laser beam as a scene plan: centre + rotation + scale for the shared unit cube. */
data class PanelLaserPlan(
    val center: Vec3,
    val rotation: Quat,
    val scale: Vec3,
) {
    // The laser plan's centre and rotation never
    // ride a toString (M6 step 518).
    override fun toString(): String =
        "PanelLaserPlan(center=<redacted>, " +
            "rotation=<redacted>, scale=<redacted>)"
}

/** The trigger must pass this float to count as a press (0..1). */
const val PANEL_TRIGGER_PRESS: Float = 0.75f

/** The trigger must fall under this float to re-arm after a press (hysteresis — a held trigger never re-clicks). */
const val PANEL_TRIGGER_RELEASE: Float = 0.25f

/** How far the laser reaches when it hits nothing (3 m — past the panel, into the world). */
const val PANEL_LASER_MAX_LENGTH_M: Float = 3f

/**
 * How long a pointer state may stand without a fresh capture
 * sample before it expires (M6 step 840,
 * docs/M6-PANEL-POINTER-EXPIRY.md). The pointer only steps on
 * a solved frame, so a capture feed that fails for good used
 * to leave the hover + laser frozen on the panel forever.
 * Half a second matches the face frame's and the object
 * drag's windows: brief dropouts keep the pointer, a lost
 * feed clears it.
 */
const val PANEL_POINTER_MAX_SAMPLE_GAP_NS: Long = 500_000_000L

/** The laser beam's thickness in metres at 1 m (5 mm — visible, not a rope). */
const val PANEL_LASER_THICKNESS_M: Float = 0.005f

/** The laser beam's largest thickness in metres (2.5 cm — a far beam stays visible without becoming a plank, M6 step 538). */
const val PANEL_LASER_MAX_THICKNESS_M: Float = 0.025f

/** The hit marker's size in metres at 1 m (2 cm — a dot the eye finds at the strike, M6 step 536). */
const val LASER_HIT_MARKER_SIZE_M: Float = 0.02f

/** The hit marker's largest size in metres (25 cm — a far strike stays findable without swallowing it, M6 step 537). */
const val LASER_HIT_MARKER_MAX_SIZE_M: Float = 0.25f

/**
 * Smallest aim/panel quaternion norm that still names a
 * rotation (M6 step 543, docs/M6-PANEL-POINTER-QUAT.md).
 * Below it the pose is degenerate — no direction stands —
 * and the ray is no hit rather than an invented forward
 * aim or panel facing (the trunk's rotate maps a zero
 * quaternion to identity). Same floor as the capture
 * indicator's (step 542).
 */
const val PANEL_POINTER_MIN_QUAT_NORM: Double = 1e-6

/**
 * [orientation] (xyzw) as a unit [Quat], or null when it
 * names no rotation: wrong size, a non-finite entry, or a
 * norm under [PANEL_POINTER_MIN_QUAT_NORM] (step 543). A
 * non-unit quaternion is normalised, dividing by the
 * largest component first so a huge but finite quaternion
 * cannot overflow its own norm — the step-542 rule, for
 * the pointer's aim and panel poses.
 */
internal fun normalizedPanelQuat(orientation: DoubleArray): Quat? {
    if (orientation.size != 4) return null
    if (!orientation.all { it.isFinite() }) return null
    val maxAbs = orientation.maxOf { abs(it) }
    if (maxAbs == 0.0) return null
    val scaled = DoubleArray(4) { orientation[it] / maxAbs }
    val scaledNorm = kotlin.math.sqrt(scaled.sumOf { it * it })
    val norm = maxAbs * scaledNorm
    if (!norm.isFinite() || norm < PANEL_POINTER_MIN_QUAT_NORM) return null
    return Quat(
        (scaled[0] / scaledNorm).toFloat(),
        (scaled[1] / scaledNorm).toFloat(),
        (scaled[2] / scaledNorm).toFloat(),
        (scaled[3] / scaledNorm).toFloat(),
    )
}

/**
 * The ray–quad intersection for one aim pose against the panel:
 * the aim ray (origin = aim position, direction = aim orientation
 * applied to -Z, the OpenXR aim convention) against the panel
 * plane (centre + normal = the panel orientation's +Z, which
 * faces the wearer), checked against the panel's half extents.
 * Returns null when the aim is invalid, either quaternion is
 * degenerate (step 543 — a zero aim or panel orientation names
 * no direction, and must not read as identity), the ray is
 * parallel to the panel, the panel is behind the ray, the ray
 * strikes the panel's back face (the panel is one-sided — a
 * controller past it does not point at it), or the strike falls
 * outside the quad. Non-unit quaternions are normalised first,
 * so the hit UV is the stated quad's whatever scale the runtime
 * reported. Never throws for a bad pose — a malformed aim is no
 * hit, never a crash.
 */
fun panelRayHit(
    aim: XrSamplePose,
    panelPose: VrPanelPose,
    geometry: VrPanelGeometry,
): PanelRayHit? {
    if (!aim.valid) return null
    if (aim.position.size != 3 || aim.orientation.size != 4) return null
    // M6 step 568: a finite position past
    // the Float range narrowed to infinity,
    // the ray math went NaN, every NaN
    // comparison read false, and a NaN hit
    // (UV, distance, point) stood as a
    // hover/click. Past Float range is no
    // hit, like a non-finite entry.
    if (!aim.position.all { it.isFinite() && it.toFloat().isFinite() } ||
        !aim.orientation.all { it.isFinite() }
    ) return null
    if (panelPose.position.size != 3 || panelPose.orientation.size != 4) return null
    if (!panelPose.position.all { it.isFinite() && it.toFloat().isFinite() } ||
        !panelPose.orientation.all { it.isFinite() }
    ) return null
    val origin = Vec3(
        aim.position[0].toFloat(), aim.position[1].toFloat(), aim.position[2].toFloat(),
    )
    val aimQuat = normalizedPanelQuat(aim.orientation) ?: return null
    val direction = aimQuat.rotate(Vec3(0f, 0f, -1f)).normalized()
    val panelQuat = normalizedPanelQuat(panelPose.orientation) ?: return null
    val centre = Vec3(
        panelPose.position[0].toFloat(), panelPose.position[1].toFloat(), panelPose.position[2].toFloat(),
    )
    val right = panelQuat.rotate(Vec3(1f, 0f, 0f))
    val up = panelQuat.rotate(Vec3(0f, 1f, 0f))
    val normal = panelQuat.rotate(Vec3(0f, 0f, 1f))
    // The ray strikes the front face only: it approaches from the
    // +Z side, so the direction must oppose the normal.
    val denom = direction.dot(normal)
    if (abs(denom) < 1e-6f) return null
    if (denom >= 0f) return null
    val t = (centre - origin).dot(normal) / denom
    if (t <= 0f) return null
    val point = origin + direction * t
    val local = point - centre
    val x = local.dot(right)
    val y = local.dot(up)
    val halfW = geometry.widthM / 2f
    val halfH = geometry.heightM / 2f
    if (abs(x) > halfW || abs(y) > halfH) return null
    return PanelRayHit(
        u = (x + halfW) / geometry.widthM,
        // v runs top → bottom: the panel's +Y edge is the texture's top row.
        v = (halfH - y) / geometry.heightM,
        distanceM = t,
        point = point,
    )
}

/**
 * The laser beam's thickness for a beam [lengthM] metres long
 * (M6 step 538): [baseThicknessM] at 1 m, growing in proportion
 * so a beam striking across the region keeps its apparent
 * thickness instead of thinning to nothing — the same rule
 * step 537 gave the hit marker — never below the base on a
 * near panel and never past [PANEL_LASER_MAX_THICKNESS_M],
 * where a thicker beam would hide what it points at. Null for
 * a non-finite or non-positive length or base.
 */
fun laserThicknessFor(
    lengthM: Float,
    baseThicknessM: Float = PANEL_LASER_THICKNESS_M,
): Float? {
    if (!lengthM.isFinite() || lengthM <= 0f) return null
    if (!baseThicknessM.isFinite() || baseThicknessM <= 0f) return null
    return (baseThicknessM * lengthM)
        .coerceAtLeast(baseThicknessM)
        .coerceAtMost(PANEL_LASER_MAX_THICKNESS_M)
}

/**
 * The laser beam as a scene plan: the unit cube scaled to
 * (length, thickness, thickness) with its +X along the beam, so
 * the scene draws it with the same [Geometry.transform] the proxy
 * parts use, the thickness sized by [laserThicknessFor] from
 * the beam's length (step 538). Returns null for a degenerate
 * beam (start == end), a non-finite endpoint, or a
 * non-positive thickness — the scene draws nothing rather
 * than a zero-length or malformed box.
 */
fun planPanelLaser(laser: PanelLaser, thicknessM: Float = PANEL_LASER_THICKNESS_M): PanelLaserPlan? {
    val start = laser.start
    val end = laser.end
    if (!start.x.isFinite() || !start.y.isFinite() || !start.z.isFinite()) return null
    if (!end.x.isFinite() || !end.y.isFinite() || !end.z.isFinite()) return null
    val delta = end - start
    val length = delta.length()
    if (length < 1e-4f || !length.isFinite()) return null
    val thickness = laserThicknessFor(length, thicknessM) ?: return null
    val direction = delta * (1f / length)
    return PanelLaserPlan(
        center = start + delta * 0.5f,
        rotation = aimRotation(direction, Vec3(0f, 1f, 0f)),
        scale = Vec3(length, thickness, thickness),
    )
}

/**
 * The hit marker's size for a strike [distanceM] metres away
 * (M6 step 537): [baseSizeM] at 1 m, growing in proportion so
 * the dot keeps its apparent size on a far object instead of
 * shrinking to nothing, never below the base on a near panel
 * and never past [LASER_HIT_MARKER_MAX_SIZE_M], where a bigger
 * cube would swallow the strike it marks. Null for a
 * non-finite or non-positive distance or base.
 */
fun laserHitMarkerSizeFor(
    distanceM: Float,
    baseSizeM: Float = LASER_HIT_MARKER_SIZE_M,
): Float? {
    if (!distanceM.isFinite() || distanceM <= 0f) return null
    if (!baseSizeM.isFinite() || baseSizeM <= 0f) return null
    return (baseSizeM * distanceM)
        .coerceAtLeast(baseSizeM)
        .coerceAtMost(LASER_HIT_MARKER_MAX_SIZE_M)
}

/**
 * The hit marker as a scene plan (M6 step 536): a small cube
 * centred on the strike point, so where the beam lands reads
 * at a glance instead of only where it ends, sized by
 * [laserHitMarkerSizeFor] from the beam's length (step 537).
 * Null when the beam struck nothing (step 535's dim-grey
 * beam gets no dot — a marker would claim a strike that
 * never happened), when either endpoint is not finite, for
 * a degenerate beam, or for a non-positive size.
 * Axis-aligned on purpose: the dot marks a point, not a face.
 */
fun planLaserHitMarker(
    laser: PanelLaser,
    sizeM: Float = LASER_HIT_MARKER_SIZE_M,
): PanelLaserPlan? {
    if (!laser.hit) return null
    val start = laser.start
    val end = laser.end
    if (!start.x.isFinite() || !start.y.isFinite() || !start.z.isFinite()) return null
    if (!end.x.isFinite() || !end.y.isFinite() || !end.z.isFinite()) return null
    val distanceM = (end - start).length()
    if (distanceM < 1e-4f) return null
    val size = laserHitMarkerSizeFor(distanceM, sizeM) ?: return null
    return PanelLaserPlan(
        center = end,
        rotation = Quat(0f, 0f, 0f, 1f),
        scale = Vec3(size, size, size),
    )
}

/**
 * The panel pointer state machine. One instance per VR session
 * (owned by the capture sampler); [step] is called once per
 * sampled frame with the frame's controllers + head pose. Never
 * throws for a bad aim or trigger — a non-finite trigger reads as
 * released, an invalid aim is no ray.
 *
 * Hand rule: when both hands hover, the nearer hit points (the
 * wearer points with the closer hand); a tie goes to the right
 * hand, the conventional pointer hand. When neither hovers, the
 * laser still draws — from the right hand's aim when valid, else
 * the left's — ending at max length, so the wearer sees where
 * they point even off-panel. With no valid aim at all there is no
 * laser and no hover.
 *
 * Click rule: the trigger's press edge (rising past
 * [PANEL_TRIGGER_PRESS]) while the same hand hovers fires one
 * click; a held trigger never repeats, and the trigger must fall
 * under [PANEL_TRIGGER_RELEASE] before the next press counts.
 * A press that starts before the hand hovers fires nothing — the
 * edge, not the level, is the click.
 */
class PanelPointer {
    /** Clicks fired so far this session. */
    var clicks: Int = 0
        private set

    /** The latest click, null before the first. */
    var lastClick: PanelClick? = null
        private set

    /** The latest state, null before the first step. */
    var lastState: PanelPointerState? = null
        private set

    /** Standing states dropped by the sample-gap expiry (M6 step 840). */
    var statesExpired: Int = 0
        private set

    private var leftPressed: Boolean = false
    private var rightPressed: Boolean = false
    /** When the pointer last stepped on a fresh sample, null before the first (M6 step 840). */
    private var lastSteppedAtNs: Long? = null

    /** Forget all state (clicks, trigger edges) — the harness / re-enter path. */
    fun reset() {
        clicks = 0
        lastClick = null
        lastState = null
        statesExpired = 0
        lastSteppedAtNs = null
        leftPressed = false
        rightPressed = false
    }

    /**
     * Drop a standing pointer state whose last fresh sample is
     * older than [PANEL_POINTER_MAX_SAMPLE_GAP_NS] at [nowNs]
     * (M6 step 840): the hover and laser clear, so nothing
     * keeps claiming the wearer points at a panel the capture
     * feed stopped reporting. A brief dropout inside the
     * window keeps everything, and a clock that ran backwards
     * expires too (the state's age cannot be known). The
     * click record and the trigger edges stand: a trigger
     * still held when sampling resumes does not re-click,
     * exactly as after [idle]. Returns true when a state
     * expired.
     */
    fun expireStale(nowNs: Long): Boolean {
        if (lastState == null) return false
        val last = lastSteppedAtNs ?: return false
        val ageNs = nowNs - last
        if (ageNs in 0..PANEL_POINTER_MAX_SAMPLE_GAP_NS) return false
        lastState = null
        statesExpired++
        return true
    }

    /**
     * Tracks the triggers' edges while the panel is hidden (no
     * hover, no click, no state): a press held through a hide /
     * show is already pressed when the panel returns, so it fires
     * nothing — the same edge rule as [step], kept across the
     * panel's visibility. The sampler calls this instead of
     * [step] while the panel is down.
     */
    fun idle(left: XrControllerSample, right: XrControllerSample) {
        trackTrigger(PanelPointerHand.LEFT, triggerOf(left))
        trackTrigger(PanelPointerHand.RIGHT, triggerOf(right))
        lastState = null
    }

    /**
     * One frame's controllers + head pose become the next pointer
     * state. [headPosition] / [headOrientation] are the located
     * head pose in LOCAL space (the same pose the frame loop's
     * panel layer is built from, so the hit matches the submitted
     * quad exactly). [sampledAtNs] is the frame's monotonic time.
     */
    fun step(
        left: XrControllerSample,
        right: XrControllerSample,
        headPosition: DoubleArray,
        headOrientation: DoubleArray,
        geometry: VrPanelGeometry,
        sampledAtNs: Long,
    ): PanelPointerState {
        lastSteppedAtNs = sampledAtNs
        val panelPose = try {
            placePanelInFrontOfHead(headPosition, headOrientation, geometry)
        } catch (e: IllegalArgumentException) {
            // A malformed head pose places no panel — the frame
            // loop already skips such a frame; the pointer
            // reports no hover and no laser rather than throwing.
            val state = PanelPointerState(
                hovering = false, hand = null, hit = null, laser = null,
                lastClick = lastClick, clicks = clicks, sampledAtNs = sampledAtNs,
            )
            lastState = state
            return state
        }
        val leftHit = panelRayHit(left.aim, panelPose, geometry)
        val rightHit = panelRayHit(right.aim, panelPose, geometry)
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
        // The laser: from the pointing hand to the hit, or from
        // the right hand (else the left) to max length when
        // nothing hovers — the wearer sees where they point even
        // off-panel. No valid aim at all means no laser.
        val laser = laserFor(hand, hit, left, right)
        // The click: the hovering hand's trigger edge, with
        // hysteresis. Both hands' edges are tracked every frame
        // whether or not they hover — a press that starts
        // off-panel fires nothing when the hand wanders onto the
        // panel still holding it; only a fresh edge while hovering
        // is a click. A held trigger never repeats, and the
        // trigger must fall under PANEL_TRIGGER_RELEASE before
        // the next press counts.
        val leftEdge = trackTrigger(PanelPointerHand.LEFT, triggerOf(left))
        val rightEdge = trackTrigger(PanelPointerHand.RIGHT, triggerOf(right))
        if (hand != null && hit != null) {
            val edge = if (hand == PanelPointerHand.LEFT) leftEdge else rightEdge
            if (edge) {
                val click = PanelClick(hit.u, hit.v, hand, sampledAtNs)
                clicks++
                lastClick = click
            }
        }
        val state = PanelPointerState(
            hovering = hit != null,
            hand = hand,
            hit = hit,
            laser = laser,
            lastClick = lastClick,
            clicks = clicks,
            sampledAtNs = sampledAtNs,
        )
        lastState = state
        return state
    }

    private fun triggerOf(controller: XrControllerSample): Float =
        if (controller.trigger.isFinite()) controller.trigger else 0f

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

    private fun laserFor(
        hand: PanelPointerHand?,
        hit: PanelRayHit?,
        left: XrControllerSample,
        right: XrControllerSample,
    ): PanelLaser? {
        if (hand != null && hit != null) {
            val controller = if (hand == PanelPointerHand.LEFT) left else right
            val start = aimPosition(controller) ?: return null
            return PanelLaser(start, hit.point, hit = true)
        }
        // No hover: the right hand points when its aim is valid,
        // else the left; the beam ends at max length.
        val controller = when {
            right.aim.valid -> right
            left.aim.valid -> left
            else -> return null
        }
        val start = aimPosition(controller) ?: return null
        val direction = aimDirection(controller) ?: return null
        return PanelLaser(start, start + direction * PANEL_LASER_MAX_LENGTH_M)
    }

    private fun aimPosition(controller: XrControllerSample): Vec3? {
        val p = controller.aim.position
        // M6 step 568: past Float range the
        // laser start narrowed to infinity.
        if (p.size != 3 || !p.all { it.isFinite() && it.toFloat().isFinite() }) return null
        return Vec3(p[0].toFloat(), p[1].toFloat(), p[2].toFloat())
    }

    private fun aimDirection(controller: XrControllerSample): Vec3? {
        // Degenerate aim names no direction (step 543): no
        // laser, never an invented forward beam.
        val q = normalizedPanelQuat(controller.aim.orientation) ?: return null
        return q.rotate(Vec3(0f, 0f, -1f)).normalized()
    }
}

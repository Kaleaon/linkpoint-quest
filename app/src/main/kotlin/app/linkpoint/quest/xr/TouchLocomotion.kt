package app.linkpoint.quest.xr

import app.linkpoint.core.net.AgentControl
import app.linkpoint.core.tracking.wrapAngle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * M4 Touch input + thumbstick locomotion (docs/M4-TOUCH-LOCOMOTION.md).
 *
 * Pure Kotlin, no Android imports: the Touch buttons + thumbstick
 * axes the native sampler reads ([XrControllerSample]) become the
 * grid's AgentUpdate control flags ([AgentControl]) + a yaw offset
 * the posed update turns the avatar by. The frame loop feeds one
 * [TouchState] per sampled frame; [Locomotion] owns the stateful
 * bits (fly toggle, snap-turn cooldown + re-arm, the jump latch)
 * and the region connect reads the latest [LocomotionIntent].
 *
 * The input → flag mapping (the SL protocol's AgentUpdate
 * control flags, vendored in [AgentControl]):
 * - Left thumbstick: Y is forward/back (stick-up +Y is forward,
 *   the OpenXR convention — first-run-on-hardware confirms the
 *   sign), X is strafe (stick-right +X is right). Full deflection
 *   runs (FAST_AT / FAST_LEFT).
 * - Right thumbstick X: snap turn, 30° a step, 250 ms cooldown,
 *   re-armed by returning under 0.3. Stick-right turns right —
 *   the yaw offset decreases, in the avatar-local convention
 *   (yaw from +X toward +Y, [yawOf]).
 * - Right thumbstick Y: fly up / down, only while flying —
 *   ignored on the ground.
 * - A (right primary): jump on the ground, rise in the air — a
 *   latched UP_POS (see [JUMP_LATCH_NS]).
 * - B (right secondary): toggles flying (the FLY flag rides the
 *   update while flying).
 * - X / Y (left primary / secondary) and menu are reported in
 *   the state and unbound in this chunk — no action, no flag.
 *
 * Sampling honesty: the per-frame touch state is sampled at
 * ~72 Hz but AgentUpdate goes out at 1 Hz, so a brief button
 * press can fall between two updates. The jump press is latched
 * ([JUMP_LATCH_NS]) so at least one update carries it; whether a
 * held UP_POS re-jumps on landing is a first-run-on-grid tuning
 * item, and the latch length is the knob. The snap-turn yaw
 * offset is accumulated state, not a per-frame signal — a stale
 * intent keeps the last offset (the avatar does not snap back),
 * while the movement flags go to 0 when the intent is stale.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One hand's Touch state for one frame: thumbstick axes + face-button bitmask. */
data class TouchHand(
    val thumbstickX: Float,
    val thumbstickY: Float,
    val buttons: Int,
) {
    // The stick axes never ride a toString
    // (M6 step 518).
    override fun toString(): String =
        "TouchHand(thumbstickX=<redacted>, " +
            "thumbstickY=<redacted>, buttons=$buttons)"
}

/** Both hands' Touch state for one frame, stamped with the sample time. */
data class TouchState(
    val left: TouchHand,
    val right: TouchHand,
    val sampledAtNs: Long,
) {
    // The hands whole never ride a toString
    // (M6 step 524).
    override fun toString(): String =
        "TouchState(left=<redacted>, " +
            "right=<redacted>, " +
            "sampledAtNs=$sampledAtNs)"
}

/** Builds a [TouchState] from a sample's two controllers (see [XrControllerSample]). */
fun touchStateFrom(left: XrControllerSample, right: XrControllerSample, sampledAtNs: Long): TouchState =
    TouchState(
        left = TouchHand(left.thumbstickX, left.thumbstickY, left.buttons),
        right = TouchHand(right.thumbstickX, right.thumbstickY, right.buttons),
        sampledAtNs = sampledAtNs,
    )

/**
 * One locomotion step's output: the control flags for the next
 * AgentUpdate, the accumulated snap-turn yaw offset, the flying
 * state, whether the jump latch is currently held, the move
 * magnitude (0..1, for the status line), and the sample time the
 * intent was computed from.
 */
data class LocomotionIntent(
    val controlFlags: Long,
    val yawOffsetRadians: Float,
    val flying: Boolean,
    val jumpPressed: Boolean,
    val moveMagnitude: Float,
    val sampledAtNs: Long,
) {
    // The yaw offset and move magnitude never
    // ride a toString (M6 step 518).
    override fun toString(): String =
        "LocomotionIntent(controlFlags=$controlFlags, " +
            "yawOffsetRadians=<redacted>, " +
            "flying=$flying, jumpPressed=$jumpPressed, " +
            "moveMagnitude=<redacted>, " +
            "sampledAtNs=$sampledAtNs)"
}

/** The thumbstick dead zone: smaller deflections are stick noise, never movement. */
const val LOCOMOTION_DEAD_ZONE: Float = 0.15f

/** Full deflection past this magnitude runs (FAST_AT / FAST_LEFT). */
const val LOCOMOTION_RUN_THRESHOLD: Float = 0.85f

/** One snap-turn step: 30°. */
const val SNAP_TURN_RADIANS: Float = (PI / 6).toFloat()

/** The stick must pass this deflection to take a snap-turn step. */
const val SNAP_TURN_THRESHOLD: Float = 0.7f

/** The stick must return under this deflection to re-arm the next snap-turn step. */
const val SNAP_TURN_REARM: Float = 0.3f

/** Minimum time between snap-turn steps. */
const val SNAP_TURN_COOLDOWN_NS: Long = 250_000_000L

/**
 * How long a jump press (A) latches UP_POS for: the AgentUpdate
 * loop runs at 1 Hz, so the latch must outlast one interval to
 * guarantee at least one update carries the press.
 */
const val JUMP_LATCH_NS: Long = 1_200_000_000L

/** A locomotion intent older than this is stale — the movement flags go to 0 (docs/M4-TOUCH-LOCOMOTION.md). */
const val LOCOMOTION_MAX_AGE_NS: Long = 2_000_000_000L

/** How far in the future an intent's timestamp may sit and still count as fresh (same rule as the pose). */
const val LOCOMOTION_FUTURE_SKEW_NS: Long = 250_000_000L

/**
 * The Touch → locomotion state machine. One instance per VR
 * session (owned by the capture sampler); [step] is called once
 * per sampled frame with the frame's touch state. Never throws
 * for a bad stick value — a non-finite axis reads as centred.
 */
class Locomotion {
    /** Whether the avatar is flying (B toggles it). */
    var flying: Boolean = false
        private set

    /** The accumulated snap-turn yaw offset, wrapped to (-π, π]. */
    var yawOffsetRadians: Float = 0f
        private set

    /** The latest intent, null before the first step. */
    var lastIntent: LocomotionIntent? = null
        private set

    private var previousLeftButtons: Int = 0
    private var previousRightButtons: Int = 0
    private var snapArmed: Boolean = true
    private var lastSnapTurnNs: Long? = null
    private var jumpLatchedUntilNs: Long = -1L

    /** Forget all state (fly, yaw offset, latch, snap-turn arm) — the harness / re-enter path. */
    fun reset() {
        flying = false
        yawOffsetRadians = 0f
        lastIntent = null
        previousLeftButtons = 0
        previousRightButtons = 0
        snapArmed = true
        lastSnapTurnNs = null
        jumpLatchedUntilNs = -1L
    }

    /**
     * One frame's touch state becomes the next intent. [nowNs]
     * is the frame's monotonic time (the sample's display time —
     * the same clock domain the region connect freshness-checks
     * against).
     */
    fun step(touch: TouchState, nowNs: Long): LocomotionIntent {
        // Button edges (pressed this frame, not held): A jumps /
        // rises, B toggles flying. X / Y / menu are unbound.
        val aPressed = isPressed(touch.right.buttons, previousRightButtons, TOUCH_BUTTON_PRIMARY)
        val bPressed = isPressed(touch.right.buttons, previousRightButtons, TOUCH_BUTTON_SECONDARY)
        previousLeftButtons = touch.left.buttons
        previousRightButtons = touch.right.buttons

        if (bPressed) flying = !flying
        if (aPressed) jumpLatchedUntilNs = nowNs + JUMP_LATCH_NS
        val jumpActive = jumpLatchedUntilNs >= 0L && nowNs <= jumpLatchedUntilNs

        // Snap turn: the stick must cross the threshold while
        // armed, then return under the re-arm line before the
        // next step — holding the stick over never repeats, and
        // the cooldown paces repeated steps. Stick-right turns
        // right: the yaw offset decreases.
        val rightX = finite(touch.right.thumbstickX)
        if (abs(rightX) < SNAP_TURN_REARM) snapArmed = true
        val lastTurn = lastSnapTurnNs
        if (snapArmed && abs(rightX) >= SNAP_TURN_THRESHOLD &&
            (lastTurn == null || nowNs - lastTurn >= SNAP_TURN_COOLDOWN_NS)
        ) {
            yawOffsetRadians = wrapAngle(
                yawOffsetRadians + if (rightX > 0f) -SNAP_TURN_RADIANS else SNAP_TURN_RADIANS,
            )
            lastSnapTurnNs = nowNs
            snapArmed = false
        }

        // Move: left stick, dead-zoned per axis. Forward is the
        // stick's +Y (OpenXR convention), strafe-right the +X.
        val forward = deadZone(finite(touch.left.thumbstickY))
        val strafe = deadZone(finite(touch.left.thumbstickX))
        val magnitude = sqrt(forward * forward + strafe * strafe).coerceIn(0f, 1f)
        var flags = 0L
        if (forward > 0f) flags = flags or AgentControl.AT_POS
        if (forward < 0f) flags = flags or AgentControl.AT_NEG
        if (strafe > 0f) flags = flags or AgentControl.LEFT_NEG
        if (strafe < 0f) flags = flags or AgentControl.LEFT_POS
        if (magnitude > LOCOMOTION_RUN_THRESHOLD) {
            if (forward != 0f) flags = flags or AgentControl.FAST_AT
            if (strafe != 0f) flags = flags or AgentControl.FAST_LEFT
        }
        if (flying) {
            flags = flags or AgentControl.FLY
            // Fly up / down on the right stick's Y, only while
            // flying — ignored on the ground.
            val up = deadZone(finite(touch.right.thumbstickY))
            if (up > 0f) flags = flags or AgentControl.UP_POS
            if (up < 0f) flags = flags or AgentControl.UP_NEG
        }
        if (jumpActive) flags = flags or AgentControl.UP_POS

        val intent = LocomotionIntent(
            controlFlags = flags,
            yawOffsetRadians = yawOffsetRadians,
            flying = flying,
            jumpPressed = jumpActive,
            moveMagnitude = magnitude,
            sampledAtNs = touch.sampledAtNs,
        )
        lastIntent = intent
        return intent
    }

    private fun isPressed(buttons: Int, previous: Int, bit: Int): Boolean =
        (buttons and bit) != 0 && (previous and bit) == 0

    private fun finite(v: Float): Float = if (v.isFinite()) v else 0f

    private fun deadZone(v: Float): Float = if (abs(v) < LOCOMOTION_DEAD_ZONE) 0f else v

    companion object {
        /**
         * Freshness for a locomotion intent at [nowNs] (both in
         * the runtime's monotonic nanosecond clock): the same
         * 2 s window + 250 ms future skew as the solved pose —
         * a stale intent sends no movement flags, but its yaw
         * offset is accumulated state and is still read.
         */
        fun isFresh(intent: LocomotionIntent, nowNs: Long): Boolean {
            val age = nowNs - intent.sampledAtNs
            return age >= -LOCOMOTION_FUTURE_SKEW_NS && age <= LOCOMOTION_MAX_AGE_NS
        }
    }
}

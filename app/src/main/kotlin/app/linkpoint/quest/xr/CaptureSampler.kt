package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.core.tracking.ArmIkSolver
import app.linkpoint.core.tracking.AvatarShape
import app.linkpoint.core.tracking.HandMapper
import app.linkpoint.core.tracking.HandSide
import app.linkpoint.core.tracking.JointId
import app.linkpoint.core.tracking.JointPose
import app.linkpoint.core.tracking.OneEuroFilter
import app.linkpoint.core.tracking.Provenance
import app.linkpoint.core.tracking.TorsoEstimator
import app.linkpoint.core.tracking.TrackedPose
import app.linkpoint.core.tracking.pitchOf
import app.linkpoint.core.tracking.wrapAngle
import app.linkpoint.core.tracking.yawOf
import kotlin.math.asin
import kotlin.math.atan2

/**
 * The M3 capture feed (docs/M3-SAMPLING.md): one native sample +
 * the head pose per frame become one solved [TrackedPose] — the
 * first live signal the core pose package (docs/TRACKING.md) has
 * ever consumed.
 *
 * Pure Kotlin, no Android imports. The sampler is created once
 * per VR session (after the capture is created) and owns the
 * stateful solvers: the [TorsoEstimator] (body yaw + crouch
 * follow the head across frames) and the gaze One-Euro filters.
 * The frame loop calls [sampleFrame] after locating the views;
 * a failed sample never fails the frame — it is counted, the
 * previous pose stands, and the loop renders on.
 *
 * Space: the sample and the head pose arrive in the runtime's
 * LOCAL space (OpenXR Y-up, -Z forward, runtime-verbatim) and
 * are converted here, once, to avatar-local (z-up, +X facing)
 * before any solver sees them — the conversion is a pure
 * function ([xrPositionToAvatarLocal] /
 * [xrOrientationToAvatarLocal]) so the harness checks it without
 * a runtime. The avatar root is the LOCAL origin: the
 * calibration that re-bases the origin onto the wearer's body is
 * a later chunk, and the doc says so.
 *
 * Provenance (docs/TRACKING.md — never upgraded): body-tracked
 * joints pass through TRACKED; arm joints solved from a tracked
 * wrist are IK_SOLVED; the torso + stance legs are ESTIMATED;
 * a joint no source covers is absent from the pose, never
 * filled here — the consumer's `fillMissing` completes the
 * skeleton and flags those joints DEFAULT.
 *
 * Gaze (docs/EYE-TRACKING.md): the gaze direction goes to head
 * space, is clamped to natural eye rotation (±25° yaw, ±15°
 * pitch) and One-Euro filtered (saccade-preserving: the cutoff
 * opens with speed). A missing gaze is null — the consumer falls
 * back to head-gaze, never to a faked eye direction.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Natural eye rotation, horizontal (docs/EYE-TRACKING.md: about ±25°). */
const val GAZE_MAX_YAW_RAD: Float = 0.43633f

/** Natural eye rotation, vertical (docs/EYE-TRACKING.md: about ±15°). */
const val GAZE_MAX_PITCH_RAD: Float = 0.26180f

/** One frame's clamped gaze direction, in head space. Null gaze = head-gaze fallback. */
data class GazePose(val yaw: Float, val pitch: Float) {
    /**
     * M6 step 495 — the generated data-class
     * toString printed the gaze yaw and pitch
     * verbatim, and [SolvedFrame] nests this
     * type, so any log, status word or bug
     * report interpolating a solved frame
     * leaked where the wearer was looking.
     * Gaze is never logged or reported
     * (docs/EYE-TRACKING.md, redacted like
     * credentials —
     * docs/M6-GAZE-FACE-SECRET-TOSTRING.md).
     * The values stand redacted; the fields
     * themselves are untouched.
     */
    override fun toString(): String =
        "GazePose(yaw=<redacted>, pitch=<redacted>)"
}

/** One solved frame: the pose the grid egress + local drive consume, plus the gaze. */
data class SolvedFrame(
    val pose: TrackedPose,
    val gaze: GazePose?,
    val sampledAtNs: Long,
) {
    // The solved pose and gaze never ride a
    // toString (M6 step 518).
    override fun toString(): String =
        "SolvedFrame(" +
            "pose=<redacted:${pose.joints.size}>, " +
            "gaze=<redacted:${gaze != null}>, " +
            "sampledAtNs=$sampledAtNs)"
}

/**
 * OpenXR LOCAL position (Y-up, -Z forward) → avatar-local (z-up,
 * +X facing): forward is -Z, left is -X, up is +Y. Null when
 * the position names no place (step 549).
 */
fun xrPositionToAvatarLocal(position: DoubleArray): Vec3? {
    // M6 step 549: wrong size / non-finite /
    // past Float range names no place —
    // null, never a NaN/Infinity Vec3 at
    // TRACKED provenance (docs/M6-CAPTURE-
    // SAMPLER-POSITION.md).
    if (position.size != 3) return null
    val limit = Float.MAX_VALUE.toDouble()
    if (position.any { !it.isFinite() || it > limit || it < -limit }) {
        return null
    }
    return Vec3(
        -position[2].toFloat(),
        -position[0].toFloat(),
        position[1].toFloat(),
    )
}

/**
 * OpenXR LOCAL orientation (Y-up, -Z forward) → avatar-local
 * (z-up, +X facing). The rotation is rebuilt from its forward
 * (-Z) and up (+Y) axes through the same basis change as the
 * positions, so a head that faces -Z with +Y up becomes a head
 * that faces +X with +Z up — and an identity orientation stays
 * identity. Null when the quaternion
 * names no rotation (step 548).
 */
fun xrOrientationToAvatarLocal(orientation: DoubleArray): Quat? {
    // M6 step 548: degenerate / non-finite /
    // wrong-size names no rotation — null,
    // never invented identity. Non-unit
    // normalised in Double (step-543 helper).
    val q = normalizedPanelQuat(orientation) ?: return null
    val forward = q.rotate(Vec3(0f, 0f, -1f))
    val up = q.rotate(Vec3(0f, 1f, 0f))
    return aimRotationLocal(forward, up)
}

private fun xrVectorToAvatarLocal(v: Vec3): Vec3 =
    Vec3(-v.z, -v.x, v.y)

/** [aimRotation] over avatar-local vectors (forward + up → rotation). */
private fun aimRotationLocal(forward: Vec3, up: Vec3): Quat {
    val avForward = xrVectorToAvatarLocal(forward)
    val avUp = xrVectorToAvatarLocal(up)
    return app.linkpoint.core.tracking.aimRotation(avForward, avUp)
}

/**
 * The per-frame capture feed.
 *
 * [nativeSample] is the native sampler (created); [shape] is the
 * avatar the solvers work against (the shell fills real shape
 * values when it has them; the defaults describe a 1.78 m
 * avatar). [gazeMinCutoff] / [gazeBeta] / [gazeDCutoff] are the
 * One-Euro parameters for the gaze (see OneEuroFilter — the
 * defaults are the starting point to tune on-device).
 */
class CaptureSampler(
    private val nativeSample: NativeXrSample,
    private val shape: AvatarShape = AvatarShape(),
    gazeMinCutoff: Float = 1.0f,
    gazeBeta: Float = 0.3f,
    gazeDCutoff: Float = 1.0f,
    /**
     * The panel the pointer points at (M4 panel interaction,
     * docs/M4-TOUCH-LOCOMOTION.md step 3): null when no panel is
     * wired — the sampler runs exactly as before, with no
     * pointer. [panelActive] says whether the panel is shown
     * this frame (the activity's panel controller); null means
     * active. The geometry is the same default the panel
     * controller is built with, so the hit matches the submitted
     * quad exactly.
     */
    private val panelGeometry: VrPanelGeometry? = null,
    private val panelActive: (() -> Boolean)? = null,
) {
    /** The latest solved frame, null before the first good sample. */
    var lastSolved: SolvedFrame? = null
        private set

    /** The latest Touch state, null before the first good sample (M4, docs/M4-TOUCH-LOCOMOTION.md). */
    var lastTouch: TouchState? = null
        private set

    /** The latest locomotion intent, null before the first good sample (M4). */
    var lastLocomotion: LocomotionIntent? = null
        private set

    /** The latest panel-pointer state, null before the first good sample or while no panel is up (M4 step 3). */
    var lastPointer: PanelPointerState? = null
        private set

    /**
     * The latest controllers, null before the first good sample
     * (M6 step 23 — the frame loop steps object touch from
     * their aim poses + triggers, which the Touch state does
     * not carry). The pair is (left, right).
     */
    var lastControllers: Pair<XrControllerSample, XrControllerSample>? = null
        private set

    /** Y presses seen so far — the frame loop mirrors this count and fires once per new press (M6 step 2). */
    var lastChatTogglePresses: Int = 0
        private set

    /** X presses seen so far — the frame loop mirrors this count and fires once per new press (M6 step 27). */
    var lastRadarTogglePresses: Int = 0
        private set

    /** The Touch → locomotion state machine (fly, snap-turn yaw, jump latch) — one per VR session. */
    val locomotion: Locomotion = Locomotion()

    /** The panel pointer (laser + hover + click) — one per VR session (M4 step 3). */
    val pointer: PanelPointer = PanelPointer()

    /** The chat-panel toggle (Y press edge) — one per VR session (M6 step 2). */
    val chatPanelToggle: ChatPanelToggle = ChatPanelToggle()

    /** The radar-panel toggle (X press edge) — one per VR session (M6 step 27). */
    val radarPanelToggle: RadarPanelToggle = RadarPanelToggle()

    /** Samples solved into a pose. */
    var samplesOk: Int = 0
        private set

    /** Samples that failed (native error or solver throw) — the frame rendered on. */
    var samplesFailed: Int = 0
        private set

    /** The latest sample failure's reason, null when none has failed. */
    var lastFailure: String? = null
        private set

    private val torsoEstimator = TorsoEstimator(shape)
    private val gazeYawFilter = OneEuroFilter(gazeMinCutoff, gazeBeta, gazeDCutoff)
    private val gazePitchFilter = OneEuroFilter(gazeMinCutoff, gazeBeta, gazeDCutoff)
    private var previousTimestampNs: Long? = null
    private var previousHeadYaw: Float? = null

    /** Forget the solver state (body yaw, crouch, gaze filters) — the counters stand. */
    fun reset() {
        torsoEstimator.reset()
        gazeYawFilter.reset()
        gazePitchFilter.reset()
        locomotion.reset()
        pointer.reset()
        chatPanelToggle.reset()
        radarPanelToggle.reset()
        previousTimestampNs = null
        previousHeadYaw = null
        lastSolved = null
        lastTouch = null
        lastLocomotion = null
        lastPointer = null
        lastControllers = null
        lastChatTogglePresses = 0
        lastRadarTogglePresses = 0
    }

    /**
     * Expire a standing panel-pointer state the capture feed
     * stopped feeding (M6 step 840,
     * docs/M6-PANEL-POINTER-EXPIRY.md): past the sample-gap
     * window the pointer's hover + laser clear and the
     * sampler's mirror drops with them, so the frame loop's
     * mirror, the scene's laser and the panel's hover
     * highlight all stop claiming a point nobody sampled.
     * Returns true when a state expired.
     */
    fun expireStalePointer(nowNs: Long): Boolean {
        if (!pointer.expireStale(nowNs)) return false
        lastPointer = null
        return true
    }

    /**
     * Expire a standing solved frame the capture feed stopped
     * feeding (M6 step 841, docs/M6-DRIVEN-POSE-EXPIRY.md):
     * past the driven pose's sample-gap window the sampler's
     * [lastSolved] drops, so no consumer — calibration, the
     * follow / walk-to-sit ticks, the world-sound listener —
     * reads a head pose nobody sampled any more. The posed
     * AgentUpdate already refused a stale pose at egress;
     * this closes the local readers. A clock that ran
     * backwards expires too. Returns true when a frame
     * expired.
     */
    fun expireStaleSolved(nowNs: Long): Boolean {
        val solved = lastSolved ?: return false
        val ageNs = nowNs - solved.sampledAtNs
        if (ageNs in 0..DRIVEN_POSE_MAX_SAMPLE_GAP_NS) return false
        lastSolved = null
        return true
    }

    /**
     * Expire the transient half of a standing locomotion
     * intent the capture feed stopped feeding (M6 step 868,
     * docs/M6-MIRROR-EXPIRY.md): past the sample-gap window
     * the move flags, flying claim, jump latch and move
     * magnitude clear, so the status line stops claiming
     * flight nobody sampled and a stale stick magnitude no
     * longer blocks the follow merge. The snap-turn yaw
     * offset is accumulated wearer state and stands — the
     * rig placement and the posed body yaw keep it, as the
     * stale-intent egress already did — and the model's own
     * flying toggle stands too, so a recovered feed resumes
     * the flight the wearer chose. The sample time stands,
     * so the intent stays stale at egress. A clock that ran
     * backwards expires too. Returns true when a transient
     * actually cleared.
     */
    fun expireStaleLocomotion(nowNs: Long): Boolean {
        val intent = lastLocomotion ?: return false
        val ageNs = nowNs - intent.sampledAtNs
        if (ageNs in 0..DRIVEN_POSE_MAX_SAMPLE_GAP_NS) return false
        if (intent.controlFlags == 0L && !intent.flying &&
            !intent.jumpPressed && intent.moveMagnitude == 0f
        ) {
            return false
        }
        lastLocomotion = intent.copy(
            controlFlags = 0L,
            flying = false,
            jumpPressed = false,
            moveMagnitude = 0f,
        )
        return true
    }

    /**
     * Sample the capture sources at [displayTimeNs] and solve one
     * pose from the sample + the head pose. [headPosition] /
     * [headOrientation] are the located head pose in LOCAL space
     * (OpenXR convention, as the frame loop reports it). Never
     * throws: a failed sample or a solver failure is counted and
     * returns null — the previous pose stands.
     *
     * [captureEye] is the eye-capture gate
     * ([CaptureToggles.capturesEye] — either eye toggle on, see
     * docs/M5-EYE-GAZE-SKIP.md): false drops the gaze in the
     * solver, the same frame the toggle flips — the solved frame
     * carries no gaze, so the drive reverts to head-gaze — and
     * resets the gaze filters so a re-enable starts clean. It
     * also tells the native sample to skip the eye-gaze action
     * entirely, so no gaze data is read from the runtime at all
     * that frame.
     */
    fun sampleFrame(
        headPosition: DoubleArray,
        headOrientation: DoubleArray,
        displayTimeNs: Long,
        captureEye: Boolean = true,
        captureHands: Boolean = true,
        captureBody: Boolean = true,
    ): SolvedFrame? {
        try {
            if (headPosition.size != 3 || headOrientation.size != 4 ||
                !headPosition.all { it.isFinite() } ||
                !headOrientation.all { it.isFinite() }
            ) {
                return failed("non-finite head pose")
            }
            val headPos = xrPositionToAvatarLocal(headPosition)
                ?: return failed("degenerate head position")
            val headRot = xrOrientationToAvatarLocal(headOrientation)
                ?: return failed("degenerate head orientation")
            val prevTs = previousTimestampNs
            val dt = if (prevTs == null || displayTimeNs <= prevTs) {
                1f / 72f
            } else {
                ((displayTimeNs - prevTs) / 1e9f).coerceIn(0.001f, 0.1f)
            }
            val headYaw = yawOf(headRot)
            val headYawVelocity = if (prevTs == null || displayTimeNs <= prevTs) {
                0f
            } else {
                wrapAngle(headYaw - (previousHeadYaw ?: headYaw)) / dt
            }

            val facts = nativeSample.sample(displayTimeNs, captureEye, captureHands, captureBody)
            if (facts.kind != XrSampleKind.OK) {
                return failed("sample failed: ${facts.reason}")
            }

            // M4 Touch input: the sample's controllers become the
            // frame's touch state, stepped through the locomotion
            // model (thumbstick move + snap turn + fly + jump) —
            // the frame loop mirrors lastLocomotion to the region
            // connect (docs/M4-TOUCH-LOCOMOTION.md).
            val touch = touchStateFrom(facts.leftController, facts.rightController, displayTimeNs)
            lastTouch = touch
            // M6 object touch: the frame loop steps the touch
            // from these aim poses + triggers (docs/M6-OBJECT-
            // TOUCH.md) — the Touch state carries neither.
            lastControllers = facts.leftController to facts.rightController
            lastLocomotion = locomotion.step(touch, displayTimeNs)

            // M6 chat panel (docs/M6-CHAT.md, step 2): the Y
            // press edge toggles the chat panel — stepped on
            // every good sample, whether a panel is up or not
            // (the toggle is how a hidden panel comes back), so
            // a press held through a hide / show fires nothing
            // when the panel returns.
            if (chatPanelToggle.step(touch)) lastChatTogglePresses++

            // M6 radar panel (docs/M6-RADAR.md, step 27): the X
            // press edge toggles the radar panel — stepped on
            // every good sample, whether a panel is up or not,
            // the same discipline as the chat toggle above.
            if (radarPanelToggle.step(touch)) lastRadarTogglePresses++

            // M4 panel interaction: the controllers' aim poses +
            // triggers become the panel pointer (laser + hover +
            // click) — but only while a panel is up. A null
            // geometry means no panel was wired, and a hidden
            // panel clears the state, so the laser vanishes with
            // the panel and no click can fire at a panel that is
            // not there (docs/M4-TOUCH-LOCOMOTION.md, step 3).
            // While hidden the pointer idles — its trigger edges
            // keep tracking, so a press held through a hide /
            // show fires nothing when the panel returns.
            lastPointer = if (panelGeometry != null && panelActive?.invoke() != false) {
                pointer.step(
                    facts.leftController, facts.rightController,
                    headPosition, headOrientation, panelGeometry, displayTimeNs,
                )
            } else {
                if (panelGeometry != null) {
                    pointer.idle(facts.leftController, facts.rightController)
                }
                null
            }

            val joints = mutableMapOf<JointId, JointPose>()
            val torso = torsoEstimator.estimate(headPos, headRot, dt, headYawVelocity)
            joints[JointId.PELVIS] = torso.pelvis
            joints[JointId.TORSO] = torso.torso
            joints[JointId.CHEST] = torso.chest
            joints[JointId.NECK] = torso.neck
            joints[JointId.HEAD] = torso.head

            // Body tracking (the FB set has no legs): valid joints
            // override the estimator, flagged TRACKED. An invalid
            // joint keeps the estimator's value for that joint —
            // the body is never half-measured and half-guessed
            // under one flag.
            val body = facts.body
            fun bodyJoint(id: JointId): JointPose? {
                // M6 step 914: body toggle off — tracked body
                // joints never override the estimator (which
                // stays ESTIMATED, never faked as tracked).
                if (!captureBody) return null
                val sample = body.joints[id] ?: return null
                if (!body.valid || !sample.valid) return null
                val rotation = xrOrientationToAvatarLocal(sample.orientation)
                    ?: return null
                val position = xrPositionToAvatarLocal(sample.position)
                    ?: return null
                return JointPose(
                    position,
                    rotation,
                    Provenance.TRACKED,
                )
            }
            for (id in listOf(
                JointId.PELVIS, JointId.TORSO, JointId.CHEST,
                JointId.NECK, JointId.HEAD,
                JointId.COLLAR_LEFT, JointId.COLLAR_RIGHT,
            )) {
                bodyJoint(id)?.let { joints[id] = it }
            }

            // Arms: body-tracked when the body gives elbow + wrist,
            // otherwise two-bone IK from a tracked wrist target
            // (hand tracking first, controller grip second). No
            // wrist target at all leaves the arm absent — the
            // consumer's fillMissing completes it as DEFAULT.
            for (side in listOf(
                ArmSide(HandSide.LEFT, 1f, JointId.COLLAR_LEFT, JointId.SHOULDER_LEFT, JointId.ELBOW_LEFT, JointId.WRIST_LEFT),
                ArmSide(HandSide.RIGHT, -1f, JointId.COLLAR_RIGHT, JointId.SHOULDER_RIGHT, JointId.ELBOW_RIGHT, JointId.WRIST_RIGHT),
            )) {
                val bodyElbow = bodyJoint(side.elbow)
                val bodyWrist = bodyJoint(side.wrist)
                if (body.valid && bodyElbow != null && bodyWrist != null) {
                    bodyJoint(side.collar)?.let { joints[side.collar] = it }
                    bodyJoint(side.shoulder)?.let { joints[side.shoulder] = it }
                    joints[side.elbow] = bodyElbow
                    joints[side.wrist] = bodyWrist
                } else {
                    val bodyShoulder = bodyJoint(side.shoulder)
                    val shoulderPos = bodyShoulder?.position
                        ?: torsoEstimator.shoulderPosition(torso.chest, side.sign)
                    val shoulderProvenance =
                        if (bodyShoulder != null) Provenance.TRACKED
                        else torso.chest.provenance
                    val wristTarget = wristTarget(facts, side, captureHands)
                    if (wristTarget != null) {
                        val solved = ArmIkSolver.solve(
                            shoulder = JointPose(shoulderPos, torso.chest.rotation, shoulderProvenance),
                            wristTarget = wristTarget,
                            shape = shape,
                            pole = ArmIkSolver.defaultPole(torso.chest.rotation, side.sign),
                        )
                        joints[side.shoulder] = solved.shoulder
                        joints[side.elbow] = solved.elbow
                        joints[side.wrist] = solved.wrist
                    }
                }
            }

            // Stance legs: the FB body set has no leg joints, so
            // the estimator plants them under the pelvis (ESTIMATED).
            for ((side, hip, knee, ankle) in listOf(
                LegSide(1f, JointId.HIP_LEFT, JointId.KNEE_LEFT, JointId.ANKLE_LEFT),
                LegSide(-1f, JointId.HIP_RIGHT, JointId.KNEE_RIGHT, JointId.ANKLE_RIGHT),
            )) {
                val (hipPose, kneePose, anklePose) =
                    torsoEstimator.estimateLeg(torso.pelvis, side)
                joints[hip] = hipPose
                joints[knee] = kneePose
                joints[ankle] = anklePose
            }

            // Hands: tracked 26-joint hands when every joint is
            // position-valid; otherwise the controller-curl
            // template when the grip is live; otherwise no hand
            // this frame.
            val leftHand = handPose(facts, HandSide.LEFT, captureHands)
            val rightHand = handPose(facts, HandSide.RIGHT, captureHands)

            // Gaze: the gaze ray in head space, clamped + filtered.
            // Null when the gaze is not valid — head-gaze fallback —
            // and null when the eye-bones toggle is off
            // (docs/M5-CAPTURE-TOGGLE.md): off drops the gaze in
            // the solver the same frame the toggle flips and resets
            // the filters, so a re-enable starts clean instead of
            // resuming a stale filtered value. The native sample
            // skips the eye-gaze action entirely when [captureEye]
            // is false (docs/M5-EYE-GAZE-SKIP.md) — no gaze data is
            // read from the runtime at all that frame, not merely
            // dropped after the fact.
            val gaze = if (captureEye) {
                gazePose(facts, headRot, displayTimeNs)
            } else {
                gazeYawFilter.reset()
                gazePitchFilter.reset()
                null
            }

            val pose = TrackedPose(
                timestampNanos = displayTimeNs,
                joints = joints,
                leftHand = leftHand,
                rightHand = rightHand,
            )
            previousTimestampNs = displayTimeNs
            previousHeadYaw = headYaw
            samplesOk++
            val solved = SolvedFrame(pose, gaze, displayTimeNs)
            lastSolved = solved
            return solved
        } catch (t: Throwable) {
            return failed("solver failed: ${t.message ?: t::class.simpleName}")
        }
    }

    private fun failed(reason: String): SolvedFrame? {
        lastFailure = reason
        samplesFailed++
        return null
    }

    private data class ArmSide(
        val hand: HandSide,
        val sign: Float,
        val collar: JointId,
        val shoulder: JointId,
        val elbow: JointId,
        val wrist: JointId,
    )

    private data class LegSide(
        val side: Float,
        val hip: JointId,
        val knee: JointId,
        val ankle: JointId,
    )

    /** A tracked wrist target for the arm solver, or null when neither source has one. */
    private fun wristTarget(facts: XrSampleFacts, side: ArmSide, captureHands: Boolean): JointPose? {
        val hand = if (side.hand == HandSide.LEFT) facts.leftHand else facts.rightHand
        // M6 step 912: hands toggle off — the tracked hand
        // never targets the wrist; the controller grip below
        // is the fallback, flagged as what it is.
        if (captureHands && hand.valid && hand.wristOrientationValid &&
            hand.joints.all { it.positionValid }
        ) {
            xrOrientationToAvatarLocal(hand.wristOrientation)?.let { rotation ->
                xrPositionToAvatarLocal(hand.joints[1].position)?.let { position ->
                    return JointPose(
                        position,
                        rotation,
                        Provenance.TRACKED,
                    )
                }
            }
        }
        val controller = if (side.hand == HandSide.LEFT) facts.leftController else facts.rightController
        if (controller.grip.valid) {
            xrOrientationToAvatarLocal(controller.grip.orientation)?.let { rotation ->
                xrPositionToAvatarLocal(controller.grip.position)?.let { position ->
                    return JointPose(
                        position,
                        rotation,
                        Provenance.TRACKED,
                    )
                }
            }
        }
        return null
    }

    /** One hand's solved pose, or null when neither source has a hand this frame. */
    private fun handPose(facts: XrSampleFacts, side: HandSide, captureHands: Boolean): app.linkpoint.core.tracking.HandPose? {
        val hand = if (side == HandSide.LEFT) facts.leftHand else facts.rightHand
        if (captureHands && hand.valid && hand.wristOrientationValid &&
            hand.joints.all { it.positionValid }
        ) {
            val rotation = xrOrientationToAvatarLocal(hand.wristOrientation)
            // Every joint position must convert —
            // a partial hand is never tracked
            // (step 549); one degenerate joint
            // falls back to the controller curl.
            val positions = hand.joints.map {
                xrPositionToAvatarLocal(it.position)
            }
            if (rotation != null && positions.all { it != null }) {
                return HandMapper.fromHandTracking(
                    side = side,
                    jointPositions = positions.map { it!! },
                    wristRotation = rotation,
                )
            }
        }
        val controller = if (side == HandSide.LEFT) facts.leftController else facts.rightController
        if (controller.grip.valid) {
            val rotation = xrOrientationToAvatarLocal(controller.grip.orientation)
                ?: return null
            val position = xrPositionToAvatarLocal(controller.grip.position)
                ?: return null
            return HandMapper.fromControllerCurl(
                side = side,
                wrist = JointPose(
                    position,
                    rotation,
                    Provenance.TRACKED,
                ),
                trigger = controller.trigger,
                grip = controller.gripValue,
            )
        }
        return null
    }

    /** The clamped, filtered gaze in head space, or null when the gaze is not valid. */
    private fun gazePose(facts: XrSampleFacts, headRotation: Quat, timestampNs: Long): GazePose? {
        val gaze = facts.gaze
        if (!gaze.valid) return null
        // The gaze pose looks down -Z like a view pose; its
        // direction in avatar space, then into head space.
        val gazeQuat = xrOrientationToAvatarLocal(gaze.orientation) ?: return null
        val gazeDir = gazeQuat.rotate(Vec3(1f, 0f, 0f))
        val headDir = headRotation.inverse().rotate(gazeDir)
        val yaw = atan2(headDir.y, headDir.x).coerceIn(-GAZE_MAX_YAW_RAD, GAZE_MAX_YAW_RAD)
        val pitch = asin(headDir.z.coerceIn(-1f, 1f)).coerceIn(-GAZE_MAX_PITCH_RAD, GAZE_MAX_PITCH_RAD)
        return GazePose(
            yaw = gazeYawFilter.filter(yaw, timestampNs, wrap = true),
            pitch = gazePitchFilter.filter(pitch, timestampNs, wrap = false),
        )
    }
}

package app.linkpoint.core.tracking

/**
 * M5 step 4 — the in-viewer capture toggles (docs/M5-CAPTURE-TOGGLE.md,
 * docs/EYE-TRACKING.md privacy rule 1).
 *
 * Pure Kotlin, no Android imports: the wearer's opt-in for the three
 * capture-driven outputs — the local eye-bone drive, the gaze→LookAt
 * egress, the face drive, (M6 step 912) hand tracking, and
 * (M6 step 914) body tracking — as five separate toggles. The split
 * answers EYE-TRACKING.md open question #2 structurally (bones vs
 * LookAt are separately toggleable; Joe still rules on whether the
 * split stays), and the default answers open question #1 only as a
 * proposal: **all off** — the doc's opt-in default, Joe to confirm
 * or flip.
 *
 * A toggle only takes effect when its capability is PRESENT
 * ([effective]): an absent headset or a refused OS permission keeps
 * it off regardless of the stored value — the viewer never fakes a
 * capture source, and a toggle flipped on a Quest 2/3/3S stays off
 * with the reason visible in the capture view. The stored value is
 * the wearer's preference; the effective value is what the frame
 * loop consumes, resolved fresh every frame so a flip (or a
 * permission change) takes effect the same frame.
 *
 * The toggles never carry gaze, face or hand data — only booleans —
 * so they are safe to persist and to print in a status line.
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
data class CaptureToggles(
    /** The local eye-bone drive: gaze rotates mEyeLeft / mEyeRight. */
    val eyeBones: Boolean = false,
    /** The gaze→LookAt egress: the grid LookAt other residents see. */
    val eyeLookAt: Boolean = false,
    /** The face drive: the face weights become Bento facial bones. */
    val face: Boolean = false,
    /** Hand tracking: the 26-joint hands drive wrist + finger bones. */
    val hand: Boolean = false,
    /** Body tracking: the FB body joints override the estimated torso/arms. */
    val body: Boolean = false,
) {
    companion object {
        /** The proposed default (EYE-TRACKING.md open question #1): all off, Joe to confirm. */
        val DEFAULT = CaptureToggles()

        /**
         * The no-policy path: every output on. Existing callers
         * (and the harness sections that predate the toggle) keep
         * the old behaviour through this default — production
         * callers pass the wearer's effective toggles instead.
         */
        val ALL_ON = CaptureToggles(eyeBones = true, eyeLookAt = true, face = true, hand = true, body = true)

        /** SharedPreferences keys (the activity persists one boolean per key). */
        const val PREFS_EYE_BONES = "capture.eyeBones"
        const val PREFS_EYE_LOOK_AT = "capture.eyeLookAt"
        const val PREFS_FACE = "capture.face"
        const val PREFS_HAND = "capture.hand"
        const val PREFS_BODY = "capture.body"

        /**
         * Restores the stored toggles from a key → boolean map
         * (the activity's SharedPreferences, read as a map). A
         * missing key is off — a first run, or a build that
         * predates a toggle, never opts the wearer in.
         */
        fun fromPrefs(prefs: Map<String, Boolean>): CaptureToggles = CaptureToggles(
            eyeBones = prefs[PREFS_EYE_BONES] ?: false,
            eyeLookAt = prefs[PREFS_EYE_LOOK_AT] ?: false,
            face = prefs[PREFS_FACE] ?: false,
            hand = prefs[PREFS_HAND] ?: false,
            body = prefs[PREFS_BODY] ?: false,
        )
    }

    fun withEyeBones(value: Boolean): CaptureToggles = copy(eyeBones = value)
    fun withEyeLookAt(value: Boolean): CaptureToggles = copy(eyeLookAt = value)
    fun withFace(value: Boolean): CaptureToggles = copy(face = value)
    fun withHand(value: Boolean): CaptureToggles = copy(hand = value)
    fun withBody(value: Boolean): CaptureToggles = copy(body = value)

    /**
     * Whether the gaze is needed by any consumer this frame: the
     * local eye-bone drive or the grid LookAt egress. The sampler
     * captures the gaze exactly when this is true — when both eye
     * toggles are off the native sample skips the eye-gaze action
     * entirely (docs/M5-EYE-GAZE-SKIP.md), so no gaze data is even
     * read from the runtime. The drive still gates the eye bones
     * on [eyeBones] alone: a LookAt-only gaze never moves the
     * local eyes.
     */
    val capturesEye: Boolean get() = eyeBones || eyeLookAt

    /** The toggles to persist — one boolean per SharedPreferences key. */
    fun toPrefs(): Map<String, Boolean> = mapOf(
        PREFS_EYE_BONES to eyeBones,
        PREFS_EYE_LOOK_AT to eyeLookAt,
        PREFS_FACE to face,
        PREFS_HAND to hand,
        PREFS_BODY to body,
    )

    /**
     * Resolves the stored toggles against the probed capabilities:
     * an eye toggle needs eye tracking PRESENT, the face toggle
     * needs face tracking PRESENT. Anything else — absent hardware,
     * a missing extension, a refused permission — forces that
     * toggle off, whatever the wearer stored.
     */
    fun effective(capabilities: TrackingCapabilities): CaptureToggles = CaptureToggles(
        eyeBones = eyeBones && capabilities.eyeTracking == CapabilityState.PRESENT,
        eyeLookAt = eyeLookAt && capabilities.eyeTracking == CapabilityState.PRESENT,
        face = face && capabilities.faceTracking == CapabilityState.PRESENT,
        hand = hand && capabilities.handTracking == CapabilityState.PRESENT,
        body = body && capabilities.bodyTracking == CapabilityState.PRESENT,
    )

    /**
     * One line for the status line — "Eye on · LookAt off · Face
     * off". States only, never gaze or face data.
     */
    fun describe(): String =
        "Eye ${if (eyeBones) "on" else "off"} · " +
            "LookAt ${if (eyeLookAt) "on" else "off"} · " +
            "Face ${if (face) "on" else "off"} · " +
            "Hands ${if (hand) "on" else "off"} · " +
            "Body ${if (body) "on" else "off"}"
}

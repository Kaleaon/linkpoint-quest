package app.linkpoint.quest.power

/**
 * M6 step 926 — the thermal contract,
 * pure decision half
 * (docs/M6-THERMAL-STATE.md).
 *
 * Nothing in the shell ever read the
 * headset's thermal status. A Quest
 * under a sustained VR load heats
 * until Horizon OS throttles it —
 * frame rate first, then brightness
 * and refresh — and at the top of
 * the scale the device shuts itself
 * down to protect the hardware.
 * Immersed, the wearer saw only the
 * symptoms (a suddenly juddering
 * world) with no word for the cause
 * and no chance to take the headset
 * off, let it cool, or log out clean
 * before a thermal shutdown ghosted
 * the avatar until the simulator
 * timed the circuit out — the same
 * hole the battery gauge filled in
 * step 925, for heat instead of
 * charge.
 *
 * The state surfaces, never gates:
 * the flat status line always names
 * the thermal level beside network,
 * volume and battery (the login form
 * is where "is it already hot from
 * the last session?" gets asked),
 * and the in-world line speaks only
 * at severe and above — light and
 * moderate are the platform quietly
 * managing thermals the way it is
 * designed to, and a standing word
 * for them would bury the lines
 * that matter, the same rule the
 * network and battery lines follow.
 *
 * Reporting only, honestly: this
 * step does not throttle rendering,
 * drop resolution, or shed load in
 * answer to heat — claiming a
 * thermal response the shell does
 * not make would be worse than
 * none. A render-scale answer is
 * future work that needs hardware
 * to tune against; until then the
 * wearer gets the word in time to
 * act on it themselves.
 *
 * An unread thermal state (no
 * PowerManager, a refused read or
 * registration, a status outside
 * the platform's scale) reads
 * unknown and never alarms — the
 * network and battery states'
 * UNKNOWN discipline.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** PowerManager.THERMAL_STATUS_NONE, mirrored. */
const val THERMAL_STATUS_NONE: Int = 0

/** PowerManager.THERMAL_STATUS_LIGHT, mirrored. */
const val THERMAL_STATUS_LIGHT: Int = 1

/** PowerManager.THERMAL_STATUS_MODERATE, mirrored. */
const val THERMAL_STATUS_MODERATE: Int = 2

/** PowerManager.THERMAL_STATUS_SEVERE, mirrored. */
const val THERMAL_STATUS_SEVERE: Int = 3

/** PowerManager.THERMAL_STATUS_CRITICAL, mirrored. */
const val THERMAL_STATUS_CRITICAL: Int = 4

/** PowerManager.THERMAL_STATUS_EMERGENCY, mirrored. */
const val THERMAL_STATUS_EMERGENCY: Int = 5

/** PowerManager.THERMAL_STATUS_SHUTDOWN, mirrored. */
const val THERMAL_STATUS_SHUTDOWN: Int = 6

/**
 * The first status the in-world line
 * warns at. Below severe the
 * platform is managing thermals as
 * designed; at severe it is
 * throttling hard enough that the
 * wearer should know why the world
 * judders and that cooling down is
 * worth doing.
 */
const val THERMAL_WARNING_STATUS: Int =
    THERMAL_STATUS_SEVERE

/** The thermal level, as the shell classifies it. */
enum class ThermalLevel {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** No thermal throttling. */
    NONE,

    /** Light throttling; UX not impacted. */
    LIGHT,

    /** Moderate throttling; UX not largely impacted. */
    MODERATE,

    /** Severe throttling; UX largely impacted. */
    SEVERE,

    /** Critical; the platform is shedding load to survive. */
    CRITICAL,

    /** Emergency; key components shutting down. */
    EMERGENCY,

    /** The device is shutting down to protect itself. */
    SHUTDOWN,
}

/**
 * Classify one platform thermal
 * status. Anything outside the
 * platform's 0..6 scale — a future
 * level this shell does not know, a
 * refused read's dust — is UNKNOWN,
 * never guessed at and never
 * alarmed on: a level we cannot
 * name is not evidence of heat.
 */
fun thermalLevel(status: Int): ThermalLevel = when (status) {
    THERMAL_STATUS_NONE -> ThermalLevel.NONE
    THERMAL_STATUS_LIGHT -> ThermalLevel.LIGHT
    THERMAL_STATUS_MODERATE -> ThermalLevel.MODERATE
    THERMAL_STATUS_SEVERE -> ThermalLevel.SEVERE
    THERMAL_STATUS_CRITICAL -> ThermalLevel.CRITICAL
    THERMAL_STATUS_EMERGENCY -> ThermalLevel.EMERGENCY
    THERMAL_STATUS_SHUTDOWN -> ThermalLevel.SHUTDOWN
    else -> ThermalLevel.UNKNOWN
}

/** Whether the level earns the in-world warning. */
fun thermalIsWarning(level: ThermalLevel): Boolean =
    when (level) {
        ThermalLevel.SEVERE,
        ThermalLevel.CRITICAL,
        ThermalLevel.EMERGENCY,
        ThermalLevel.SHUTDOWN -> true
        ThermalLevel.UNKNOWN,
        ThermalLevel.NONE,
        ThermalLevel.LIGHT,
        ThermalLevel.MODERATE -> false
    }

/**
 * The flat status line's thermal
 * word, always shown, in the
 * platform's own vocabulary:
 * "unknown" when no read could
 * answer, the level's name
 * otherwise.
 */
fun thermalStatusWord(level: ThermalLevel): String =
    when (level) {
        ThermalLevel.UNKNOWN -> "unknown"
        ThermalLevel.NONE -> "none"
        ThermalLevel.LIGHT -> "light"
        ThermalLevel.MODERATE -> "moderate"
        ThermalLevel.SEVERE -> "severe"
        ThermalLevel.CRITICAL -> "critical"
        ThermalLevel.EMERGENCY -> "emergency"
        ThermalLevel.SHUTDOWN -> "shutdown"
    }

/**
 * The in-world status suffix: only
 * heat that threatens the session
 * speaks. NONE through MODERATE
 * and UNKNOWN say nothing. The
 * wording escalates with the level
 * so the wearer can tell "the world
 * judders because it is hot" from
 * "take it off now".
 */
fun thermalLoopLine(level: ThermalLevel): String =
    when (level) {
        ThermalLevel.SEVERE -> " — THERMAL SEVERE"
        ThermalLevel.CRITICAL ->
            " — THERMAL CRITICAL — COOL DOWN"
        ThermalLevel.EMERGENCY ->
            " — THERMAL EMERGENCY — COOL DOWN NOW"
        ThermalLevel.SHUTDOWN ->
            " — THERMAL SHUTDOWN — DEVICE SHUTTING DOWN"
        ThermalLevel.UNKNOWN,
        ThermalLevel.NONE,
        ThermalLevel.LIGHT,
        ThermalLevel.MODERATE -> ""
    }

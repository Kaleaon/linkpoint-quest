package app.linkpoint.quest.power

/**
 * M6 step 925 — the battery contract,
 * pure decision half
 * (docs/M6-BATTERY-STATE.md).
 *
 * Nothing in the shell ever read the
 * headset battery. On the flat panel
 * that is Horizon OS's word to give,
 * but immersed the wearer has no
 * battery gauge at all: a Quest
 * session runs its battery down in
 * a couple of hours, and the first
 * word of it was the headset dying
 * mid-world — circuit ghosting until
 * the simulator timed it out, no
 * chance to plug in, finish a
 * conversation, or log out clean.
 *
 * The state surfaces, never gates:
 * the flat status line always names
 * the charge beside network and
 * volume (the login form is where
 * "should I plug in before I go
 * in?" gets asked), and the
 * in-world line speaks only when
 * the charge is low or critical —
 * a standing battery word would
 * bury the lines that matter, the
 * same rule the network line
 * follows. Low/critical while
 * charging still speaks, marked
 * charging: a weak charger can lose
 * ground under a VR load, and the
 * wearer deciding whether the cable
 * is keeping up needs the number.
 *
 * An unread battery (no sticky
 * intent, a refused registration, a
 * level/scale pair that cannot
 * answer) reads unknown and never
 * alarms — the network state's
 * UNKNOWN discipline.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** BatteryManager.BATTERY_STATUS_CHARGING, mirrored. */
const val BATTERY_STATUS_CHARGING: Int = 2

/** BatteryManager.BATTERY_STATUS_FULL, mirrored. */
const val BATTERY_STATUS_FULL: Int = 5

/** At or below this percent the in-world line warns. */
const val BATTERY_LOW_PERCENT: Int = 20

/** At or below this percent the warning is critical. */
const val BATTERY_CRITICAL_PERCENT: Int = 10

/** The charge, as the shell classifies it. */
enum class BatteryLevel {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** Above the low threshold. */
    OK,

    /** At or below [BATTERY_LOW_PERCENT]. */
    LOW,

    /** At or below [BATTERY_CRITICAL_PERCENT]. */
    CRITICAL,
}

/**
 * The charge percent from the sticky
 * intent's level/scale pair, or null
 * when the pair cannot answer
 * (level negative — the platform's
 * "not present" — or scale at or
 * below zero). The level clamps into
 * the scale; a read past either end
 * is dust, not a percent over 100.
 */
fun batteryPercent(level: Int, scale: Int): Int? {
    if (level < 0 || scale <= 0) return null
    val clamped = level.coerceIn(0, scale)
    return (clamped * 100 + scale / 2) / scale
}

/** Classify a percent; null is UNKNOWN, never low. */
fun batteryLevel(percent: Int?): BatteryLevel = when {
    percent == null -> BatteryLevel.UNKNOWN
    percent <= BATTERY_CRITICAL_PERCENT ->
        BatteryLevel.CRITICAL
    percent <= BATTERY_LOW_PERCENT -> BatteryLevel.LOW
    else -> BatteryLevel.OK
}

/** Whether the status word says charging. */
fun batteryIsCharging(status: Int): Boolean =
    status == BATTERY_STATUS_CHARGING

/** Whether the status word says full. */
fun batteryIsFull(status: Int): Boolean =
    status == BATTERY_STATUS_FULL

/**
 * The flat status line's battery
 * word, always shown: "unknown"
 * when no read could answer, the
 * percent otherwise, with the
 * qualifiers that change the
 * wearer's decision — low/critical,
 * charging, full. Full outranks
 * charging (the platform reports
 * one status, but a full battery
 * that also claims charging is
 * full first); low/critical and
 * charging stand together.
 */
fun batteryStatusWord(
    percent: Int?,
    charging: Boolean,
    full: Boolean,
): String {
    if (percent == null) return "unknown"
    val qualifiers = ArrayList<String>()
    when (batteryLevel(percent)) {
        BatteryLevel.CRITICAL -> qualifiers += "critical"
        BatteryLevel.LOW -> qualifiers += "low"
        BatteryLevel.OK,
        BatteryLevel.UNKNOWN -> Unit
    }
    when {
        full -> qualifiers += "full"
        charging -> qualifiers += "charging"
    }
    return if (qualifiers.isEmpty()) {
        "$percent%"
    } else {
        "$percent% (${qualifiers.joinToString(", ")})"
    }
}

/**
 * The in-world status suffix: only a
 * charge that threatens the session
 * speaks. OK and UNKNOWN say
 * nothing. Charging does not silence
 * a low/critical warning — it marks
 * it, so the wearer can watch
 * whether the cable is keeping up.
 */
fun batteryLoopLine(
    percent: Int?,
    charging: Boolean,
): String = when (batteryLevel(percent)) {
    BatteryLevel.CRITICAL ->
        " — BATTERY CRITICAL $percent%" +
            if (charging) {
                " (CHARGING)"
            } else {
                " — PLUG IN"
            }
    BatteryLevel.LOW ->
        " — BATTERY LOW $percent%" +
            if (charging) " (CHARGING)" else ""
    BatteryLevel.OK,
    BatteryLevel.UNKNOWN -> ""
}

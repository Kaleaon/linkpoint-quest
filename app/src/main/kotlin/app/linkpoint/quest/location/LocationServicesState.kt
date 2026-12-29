package app.linkpoint.quest.location

/**
 * M6 step 1004 — the location
 * services state contract, pure
 * decision half
 * (docs/M6-LOCATION-SERVICES-STATE.md).
 *
 * Step 1003 exhausted the
 * CaptioningManager boolean
 * getters and named a next
 * platform surface survey;
 * AccessibilityManager's remaining
 * boolean getter,
 * isHighContrastTextEnabled, dates
 * to API 36 — above verify.sh's
 * android-34 jar pin, so it waits
 * rather than breaking the whole
 * verify. LocationManager
 * isLocationEnabled was still
 * unread (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the platform
 * reports whether location
 * services are enabled for the
 * wearer. The
 * classifier takes that answer
 * whole — true is ENABLED, false
 * is DISABLED. A refused read or
 * a missing service is UNKNOWN
 * (null), never disabled:
 * isLocationEnabled dates to
 * API 28 (api-versions.xml),
 * below minSdk 29, so the activity
 * read needs no guard. No state
 * speaks in-world: either answer
 * is an ordinary platform answer —
 * flat word only, like the call
 * captioning word. The flat
 * status always names the state
 * beside it. The shell never
 * changes location behaviour and
 * never refuses a login over this
 * word; no location, provider or
 * fix is ever read — the boolean
 * is the whole surface.
 * No listener: the read lands at
 * create and on resume. Reading
 * needs no permission; the
 * manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** Location services, as classified. */
enum class LocationServicesState {
    /** No read or a refused read. */
    UNKNOWN,

    /** Platform reports it enabled. */
    ENABLED,

    /** Platform reports it disabled. */
    DISABLED,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service) is
 * UNKNOWN, never disabled.
 */
fun locationServicesState(
    enabled: Boolean?,
): LocationServicesState = when (enabled) {
    null -> LocationServicesState.UNKNOWN
    true -> LocationServicesState.ENABLED
    false -> LocationServicesState.DISABLED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun locationServicesIsNoted(
    state: LocationServicesState,
): Boolean = false

/** The flat status word, always shown. */
fun locationServicesStatusWord(
    state: LocationServicesState,
): String = when (state) {
    LocationServicesState.UNKNOWN -> "unknown"
    LocationServicesState.ENABLED -> "enabled"
    LocationServicesState.DISABLED -> "disabled"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun locationServicesLoopLine(
    state: LocationServicesState,
): String = ""

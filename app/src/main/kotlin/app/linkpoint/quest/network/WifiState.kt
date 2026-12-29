package app.linkpoint.quest.network

/**
 * M6 step 938 — the Wi-Fi radio
 * state contract, pure decision
 * half (docs/M6-WIFI-STATE.md).
 *
 * Steps 921–937 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode.
 * Whether the Wi-Fi radio itself
 * is enabled was still unclaimed:
 * nothing read WifiManager's
 * wifiState or listened for
 * WIFI_STATE_CHANGED_ACTION
 * (surveyed by grep: no wifi /
 * WIFI_STATE anywhere in the
 * shell, tools or docs). On a
 * Quest the radio is the grid
 * path — with it disabled, login
 * and the circuit cannot reach
 * anything, and the shell could
 * only say "offline" with no word
 * for the cause. It is distinct
 * from its neighbours:
 * connectivity (923) is whether a
 * network is up, airplane mode
 * (930) is the master radio
 * switch, data saver (931) is
 * metered restraint; this is
 * whether the Wi-Fi radio itself
 * is on, off, or in transit.
 *
 * The state surfaces, never gates:
 * the flat status line always
 * names it beside Ringer, and the
 * in-world line speaks only while
 * the radio is not enabled. The
 * shell never toggles the radio —
 * no setWifiEnabled; whether
 * Wi-Fi is on is the wearer's
 * call. It reads no SSID, scan
 * result or connection info: the
 * radio state alone, so nothing
 * about nearby networks is ever
 * collected.
 *
 * An unread state (a refused read,
 * the platform's own UNKNOWN, or
 * any value this shell does not
 * know) reads unknown and never
 * alarms. Unknown is not enabled.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The Wi-Fi radio state, as the shell classifies it. */
enum class WifiState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** WIFI_STATE_DISABLING: on its way off. */
    DISABLING,

    /** WIFI_STATE_DISABLED: radio off. */
    DISABLED,

    /** WIFI_STATE_ENABLING: on its way on. */
    ENABLING,

    /** WIFI_STATE_ENABLED: radio on. */
    ENABLED,
}

/**
 * Classify one platform read of
 * wifiState. The raw answer
 * arrives as an Int so this half
 * stays pure; null for a refused
 * read, the platform's UNKNOWN
 * (4) and any value this shell
 * does not know are UNKNOWN.
 * Constants confirmed in the
 * android-34 jar via javap:
 * DISABLING 0, DISABLED 1,
 * ENABLING 2, ENABLED 3,
 * UNKNOWN 4.
 */
fun wifiState(
    rawState: Int?,
): WifiState = when (rawState) {
    0 -> WifiState.DISABLING
    1 -> WifiState.DISABLED
    2 -> WifiState.ENABLING
    3 -> WifiState.ENABLED
    else -> WifiState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun wifiIsWarning(
    state: WifiState,
): Boolean =
    state == WifiState.DISABLING ||
        state == WifiState.DISABLED ||
        state == WifiState.ENABLING

/**
 * The flat status line's Wi-Fi
 * word, always shown.
 */
fun wifiStatusWord(
    state: WifiState,
): String = when (state) {
    WifiState.UNKNOWN -> "unknown"
    WifiState.DISABLING -> "disabling"
    WifiState.DISABLED -> "disabled"
    WifiState.ENABLING -> "enabling"
    WifiState.ENABLED -> "enabled"
}

/**
 * The in-world status suffix: only
 * a radio that is not enabled
 * speaks, each state on its own
 * word. ENABLED and UNKNOWN say
 * nothing.
 */
fun wifiLoopLine(
    state: WifiState,
): String = when (state) {
    WifiState.DISABLING ->
        " — WIFI DISABLING"
    WifiState.DISABLED ->
        " — WIFI DISABLED"
    WifiState.ENABLING ->
        " — WIFI ENABLING"
    WifiState.UNKNOWN,
    WifiState.ENABLED -> ""
}

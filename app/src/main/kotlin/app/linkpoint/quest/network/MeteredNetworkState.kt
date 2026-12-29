package app.linkpoint.quest.network

/**
 * M6 step 945 — the metered
 * network state contract, pure
 * decision half
 * (docs/M6-METERED-NETWORK-STATE.md).
 *
 * Steps 921–944 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode,
 * Wi-Fi radio, microphone mute,
 * audio mode, Bluetooth SCO,
 * speakerphone, Bluetooth A2DP,
 * stream mute. Whether the active
 * network is metered was still
 * unclaimed: nothing read
 * ConnectivityManager's
 * isActiveNetworkMetered (surveyed
 * by grep: no isActiveNetworkMetered
 * anywhere in the shell, tools or
 * docs; metered was only mentioned
 * inside the data-saver and Wi-Fi
 * docs). On a metered link — a
 * phone hotspot, a cellular tether —
 * every asset and texture fetch
 * this shell makes costs the
 * wearer data, and the shell had
 * no word for that cost. It is
 * distinct from its neighbours:
 * connectivity (923) is whether a
 * validated network exists at all;
 * data saver (931) is the wearer's
 * restraint policy, which can be
 * on over an unmetered link or off
 * over a metered one; Wi-Fi state
 * is the radio, and a Wi-Fi link
 * to a hotspot is exactly the
 * metered case Wi-Fi state cannot
 * name; airplane mode is no radio
 * at all.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside stream
 * mute, and the in-world line
 * speaks only while the network
 * is metered. The shell never
 * changes network settings and
 * never throttles a fetch on this
 * word — restraint is data
 * saver's policy and the wearer's
 * call. No receiver: the only
 * public broadcast in the family,
 * CONNECTIVITY_ACTION, is
 * deprecated and is not a metered
 * signal, so the read lands at
 * create and on resume, like audio
 * mode (940). Reading rides the
 * ACCESS_NETWORK_STATE permission
 * step 923 already declared, so
 * the manifest is untouched.
 *
 * An unread state (a refused
 * read, or no active network to
 * classify) reads unknown and
 * never alarms. Unknown is not
 * unmetered.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's metering, as the shell classifies it. */
enum class MeteredNetworkState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** isActiveNetworkMetered: fetches cost the wearer data. */
    METERED,

    /** The active network is not metered. */
    UNMETERED,
}

/**
 * Classify one platform read of
 * isActiveNetworkMetered. The raw
 * answer arrives as a Boolean so
 * this half stays pure; null for
 * a refused read — or no active
 * network, whose metering the
 * platform answer cannot name —
 * is UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * isActiveNetworkMetered(), and
 * CONNECTIVITY_ACTION exists
 * (deprecated, not used).
 */
fun meteredNetworkState(
    rawMetered: Boolean?,
): MeteredNetworkState = when (rawMetered) {
    true -> MeteredNetworkState.METERED
    false -> MeteredNetworkState.UNMETERED
    null -> MeteredNetworkState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun meteredNetworkIsWarning(
    state: MeteredNetworkState,
): Boolean =
    state == MeteredNetworkState.METERED

/**
 * The flat status line's
 * metered network word, always shown.
 */
fun meteredNetworkStatusWord(
    state: MeteredNetworkState,
): String = when (state) {
    MeteredNetworkState.UNKNOWN -> "unknown"
    MeteredNetworkState.METERED -> "metered"
    MeteredNetworkState.UNMETERED -> "unmetered"
}

/**
 * The in-world status suffix:
 * only a metered network speaks.
 * UNMETERED and UNKNOWN say
 * nothing.
 */
fun meteredNetworkLoopLine(
    state: MeteredNetworkState,
): String = when (state) {
    MeteredNetworkState.METERED ->
        " — METERED NETWORK"
    MeteredNetworkState.UNKNOWN,
    MeteredNetworkState.UNMETERED -> ""
}

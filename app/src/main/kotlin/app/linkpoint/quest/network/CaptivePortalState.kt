package app.linkpoint.quest.network

/**
 * M6 step 947 — the captive-portal
 * network state contract, pure
 * decision half
 * (docs/M6-CAPTIVE-PORTAL-STATE.md).
 *
 * Steps 921–946 claimed the system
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
 * stream mute, metered network,
 * VPN. Whether the active network
 * sits behind a captive portal was
 * still unclaimed: the portal was
 * named only as a possible cause
 * in the connectivity (923) and
 * airplane-mode docs, and nothing
 * read the active network's
 * capabilities for
 * NET_CAPABILITY_CAPTIVE_PORTAL
 * (surveyed by grep). A captive
 * portal intercepts traffic behind
 * a sign-in page — hotel, café,
 * airport Wi-Fi — so login and
 * grid connections fail despite a
 * joined network, and the shell
 * had no word for the sign-in
 * page standing in the way. It is
 * distinct from its neighbours:
 * connectivity (923) is whether a
 * validated network exists at all
 * (a portal is one reason it may
 * not validate, but not the only
 * one, and the connectivity word
 * cannot name it); metered
 * network (945) is what the link
 * costs; VPN (946) is a tunnel
 * over the link; Wi-Fi state is
 * the radio; data saver (931) is
 * restraint policy.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside VPN,
 * and the in-world line speaks
 * only while a portal is present.
 * The shell never opens the
 * portal or its sign-in page,
 * never changes network settings
 * and never refuses a login over
 * this word — signing in is the
 * wearer's act, in the system's
 * own surface. No receiver: the
 * family's only public
 * broadcast, CONNECTIVITY_ACTION,
 * is deprecated and is not a
 * captive-portal signal, so the
 * read lands at create and on
 * resume, like VPN (946). Reading
 * rides the ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not absent.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's captive portal, as the shell classifies it. */
enum class CaptivePortalState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_CAPTIVE_PORTAL): a sign-in page intercepts traffic. */
    PRESENT,

    /** The active network carries no captive-portal capability. */
    ABSENT,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * arrives as a Boolean so this
 * half stays pure; null for a
 * refused read, no active
 * network, or missing
 * capabilities — none of which
 * can name a portal — is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_CAPTIVE_PORTAL,
 * and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun captivePortalState(
    rawCaptivePortal: Boolean?,
): CaptivePortalState = when (rawCaptivePortal) {
    true -> CaptivePortalState.PRESENT
    false -> CaptivePortalState.ABSENT
    null -> CaptivePortalState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun captivePortalIsWarning(
    state: CaptivePortalState,
): Boolean =
    state == CaptivePortalState.PRESENT

/**
 * The flat status line's
 * captive-portal word, always shown.
 */
fun captivePortalStatusWord(
    state: CaptivePortalState,
): String = when (state) {
    CaptivePortalState.UNKNOWN -> "unknown"
    CaptivePortalState.PRESENT -> "present"
    CaptivePortalState.ABSENT -> "absent"
}

/**
 * The in-world status suffix:
 * only a present captive portal
 * speaks. ABSENT and UNKNOWN say
 * nothing.
 */
fun captivePortalLoopLine(
    state: CaptivePortalState,
): String = when (state) {
    CaptivePortalState.PRESENT ->
        " — CAPTIVE PORTAL"
    CaptivePortalState.UNKNOWN,
    CaptivePortalState.ABSENT -> ""
}

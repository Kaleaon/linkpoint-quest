package app.linkpoint.quest.network

/**
 * M6 step 962 — the network
 * USB-transport state
 * contract, pure decision half
 * (docs/M6-NETWORK-USB-STATE.md).
 *
 * Steps 921–961 claimed the system
 * contracts around the session —
 * memory trim through network
 * local network (960) and
 * network ethernet (961). The
 * public capability words are
 * exhausted: what remains
 * unclaimed there is
 * carrier/telephony words and
 * NOT_ROAMING (no cellular
 * radio on Quest), passed over.
 * Of the transport words, VPN
 * (946) reads TRANSPORT_VPN and
 * ethernet (961) reads
 * TRANSPORT_ETHERNET.
 * TRANSPORT_WIFI is deliberately
 * passed over this step: Wi-Fi
 * presence is the normal Quest
 * state, so noting it in-world
 * would always speak. Whether
 * the active network rides USB
 * was still unclaimed: nothing
 * read the active network's
 * capabilities for TRANSPORT_USB
 * (surveyed by grep; the only
 * USB mentions were export
 * docs). A Quest whose active
 * network arrives over USB —
 * USB tethering or a USB
 * network gadget — is on an
 * unusual link worth naming:
 * it can explain tether
 * latency, a host-imposed data
 * cap, or a link that vanishes
 * when the cable does, and the
 * shell had no word for the
 * session riding it.
 *
 * The honest shape matches
 * steps 956–961: absence of
 * this transport is the NORMAL
 * state of almost every Quest
 * session and does NOT prove
 * the link is faulty; it is the
 * normal Wi-Fi state. So absence
 * earns no warning here, ever.
 * The flat status line always
 * names the state beside
 * network ethernet, and the
 * in-world line speaks only
 * while the transport is
 * PRESENT, as a positive note
 * (NETWORK USB). It is
 * distinct from its neighbours:
 * ethernet (961) is a wired
 * adapter or dock, not a USB
 * tether or gadget; Wi-Fi radio
 * (938) is whether the radio
 * itself is enabled, not what
 * the active network rides; VPN
 * (946) is the TRANSPORT_VPN
 * tunnel word; connectivity
 * (923) is whether a validated
 * network exists; network local
 * network (960) is a
 * local-network-only scope; the
 * capability words (948–959)
 * are their own affirmations.
 * The shell never changes
 * network settings, never asks
 * the platform to reroute
 * anything, and never refuses a
 * login over this word. No
 * receiver: the family's only
 * public broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and is not a USB
 * signal, so the read lands at
 * create and on resume, like
 * network ethernet (961).
 * Reading rides the
 * ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched. The constant is a
 * compile-time int (8 in the
 * android-34 jar, confirmed via
 * javap beside
 * NetworkCapabilities
 * .hasTransport(int)), so asking
 * an older runtime is safe: it
 * simply answers absent.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not USB.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's USB-transport affirmation, as classified. */
enum class NetworkUsbState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasTransport(TRANSPORT_USB): the link rides USB. */
    USB,

    /**
     * TRANSPORT_USB absent: the
     * ordinary state. It proves nothing wrong with
     * the link; it is the normal
     * Wi-Fi state.
     */
    NOT_USB,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the USB transport
 * itself: true is USB,
 * false is NOT_USB (the
 * normal Wi-Fi state, never a
 * fault verdict). It arrives as
 * a Boolean so this half stays
 * pure; null for a refused
 * read, no active network, or
 * missing capabilities — none
 * of which can name a verdict —
 * is UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasTransport(int) and
 * TRANSPORT_USB = 8, and
 * ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkUsbState(
    rawUsb: Boolean?,
): NetworkUsbState = when (rawUsb) {
    true -> NetworkUsbState.USB
    false -> NetworkUsbState.NOT_USB
    null -> NetworkUsbState.UNKNOWN
}

/**
 * Whether the state earns the in-world word. This is a
 * positive note, not a warning: only the transport's
 * presence speaks; its absence is ordinary and silent.
 */
fun networkUsbIsNoted(
    state: NetworkUsbState,
): Boolean =
    state == NetworkUsbState.USB

/**
 * The flat status line's
 * network-USB word, always shown.
 */
fun networkUsbStatusWord(
    state: NetworkUsbState,
): String = when (state) {
    NetworkUsbState.UNKNOWN -> "unknown"
    NetworkUsbState.USB -> "usb"
    NetworkUsbState.NOT_USB ->
        "not usb"
}

/**
 * The in-world status suffix:
 * only a USB-riding link
 * speaks, as a positive note.
 * NOT_USB and UNKNOWN say
 * nothing — absence is the
 * normal Wi-Fi state and proves
 * nothing about the link.
 */
fun networkUsbLoopLine(
    state: NetworkUsbState,
): String = when (state) {
    NetworkUsbState.USB ->
        " — NETWORK USB"
    NetworkUsbState.UNKNOWN,
    NetworkUsbState.NOT_USB -> ""
}

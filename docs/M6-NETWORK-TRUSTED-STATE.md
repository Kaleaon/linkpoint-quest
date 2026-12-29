# M6 step 951 — network trusted state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–950 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone, Bluetooth A2DP, stream mute, metered
network, VPN, captive portal, network suspended,
network congested, network restricted. Whether the
active network is trusted was still unclaimed: nothing
read the active network's capabilities for
`NET_CAPABILITY_TRUSTED` (surveyed by grep; the media
SSL UNTRUSTED word is a certificate verdict, not this).
An untrusted network is a real caution for grid
traffic — the platform does not vouch for the link the
login and circuit ride — despite a joined, validated
network, and the shell had no word for that caution.
It is distinct from its neighbours: connectivity (923)
is whether a validated network exists at all; metered
network (945) is what the link costs; VPN (946) is a
tunnel over the link; captive portal (947) is a
sign-in page intercepting traffic; network suspended
(948) is traffic stalled outright; network congested
(949) is traffic delayed by congestion; network
restricted (950) is a network not available for
general use; Wi-Fi state is the radio; data saver
(931) is restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkTrustedState.kt`, beside the
connectivity, data-saver, metered-network, VPN,
captive-portal, network-suspended, network-congested,
network-restricted and Wi-Fi models whose answers it
is not). The activity reads
`(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
network-restricted read, before the first render) and
re-reads it on resume beside the network-restricted
refresh. The read asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasCapability(NET_CAPABILITY_TRUSTED)`. With no
active network, or no capabilities for it, there is no
link whose trust could be named — the connectivity
word already says offline — so those cases classify
unknown rather than letting a platform default speak
for a network that is not there. No receiver: the
only public broadcast in the family,
`CONNECTIVITY_ACTION`, is deprecated (confirmed in
the android-34 jar via javap, beside
`NetworkCapabilities.hasCapability(int)`,
`NET_CAPABILITY_TRUSTED` = 14 and
`ConnectivityManager.getNetworkCapabilities`) and is
not a trusted-network signal, so trust raised or
cleared while resumed is seen at the next resume,
like network restricted (950). The step-923
default-network callback already fires on capability
changes and could carry this read later; this step
keeps the resume-only shape of its neighbours rather
than widening that callback's job unasked. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared beside `INTERNET`, so the manifest
is untouched and no permission is added; changing
network settings is never done. A refused read
leaves whatever the last read gave (or unknown)
standing. Cold start creates nothing heavy: one
read, no receiver.

The pure model classifies the platform's answer:
true (TRUSTED capability present) TRUSTED, false
NOT_TRUSTED, and null for a refused read, no active
network or missing capabilities UNKNOWN, never
guessed at, never alarmed on, and not TRUSTED.

The flat status line always names the state beside
network restricted: `Network trusted: trusted`,
`not trusted`, or `unknown`.

The in-world loop line speaks only while the network
is not trusted (`— NETWORK NOT TRUSTED`), after the
network-restricted word. Trusted and unknown say
nothing — the same rule the network, battery,
thermal, power-save, storage, device-idle,
airplane-mode, data-saver, background-restricted,
standby, screen, lock, DND, ringer, Wi-Fi,
microphone, audio-mode, Bluetooth SCO, speakerphone,
Bluetooth A2DP, stream mute, metered network, VPN,
network-suspended, network-congested and
network-restricted lines follow.

Nothing is gated on the state: no login is refused
over trust, no fetch is throttled by this word, the
circuit is never torn down, and the shell never
changes network settings. Reporting only, honestly:
claiming a response the shell does not make would be
worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1005, 12 checks (10605 total): the
doc, the reads' classification, an unread read
reading unknown and not trusted, warning only while
not trusted, the flat word, the loop line speaking
only while not trusted, the initial read at create
after the network-restricted read and before the
first render (with the UNKNOWN-until-read pin), the
resume re-read with no receiver, both status lines
carrying the state, the pure model / no
network-changing ask, a not-trusted network warning
on its own word while connectivity, VPN, captive
portal and network restricted may read fine, and
each state on its own word. The step-923 adjacency
pin moved with the new read (the network-trusted
read now stands between the network-restricted read
and the first render) and was updated, and section
1005 is chained at the end of section 1004. Targeted
compile of the pure model + section 1005 ran 12/12
PASS. Whole verify.sh remains owed from step 931
(box memory pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Network trusted: trusted` beside the
network-restricted word — the expected word on a
plain home network. If Horizon OS ever marks the
active network not trusted, return to Linkpoint: the
word should follow (`not trusted`, with the in-world
loop line gaining its NETWORK NOT TRUSTED word), and
clear to `trusted` once the platform vouches for the
link again. Confirm Horizon OS exposes the
capability at all — unknown forever, or a word that
never moves, is the platform's answer.

## Landing

Remote f5e81d5ceeb9de9b55ce79a6edd5c85608a4d1c1,
tree b20cf2b66fb663626441203420eb858a68c36310
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 2b4d4e3a. UNVERIFIED-ON-DEVICE.

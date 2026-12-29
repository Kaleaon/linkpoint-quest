# M6 step 953 — network internet state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–952 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone, Bluetooth A2DP, stream mute, metered
network, VPN, captive portal, network suspended,
network congested, network restricted, network
trusted, network internet. Whether the active network
offers internet access was still unclaimed: nothing read the
active network's capabilities for
`NET_CAPABILITY_INTERNET` (surveyed by grep; the
media WebView internet hits are a drawable, not
this). A network without the internet capability
offers no internet access — a real caution
for grid traffic the login and circuit ride —
despite a joined, validated network, and the shell
had no word for that caution.
It is distinct from its neighbours: connectivity (923)
is whether a validated network exists at all; metered
network (945) is what the link costs; VPN (946) is a
tunnel over the link; captive portal (947) is a
sign-in page intercepting traffic; network suspended
(948) is traffic stalled outright; network congested
(949) is traffic delayed by congestion; network
restricted (950) is a network not available for
general use; network trusted (951) is whether the
platform vouches for the link; network internet (952)
is foreground availability; Wi-Fi state is the
radio; data saver
(931) is restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkInternetState.kt`, beside the
connectivity, data-saver, metered-network, VPN,
captive-portal, network-suspended, network-congested,
network-restricted, network-trusted, network-internet
and Wi-Fi models
whose answers it is not). The activity reads
`(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
network-internet read, before the first render) and
re-reads it on resume beside the network-internet
refresh. The read asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasCapability(NET_CAPABILITY_INTERNET)`. With no
active network, or no capabilities for it, there is no
link whose internet availability could be named —
the connectivity
word already says offline — so those cases classify
unknown rather than letting a platform default speak
for a network that is not there. No receiver: the
only public broadcast in the family,
`CONNECTIVITY_ACTION`, is deprecated (confirmed in
the android-34 jar via javap, beside
`NetworkCapabilities.hasCapability(int)`,
`NET_CAPABILITY_INTERNET` = 19 and
`ConnectivityManager.getNetworkCapabilities`) and is
not an internet-network signal, so internet
availability gained or lost while resumed is seen at
the next resume, like network internet (952). The step-923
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
true (HAS_INTERNET capability present — the network
is offers internet access) HAS_INTERNET, false
NO_INTERNET, and null for a refused read, no
active network or missing capabilities UNKNOWN,
never guessed at, never alarmed on, and not
HAS_INTERNET.

The flat status line always names the state beside
network internet: `Network internet: has internet`,
`no internet`, or `unknown`.

The in-world loop line speaks only while the network
is no internet (`— NETWORK NO INTERNET`), after
the network-internet word. Has-internet and unknown say
nothing — the same rule the network, battery,
thermal, power-save, storage, device-idle,
airplane-mode, data-saver, background-restricted,
standby, screen, lock, DND, ringer, Wi-Fi,
microphone, audio-mode, Bluetooth SCO, speakerphone,
Bluetooth A2DP, stream mute, metered network, VPN,
network-suspended, network-congested,
network-restricted, network-trusted and
network-internet lines follow.

Nothing is gated on the state: no login is refused
over internet availability, no fetch is throttled by this word, the
circuit is never torn down, and the shell never
changes network settings. Reporting only, honestly:
claiming a response the shell does not make would be
worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1007, 12 checks (10629 total): the
doc, the reads' classification, an unread read
reading unknown and no internet, warning only
while no internet, the flat word, the loop line
speaking only while no internet, the initial read
at create after the network-internet read and before
the first render (with the UNKNOWN-until-read pin),
the resume re-read with no receiver, both status
lines carrying the state, the pure model / no
network-changing ask, a no-internet network
warning on its own word while connectivity, VPN,
captive portal, network trusted and network internet
may read fine,
and each state on its own word. The step-923
adjacency pin moved with the new read (the
network-internet read now stands between the
network-internet read and the first render) and was
updated, and section 1007 is chained at the end of
section 1005. Targeted compile of the pure model +
section 1007 ran 12/12
PASS. Whole verify.sh remains owed from step 931
(box memory pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Network internet: has internet` beside the
network-internet word — the expected word on a plain
home network. If Horizon OS ever marks the active
network no internet, return to Linkpoint: the
word should follow (`no internet`, with the
in-world loop line gaining its NETWORK NOT
HAS_INTERNET word), and clear to `internet` once the
network is offers internet access again.
Confirm Horizon OS exposes the
capability at all — unknown forever, or a word that
never moves, is the platform's answer.

## Landing

Remote f5e81d5ceeb9de9b55ce79a6edd5c85608a4d1c1,
tree b20cf2b66fb663626441203420eb858a68c36310
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 2b4d4e3a. UNVERIFIED-ON-DEVICE.

# M6 step 954 — network not-VPN state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–953 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone, Bluetooth A2DP, stream mute, metered
network, VPN, captive portal, network suspended,
network congested, network restricted, network
trusted, network foreground, network internet.
Whether the platform affirms the active network is
not a VPN was still unclaimed: nothing read the
active network's capabilities for
`NET_CAPABILITY_NOT_VPN` (surveyed by grep; no
NOT_VPN, NotVpn or not-vpn anywhere in the shell,
tools or docs). The capability's absence is the
platform saying this network is a VPN — a real
caution for grid traffic the login and circuit
ride, since a tunnel reroutes it — and the shell
had no word for that caution on this signal.
It is distinct from its neighbours: VPN (946) is
the `TRANSPORT_VPN` transport type, a different
platform signal from this capability affirmation,
and the two can be read side by side; connectivity
(923) is whether a validated network exists at all;
metered network (945) is what the link costs;
captive portal (947) is a sign-in page intercepting
traffic; network suspended (948) is traffic stalled
outright; network congested (949) is traffic
delayed by congestion; network restricted (950) is
a network not available for general use; network
trusted (951) is whether the platform vouches for
the link; network foreground (952) is foreground
availability; network internet (953) is internet
access; Wi-Fi state is the radio; data saver
(931) is restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkNotVpnState.kt`, beside the
connectivity, data-saver, metered-network, VPN,
captive-portal, network-suspended, network-congested,
network-restricted, network-trusted, network-foreground,
network-internet and Wi-Fi models
whose answers it is not). The activity reads
`(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
network-internet read, before the first render) and
re-reads it on resume beside the network-internet
refresh. The read asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasCapability(NET_CAPABILITY_NOT_VPN)`. With no
active network, or no capabilities for it, there is no
link whose not-VPN affirmation could be named —
the connectivity
word already says offline — so those cases classify
unknown rather than letting a platform default speak
for a network that is not there. No receiver: the
only public broadcast in the family,
`CONNECTIVITY_ACTION`, is deprecated (confirmed in
the android-34 jar via javap, beside
`NetworkCapabilities.hasCapability(int)`,
`NET_CAPABILITY_NOT_VPN` = 15 and
`ConnectivityManager.getNetworkCapabilities`) and is
not a not-VPN signal, so a VPN gained or lost while
resumed is seen at
the next resume, like network internet (953). The step-923
default-network callback already fires on capability
changes and could carry this read later; this step
keeps the resume-only shape of its neighbours rather
than widening that callback's job unasked. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared beside `INTERNET`, so the manifest
is untouched and no permission is added; changing
network settings is never done, and a VPN is never
started, stopped or reconfigured. A refused read
leaves whatever the last read gave (or unknown)
standing. Cold start creates nothing heavy: one
read, no receiver.

The pure model classifies the platform's answer:
true (NOT_VPN capability present — the platform
affirms the network is not a VPN) NOT_VPN, false
VPN, and null for a refused read, no
active network or missing capabilities UNKNOWN,
never guessed at, never alarmed on, and not
NOT_VPN.

The flat status line always names the state beside
network internet: `Network not VPN: not VPN`,
`VPN`, or `unknown`.

The in-world loop line speaks only while the network
is a VPN (`— NETWORK VPN`), after
the network-internet word. Not-VPN and unknown say
nothing — the same rule the network, battery,
thermal, power-save, storage, device-idle,
airplane-mode, data-saver, background-restricted,
standby, screen, lock, DND, ringer, Wi-Fi,
microphone, audio-mode, Bluetooth SCO, speakerphone,
Bluetooth A2DP, stream mute, metered network, VPN,
network-suspended, network-congested,
network-restricted, network-trusted, network-foreground and
network-internet lines follow.

Nothing is gated on the state: no login is refused
over the not-VPN affirmation, no fetch is throttled by this word, the
circuit is never torn down, and the shell never
changes network settings. Reporting only, honestly:
claiming a response the shell does not make would be
worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1008, 12 checks (10641 total): the
doc, the reads' classification, an unread read
reading unknown and not not-VPN, warning only
while VPN, the flat word, the loop line
speaking only while VPN, the initial read
at create after the network-internet read and before
the first render (with the UNKNOWN-until-read pin),
the resume re-read with no receiver, both status
lines carrying the state, the pure model / no
network-changing ask, a VPN network
warning on its own word while connectivity,
captive portal, network trusted and network internet
may read fine,
and each state on its own word. The step-923
adjacency pin moved with the new read (the
network-not-VPN read now stands between the
network-internet read and the first render) and was
updated, and section 1008 is chained at the end of
section 1007. Targeted compile of the pure model +
section 1008 ran 12/12
PASS. Whole verify.sh remains owed from step 931
(box memory pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Network not VPN: not VPN` beside the
network-internet word — the expected word on a plain
home network. If a VPN is ever active on the
headset, return to Linkpoint: the
word should follow (`VPN`, with the
in-world loop line gaining its NETWORK VPN
word), and clear to `not VPN` once the
VPN is gone.
Confirm Horizon OS exposes the
capability at all — unknown forever, or a word that
never moves, is the platform's answer.

## Landing

Remote 77ec047e5cab069309fb2d843bc55f3a5f4d7bbe,
tree 8983df1b3c5a310335388f2186a9ecb53565d83c
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 175f6e84. UNVERIFIED-ON-DEVICE.

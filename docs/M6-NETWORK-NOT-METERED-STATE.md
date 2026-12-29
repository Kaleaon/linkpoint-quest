# M6 step 955 — network not-metered state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–954 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone, Bluetooth A2DP, stream mute, metered
network, VPN, captive portal, network suspended,
network congested, network restricted, network
trusted, network foreground, network internet,
network not-VPN. Whether the platform affirms the
active network is not metered was still unclaimed:
nothing read the active network's capabilities for
`NET_CAPABILITY_NOT_METERED` (surveyed by grep; no
NOT_METERED, NotMetered or not-metered anywhere in
the shell, tools or docs). The capability's absence
is the platform saying this network is metered — a
real caution for grid traffic the login and circuit
ride, since a metered link may charge for it — and
the shell had no word for that caution on this
signal.
It is distinct from its neighbours: metered network
(945) is the `isActiveNetworkMetered` read, a
different platform signal from this capability
affirmation, and the two can be read side by side
(the not-VPN step 954 set that precedent against the
VPN transport); connectivity (923) is whether a
validated network exists at all; VPN (946) and
network not-VPN (954) are the tunnel words; captive
portal (947) is a sign-in page intercepting traffic;
network suspended (948) is traffic stalled outright;
network congested (949) is traffic delayed by
congestion; network restricted (950) is a network
not available for general use; network trusted (951)
is whether the platform vouches for the link; network
foreground (952) is foreground availability; network
internet (953) is internet access; Wi-Fi state is
the radio; data saver (931) is restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkNotMeteredState.kt`, beside the
connectivity, data-saver, metered-network, VPN,
captive-portal, network-suspended, network-congested,
network-restricted, network-trusted, network-foreground,
network-internet, network-not-VPN and Wi-Fi models
whose answers it is not). The activity reads
`(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
network-not-VPN read, before the first render) and
re-reads it on resume beside the network-not-VPN
refresh. The read asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasCapability(NET_CAPABILITY_NOT_METERED)`. With no
active network, or no capabilities for it, there is no
link whose not-metered affirmation could be named —
the connectivity
word already says offline — so those cases classify
unknown rather than letting a platform default speak
for a network that is not there. No receiver: the
only public broadcast in the family,
`CONNECTIVITY_ACTION`, is deprecated (confirmed in
the android-34 jar via javap, beside
`NetworkCapabilities.hasCapability(int)`,
`NET_CAPABILITY_NOT_METERED` = 11 and
`ConnectivityManager.getNetworkCapabilities`) and is
not a not-metered signal, so a metered state gained
or lost while resumed is seen at
the next resume, like network not-VPN (954). The step-923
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
true (NOT_METERED capability present — the platform
affirms the network is not metered) NOT_METERED,
false METERED, and null for a refused read, no
active network or missing capabilities UNKNOWN,
never guessed at, never alarmed on, and not
NOT_METERED.

The flat status line always names the state beside
network not VPN: `Network not metered: not metered`,
`metered`, or `unknown`.

The in-world loop line speaks only while the network
is metered on this signal (`— NETWORK METERED`),
after the network-not-VPN word, worded apart from
step 945's `— METERED NETWORK` so the two signals
never read as one. Not-metered and unknown say
nothing — the same rule the network, battery,
thermal, power-save, storage, device-idle,
airplane-mode, data-saver, background-restricted,
standby, screen, lock, DND, ringer, Wi-Fi,
microphone, audio-mode, Bluetooth SCO, speakerphone,
Bluetooth A2DP, stream mute, metered network, VPN,
network-suspended, network-congested,
network-restricted, network-trusted, network-foreground,
network-internet and network-not-VPN lines follow.

Nothing is gated on the state: no login is refused
over the not-metered affirmation, no fetch is throttled by this word, the
circuit is never torn down, and the shell never
changes network settings. Reporting only, honestly:
claiming a response the shell does not make would be
worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1009, 12 checks (10653 total): the
doc, the reads' classification, an unread read
reading unknown and not not-metered, warning only
while metered, the flat word, the loop line
speaking only while metered, the initial read
at create after the network-not-VPN read and before
the first render (with the UNKNOWN-until-read pin),
the resume re-read with no receiver, both status
lines carrying the state, the pure model / no
network-changing ask, a metered network
warning on its own word while connectivity,
captive portal, network trusted and network internet
may read fine,
and each state on its own word (apart from step
945's). The step-923
adjacency pin moved with the new read (the
network-not-metered read now stands between the
network-not-VPN read and the first render) and was
updated, and section 1009 is chained at the end of
section 1008. Targeted compile of the pure model +
section 1009 ran 12/12
PASS. Whole verify.sh remains owed from step 931
(box memory pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Network not metered: not metered` beside the
network-not-VPN word — the expected word on a plain
home network. If the headset ever joins a metered
link (a phone hotspot the platform marks metered),
return to Linkpoint: the
word should follow (`metered`, with the
in-world loop line gaining its NETWORK METERED
word), and clear to `not metered` once back on an
unmetered link.
Confirm Horizon OS exposes the
capability at all — unknown forever, or a word that
never moves, is the platform's answer.

## Landing

Remote 01133656eed45a70cfe8ef0097a106a58b2eb948,
tree 84f7e35cfe3ebe5211c625f1820cbc18e701d761
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local dd19cf44. UNVERIFIED-ON-DEVICE.

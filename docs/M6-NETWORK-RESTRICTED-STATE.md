# M6 step 950 — network restricted state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–949 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone, Bluetooth A2DP, stream mute, metered
network, VPN, captive portal,
network suspended, network congested. Whether the
active network is restricted was still unclaimed: nothing
read the active network's capabilities for
`NET_CAPABILITY_NOT_RESTRICTED` (surveyed by grep). A
restricted network is not available for general use
— ordinary app traffic should not expect to flow on
it — despite a joined, validated network, and the
shell had no word for that refusal. It is distinct from its neighbours:
connectivity (923) is whether a validated network
exists at all; metered network (945) is what the
link costs; VPN (946) is a tunnel over the link;
captive portal (947) is a sign-in page intercepting
traffic; network suspended (948) is traffic stalled
outright; network congested (949) is traffic delayed
by congestion; Wi-Fi state is the radio; data saver (931)
is restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkRestrictedState.kt`, beside the
connectivity, data-saver, metered-network, VPN,
captive-portal, network-suspended, network-congested
and Wi-Fi models whose answers it is
not). The activity reads
`(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
network-congested read, before the first render) and
re-reads it on resume beside the network-congested
refresh. The read asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasCapability(NET_CAPABILITY_NOT_RESTRICTED)` — the
capability names the good case, so the pure model
inverts it: capability present is NOT_RESTRICTED,
absent is RESTRICTED. With no active network, or no
capabilities for it, there is no link whose
restriction could be named — the connectivity word
already says offline — so those cases classify
unknown rather than letting a platform default speak
for a network that is not there. No receiver: the
only public broadcast in the family,
`CONNECTIVITY_ACTION`, is deprecated (confirmed in
the android-34 jar via javap, beside
`NetworkCapabilities.hasCapability(int)`,
`NET_CAPABILITY_NOT_RESTRICTED` and
`ConnectivityManager.getNetworkCapabilities`) and is
not a restricted-network signal, so a restriction
raised or cleared while resumed is seen at the next
resume, like network congested (949). The step-923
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
true (NOT_RESTRICTED capability present)
NOT_RESTRICTED, false RESTRICTED, and null for a
refused read, no active network or missing
capabilities UNKNOWN, never guessed at, never
alarmed on, and not NOT_RESTRICTED.

The flat status line always names the state beside
network congested: `Network restricted: restricted`,
`not restricted`, or `unknown`.

The in-world loop line speaks only while the network
is restricted (`— NETWORK RESTRICTED`), after the
network-congested word. Not restricted and unknown say
nothing — the same rule the network, battery,
thermal, power-save, storage, device-idle,
airplane-mode, data-saver, background-restricted,
standby, screen, lock, DND, ringer, Wi-Fi,
microphone, audio-mode, Bluetooth SCO, speakerphone,
Bluetooth A2DP, stream mute, metered network, VPN
network-suspended and network-congested lines follow.

Nothing is gated on the state: no login is refused
over a restriction, no fetch is throttled by this
word, the circuit is never torn down, and the shell
never changes network settings. Reporting only,
honestly: claiming a response the shell does not
make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1004, 12 checks (10593 total): the
doc, the reads' classification (including the
inversion), an unread read reading unknown and not
not-restricted, warning only while restricted, the
flat word, the loop line speaking only while
restricted, the initial read at create after the
network-congested read and before the first render
(with the UNKNOWN-until-read pin), the resume
re-read with no receiver, both status lines carrying
the state, the pure model / no network-changing
ask, a restricted network warning on its own word
while connectivity, VPN, captive portal and
network congested may read
fine, and each state on its own word. The step-923
adjacency pin moved with the new read (the
network-restricted read now stands between the
network-congested read and the first render) and was
updated, and section 1004 is chained at the end of
section 1003. Targeted compile of the pure model +
section 1004 ran 12/12 PASS. Whole verify.sh remains
owed from step 931 (box memory pressure) — do not
claim it.

## First Quest run

At the login form, the flat status reads
`Network restricted: not restricted` beside the
network-congested word — the expected word on a plain
home network. If Horizon OS ever marks the active
network restricted, return to Linkpoint: the word
should follow (`restricted`, with the in-world loop
line gaining its NETWORK RESTRICTED word), and clear
to `not restricted` once the restriction lifts. Confirm
Horizon OS exposes the capability at all — unknown
forever, or a word that never moves, is the
platform's answer.

## Landing

Remote 21e1f73c3afa7d700d77036de310bdabfca5b2b8,
tree 67470d93b9f00d49ee2fa059ababcb0773cbbf95
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local d737d64f. UNVERIFIED-ON-DEVICE.

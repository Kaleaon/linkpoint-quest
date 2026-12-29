# M6 step 952 — network foreground state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–951 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone, Bluetooth A2DP, stream mute, metered
network, VPN, captive portal, network suspended,
network congested, network restricted, network
trusted. Whether the active network is available for
foreground use was still unclaimed: nothing read the
active network's capabilities for
`NET_CAPABILITY_FOREGROUND` (surveyed by grep; the
media WebView foreground hits are a drawable, not
this). A network without the foreground capability
is not available for foreground use — a real caution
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
platform vouches for the link; Wi-Fi state is the
radio; data saver
(931) is restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkForegroundState.kt`, beside the
connectivity, data-saver, metered-network, VPN,
captive-portal, network-suspended, network-congested,
network-restricted, network-trusted and Wi-Fi models
whose answers it is not). The activity reads
`(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
network-trusted read, before the first render) and
re-reads it on resume beside the network-trusted
refresh. The read asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasCapability(NET_CAPABILITY_FOREGROUND)`. With no
active network, or no capabilities for it, there is no
link whose foreground availability could be named —
the connectivity
word already says offline — so those cases classify
unknown rather than letting a platform default speak
for a network that is not there. No receiver: the
only public broadcast in the family,
`CONNECTIVITY_ACTION`, is deprecated (confirmed in
the android-34 jar via javap, beside
`NetworkCapabilities.hasCapability(int)`,
`NET_CAPABILITY_FOREGROUND` = 19 and
`ConnectivityManager.getNetworkCapabilities`) and is
not a foreground-network signal, so foreground
availability gained or lost while resumed is seen at
the next resume, like network trusted (951). The step-923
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
true (FOREGROUND capability present — the network
is available for foreground use) FOREGROUND, false
NOT_FOREGROUND, and null for a refused read, no
active network or missing capabilities UNKNOWN,
never guessed at, never alarmed on, and not
FOREGROUND.

The flat status line always names the state beside
network trusted: `Network foreground: foreground`,
`not foreground`, or `unknown`.

The in-world loop line speaks only while the network
is not foreground (`— NETWORK NOT FOREGROUND`), after
the network-trusted word. Foreground and unknown say
nothing — the same rule the network, battery,
thermal, power-save, storage, device-idle,
airplane-mode, data-saver, background-restricted,
standby, screen, lock, DND, ringer, Wi-Fi,
microphone, audio-mode, Bluetooth SCO, speakerphone,
Bluetooth A2DP, stream mute, metered network, VPN,
network-suspended, network-congested,
network-restricted and network-trusted lines follow.

Nothing is gated on the state: no login is refused
over foreground availability, no fetch is throttled by this word, the
circuit is never torn down, and the shell never
changes network settings. Reporting only, honestly:
claiming a response the shell does not make would be
worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1006, 12 checks (10617 total): the
doc, the reads' classification, an unread read
reading unknown and not foreground, warning only
while not foreground, the flat word, the loop line
speaking only while not foreground, the initial read
at create after the network-trusted read and before
the first render (with the UNKNOWN-until-read pin),
the resume re-read with no receiver, both status
lines carrying the state, the pure model / no
network-changing ask, a not-foreground network
warning on its own word while connectivity, VPN,
captive portal and network trusted may read fine,
and each state on its own word. The step-923
adjacency pin moved with the new read (the
network-foreground read now stands between the
network-trusted read and the first render) and was
updated, and section 1006 is chained at the end of
section 1005. Targeted compile of the pure model +
section 1006 ran 12/12
PASS. Whole verify.sh remains owed from step 931
(box memory pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Network foreground: foreground` beside the
network-trusted word — the expected word on a plain
home network. If Horizon OS ever marks the active
network not foreground, return to Linkpoint: the
word should follow (`not foreground`, with the
in-world loop line gaining its NETWORK NOT
FOREGROUND word), and clear to `foreground` once the
network is available for foreground use again.
Confirm Horizon OS exposes the
capability at all — unknown forever, or a word that
never moves, is the platform's answer.

## Landing

Remote f5e81d5ceeb9de9b55ce79a6edd5c85608a4d1c1,
tree b20cf2b66fb663626441203420eb858a68c36310
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 2b4d4e3a. UNVERIFIED-ON-DEVICE.

## Landing

Remote f20382f82f3da3a929e6ace002de79c8a13dea86,
tree ce1cbb484b8cd63fb7226ca188508b67f08a7e4b
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 10554752. UNVERIFIED-ON-DEVICE.

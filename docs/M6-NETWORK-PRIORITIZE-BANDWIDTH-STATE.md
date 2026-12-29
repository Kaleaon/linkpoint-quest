# M6 step 959 — network prioritize-bandwidth state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–958 claimed the system contracts around the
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
network not-VPN, network not-metered, network
temporarily-not-metered, network Wi-Fi P2P, network
prioritize latency. Whether the platform says the
active network prioritizes bandwidth was still
unclaimed: nothing read the active
network's capabilities for
`NET_CAPABILITY_PRIORITIZE_BANDWIDTH` (surveyed by
grep; no PRIORITIZE_BANDWIDTH or PrioritizeBandwidth
anywhere in the shell, tools or docs). Its sibling
`NET_CAPABILITY_PRIORITIZE_LATENCY` is a different
affirmation — latency-first, not bandwidth-first —
claimed by step 958, not by this step. The hidden
PARTIAL_CONNECTIVITY capability stays passed over
(not in the public android-34 jar), and NOT_ROAMING
stays passed over: Quest has no cellular radio. The
PRIORITIZE_BANDWIDTH capability marks a network the
platform treats as bandwidth-first rather than
latency-first — the trade a VR grid session cares
about when a region's assets, textures and meshes
stream in — and the shell had no word for it.
It is distinct from its neighbours: connectivity
(923) is whether a validated network exists at all;
network congested (949) is traffic delayed by
congestion, an observed condition rather than a
priority policy; network suspended (948) is traffic
stalled outright; network restricted (950) is a
network not available for general use; network
trusted (951) is whether the platform vouches for
the link; network foreground (952) is foreground
availability; network internet (953) is internet
access; VPN (946) and network not-VPN (954) are the
tunnel words; network not-metered (955) and
temporarily-not-metered (956) are the metering
words; network Wi-Fi P2P (957) is a direct peer
link; network prioritize latency (958) is the
latency-first affirmation; data saver (931) is
restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkPrioritizeBandwidthState.kt`,
beside the connectivity, data-saver, metered-network,
VPN, captive-portal, network-suspended,
network-congested, network-restricted,
network-trusted, network-foreground,
network-internet, network-not-VPN,
network-not-metered, network-temporarily-not-metered,
network-Wi-Fi-P2P, network-prioritize-latency and
Wi-Fi models whose answers it
is not). The activity reads
`(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
network-prioritize-latency read, before the first
render) and re-reads it on resume beside the
network-prioritize-latency refresh. The read asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasCapability(NET_CAPABILITY_PRIORITIZE_BANDWIDTH)`.
With no active network, or no capabilities for it,
there is no link whose priority could be named — the
connectivity word already says offline — so those
cases classify unknown rather than letting a
platform default speak for a network that is not
there. No receiver: the only public broadcast in the
family, `CONNECTIVITY_ACTION`, is deprecated
(confirmed in the android-34 jar via javap, beside
`NetworkCapabilities.hasCapability(int)`,
`NET_CAPABILITY_PRIORITIZE_BANDWIDTH` = 35 and
`ConnectivityManager.getNetworkCapabilities`) and is
not a prioritize-bandwidth signal, so the capability
gained or lost while resumed is seen at the next
resume, like network prioritize latency (958). The step-923
default-network callback already fires on capability
changes and could carry this read later; this step
keeps the resume-only shape of its neighbours rather
than widening that callback's job unasked. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared beside `INTERNET`, so the manifest
is untouched and no permission is added; changing
network settings is never done, and the platform is
never asked to prioritize anything. The constant is
a compile-time int, so asking a runtime older than
the capability is safe: it simply answers absent. A
refused read leaves whatever the last read gave (or
unknown) standing. Cold start creates nothing heavy:
one read, no receiver.

The pure model classifies the platform's answer:
true (PRIORITIZE_BANDWIDTH capability present — the
platform affirms a bandwidth-first network)
PRIORITIZE_BANDWIDTH, false NOT_PRIORITIZE_BANDWIDTH,
and null for a refused read, no active network or
missing capabilities UNKNOWN, never guessed at,
never alarmed on, and not PRIORITIZE_BANDWIDTH.

The honest shape matches steps 956–958, and the
difference from the warning steps is deliberate:
absence of this capability is the normal state of
almost every network, and it does not prove the link
is slow, narrow or faulty. Warning on absence here would cry
wolf on every plain home network. So absence is
silent in-world, and the in-world line speaks only
while the capability is present, as a positive note.
The pure model's noted predicate is named for that
(IsNoted, not IsWarning) so no later reader mistakes
it for an alarm.

The flat status line always names the state beside
network prioritize latency:
`Network prioritize bandwidth: prioritize bandwidth`,
`not prioritize bandwidth`, or `unknown`.

The in-world loop line speaks only while a
bandwidth-prioritizing network is present
(`— NETWORK PRIORITIZE BANDWIDTH`), after the
network-prioritize-latency word. Not-prioritize-bandwidth and
unknown say nothing — absence is ordinary, and
silence is the honest word for it.

Nothing is gated on the state: no login is refused
over a network without the capability, no fetch is
throttled by this word, the circuit is never torn
down, the shell never asks the platform to
prioritize bandwidth on its own say-so, and it never
changes network settings. Reporting only, honestly:
claiming a response the shell does not make would be
worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1013, 12 checks (10701 total): the
doc, the reads' classification, an unread read
reading unknown and not prioritize-bandwidth, noted
only while present, the flat word, the loop line
noting only a present bandwidth-first network, the
initial read at create after the
network-prioritize-latency read and before the first render (with the
UNKNOWN-until-read pin), the resume re-read with no
receiver, both status lines carrying the state, the
pure model / no network-changing ask, absence never
reading as a fault, and each state on its own word.
The step-923 adjacency pin moved with the new read
(the network-prioritize-bandwidth read now stands
between the network-prioritize-latency read and
the first
render) and was updated, and section 1013 is chained
at the end of section 1012. Targeted compile of the
pure model + section 1013 ran 12/12 PASS. Whole
verify.sh remains owed from step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Network prioritize bandwidth: not prioritize bandwidth`
beside the network-prioritize-latency word — the
expected
word on a plain home network. On a network the
platform marks bandwidth-first (for example a
high-bandwidth slice or a router profile Horizon OS
recognizes), the word should follow
(`prioritize bandwidth`, with the in-world loop line
gaining its NETWORK PRIORITIZE BANDWIDTH note), and
clear once the headset returns to an ordinary link.
Confirm Horizon OS exposes the capability at all —
unknown forever, or a word that never moves, is the
platform's answer.

## Landing

Remote 8bcb4fb02f5dcc57990269f5fe00a4ff89be89d1,
tree aba2bc3552892fa39f026f7e38584852f21c6847
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local d3f29879. UNVERIFIED-ON-DEVICE.

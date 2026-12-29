# M6 step 960 — network local-network state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–959 claimed the system contracts around the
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
prioritize latency, network prioritize bandwidth.
Whether the platform says the active network is a
local-network-only network was still
unclaimed: nothing read the active
network's capabilities for
`NET_CAPABILITY_LOCAL_NETWORK` (surveyed by
grep; no LOCAL_NETWORK or LocalNetwork
anywhere in the shell, tools or docs). Claimed public capabilities
already include CAPTIVE_PORTAL, FOREGROUND, INTERNET,
NOT_CONGESTED, NOT_METERED, NOT_RESTRICTED,
NOT_SUSPENDED, NOT_VPN, PRIORITIZE_BANDWIDTH,
PRIORITIZE_LATENCY, TEMPORARILY_NOT_METERED, TRUSTED,
VALIDATED and WIFI_P2P. The remaining unclaimed
public capabilities are carrier/telephony words
(CBS/DUN/EIMS/ENTERPRISE/FOTA/HEAD_UNIT/IA/IMS/MCX/
MMS/MMTEL/RCS/SUPL/XCAP) and NOT_ROAMING (no cellular
radio on Quest) — passed over. The LOCAL_NETWORK
capability marks a local-network-only network —
relevant to a LAN OpenSim or local grid host, where
the useful destination sits on the same network —
and the shell had no word for it.
It is distinct from its neighbours: connectivity
(923) is whether a validated network exists at all;
network congested (949) is traffic delayed by
congestion, an observed condition; network suspended (948) is traffic
stalled outright; network restricted (950) is a
network not available for general use; network
trusted (951) is whether the platform vouches for
the link; network foreground (952) is foreground
availability; network internet (953) is internet
access; VPN (946) and network not-VPN (954) are the
tunnel words; network not-metered (955) and
temporarily-not-metered (956) are the metering
words; network Wi-Fi P2P (957) is a direct peer
link; network prioritize latency (958) and network
prioritize bandwidth (959) are the priority
affirmations; data saver (931) is
restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkLocalNetworkState.kt`,
beside the connectivity, data-saver, metered-network,
VPN, captive-portal, network-suspended,
network-congested, network-restricted,
network-trusted, network-foreground,
network-internet, network-not-VPN,
network-not-metered, network-temporarily-not-metered,
network-Wi-Fi-P2P, network-prioritize-latency,
network-prioritize-bandwidth and
Wi-Fi models whose answers it
is not). The activity reads
`(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
network-prioritize-bandwidth read, before the first
render) and re-reads it on resume beside the
network-prioritize-bandwidth refresh. The read asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasCapability(NET_CAPABILITY_LOCAL_NETWORK)`.
With no active network, or no capabilities for it,
there is no link whose scope could be named — the
connectivity word already says offline — so those
cases classify unknown rather than letting a
platform default speak for a network that is not
there. No receiver: the only public broadcast in the
family, `CONNECTIVITY_ACTION`, is deprecated
(confirmed in the android-34 jar via javap, beside
`NetworkCapabilities.hasCapability(int)`,
`NET_CAPABILITY_LOCAL_NETWORK` = 36 and
`ConnectivityManager.getNetworkCapabilities`) and is
not a local-network signal, so the capability
gained or lost while resumed is seen at the next
resume, like network prioritize bandwidth (959). The step-923
default-network callback already fires on capability
changes and could carry this read later; this step
keeps the resume-only shape of its neighbours rather
than widening that callback's job unasked. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared beside `INTERNET`, so the manifest
is untouched and no permission is added; changing
network settings is never done, and the platform is
never asked to reroute anything. The constant is
a compile-time int, so asking a runtime older than
the capability is safe: it simply answers absent. A
refused read leaves whatever the last read gave (or
unknown) standing. Cold start creates nothing heavy:
one read, no receiver.

The pure model classifies the platform's answer:
true (LOCAL_NETWORK capability present — the
platform affirms a local-network-only network)
LOCAL_NETWORK, false NOT_LOCAL_NETWORK,
and null for a refused read, no active network or
missing capabilities UNKNOWN, never guessed at,
never alarmed on, and not LOCAL_NETWORK.

The honest shape matches steps 956–959, and the
difference from the warning steps is deliberate:
absence of this capability is the normal
internet-capable state of almost every network, and
it proves nothing wrong. Warning on absence here would cry
wolf on every plain home network. So absence is
silent in-world, and the in-world line speaks only
while the capability is present, as a positive note.
The pure model's noted predicate is named for that
(IsNoted, not IsWarning) so no later reader mistakes
it for an alarm.

The flat status line always names the state beside
network prioritize bandwidth:
`Network local network: local network`,
`not local network`, or `unknown`.

The in-world loop line speaks only while a
local-network-only network is present
(`— NETWORK LOCAL NETWORK`), after the
network-prioritize-bandwidth word. Not-local-network and
unknown say nothing — absence is ordinary, and
silence is the honest word for it.

Nothing is gated on the state: no login is refused
over a network without the capability, no fetch is
throttled by this word, the circuit is never torn
down, the shell never asks the platform to
reroute traffic on its own say-so, and it never
changes network settings. Reporting only, honestly:
claiming a response the shell does not make would be
worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1014, 12 checks (10713 total): the
doc, the reads' classification, an unread read
reading unknown and not local-network, noted
only while present, the flat word, the loop line
noting only a present local-network-only network, the
initial read at create after the
network-prioritize-bandwidth read and before the first render (with the
UNKNOWN-until-read pin), the resume re-read with no
receiver, both status lines carrying the state, the
pure model / no network-changing ask, absence never
reading as a fault, and each state on its own word.
The step-923 adjacency pin moved with the new read
(the network-local-network read now stands
between the network-prioritize-bandwidth read and
the first
render) and was updated, and section 1014 is chained
at the end of section 1013. Targeted compile of the
pure model + section 1014 ran 12/12 PASS. Whole
verify.sh remains owed from step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Network local network: not local network`
beside the network-prioritize-bandwidth word — the
expected word on a plain home network. On a
local-network-only network (for example a LAN
segment Horizon OS marks as such, as when reaching
a LAN OpenSim / local grid host), the word should follow
(`local network`, with the in-world loop line
gaining its NETWORK LOCAL NETWORK note), and
clear once the headset returns to an ordinary link.
Confirm Horizon OS exposes the capability at all —
unknown forever, or a word that never moves, is the
platform's answer.

## Landing

Remote 94af80e4b9e74e9e327dfeeb87d3cf226f9b3c2f,
tree 9eb1f13167d6028e29019536087a4b38e6ec2bb0
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 22f20cce. UNVERIFIED-ON-DEVICE.

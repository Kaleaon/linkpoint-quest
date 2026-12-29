# M6 step 957 — network Wi-Fi P2P state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–956 claimed the system contracts around the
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
temporarily-not-metered. Whether the platform says
the active network is a Wi-Fi peer-to-peer link was
still unclaimed: nothing read the active network's
capabilities for `NET_CAPABILITY_WIFI_P2P` (surveyed
by grep; no WIFI_P2P, WifiP2p or wifi-p2p anywhere in
the shell, tools or docs). The hidden
PARTIAL_CONNECTIVITY capability was passed over — it
is not in the public android-34 jar (javap lists no
such constant), so reading it would mean hard-coding
a hidden value. NOT_ROAMING was passed over again:
Quest has no cellular radio. The WIFI_P2P capability
marks a direct peer-to-peer Wi-Fi link rather than an
infrastructure access point, and the shell had no
word for it.
It is distinct from its neighbours: Wi-Fi state is
the radio itself; network temporarily-not-metered
(956) and network not-metered (955) are the metering
words; metered network (945) is the
`isActiveNetworkMetered` read; connectivity (923) is
whether a validated network exists at all; VPN (946)
and network not-VPN (954) are the tunnel words;
captive portal (947) is a sign-in page intercepting
traffic; network suspended (948) is traffic stalled
outright; network congested (949) is traffic delayed
by congestion; network restricted (950) is a network
not available for general use; network trusted (951)
is whether the platform vouches for the link; network
foreground (952) is foreground availability; network
internet (953) is internet access; data saver (931)
is restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkWifiP2pState.kt`, beside the
connectivity, data-saver, metered-network, VPN,
captive-portal, network-suspended, network-congested,
network-restricted, network-trusted, network-
foreground, network-internet, network-not-VPN,
network-not-metered, network-temporarily-not-metered
and Wi-Fi models whose answers it is not). The
activity reads `(getSystemService(CONNECTIVITY_SERVICE)
as? ConnectivityManager)` once at create (after the
network-temporarily-not-metered read, before the
first render) and re-reads it on resume beside the
network-temporarily-not-metered refresh. The read
asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasCapability(NET_CAPABILITY_WIFI_P2P)`. With no
active network, or no capabilities for it, there is
no link whose kind could be named — the connectivity
word already says offline — so those cases classify
unknown rather than letting a platform default speak
for a network that is not there. No receiver: the
only public broadcast in the family,
`CONNECTIVITY_ACTION`, is deprecated (confirmed in
the android-34 jar via javap, beside
`NetworkCapabilities.hasCapability(int)`,
`NET_CAPABILITY_WIFI_P2P` = 6 and
`ConnectivityManager.getNetworkCapabilities`) and is
not a Wi-Fi-P2P signal, so a peer link gained or lost
while resumed is seen at the next resume, like
network temporarily-not-metered (956). The step-923
default-network callback already fires on capability
changes and could carry this read later; this step
keeps the resume-only shape of its neighbours rather
than widening that callback's job unasked. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared beside `INTERNET`, so the manifest
is untouched and no permission is added; changing
network settings is never done, and no P2P group is
started or stopped. A refused read leaves whatever
the last read gave (or unknown) standing. Cold start
creates nothing heavy: one read, no receiver.

The pure model classifies the platform's answer: true
(WIFI_P2P capability present — the platform affirms a
peer-to-peer link) WIFI_P2P, false NOT_WIFI_P2P, and
null for a refused read, no active network or missing
capabilities UNKNOWN, never guessed at, never alarmed
on, and not WIFI_P2P.

The honest shape matches step 956's, and the
difference from the warning steps is deliberate:
absence of this capability is the normal state of
almost every network — an ordinary infrastructure
Wi-Fi link is not peer-to-peer — and it does not
prove anything wrong with the link. Warning on
absence here would cry wolf on every plain home
network. So absence is silent in-world, and the
in-world line speaks only while the capability is
present, as a positive note. The pure model's noted
predicate is named for that (IsNoted, not IsWarning)
so no later reader mistakes it for an alarm.

The flat status line always names the state beside
network temporarily not metered:
`Network wifi p2p: wifi p2p`, `not wifi p2p`, or
`unknown`.

The in-world loop line speaks only while a peer link
is present (`— NETWORK WIFI P2P`), after the
network-temporarily-not-metered word. Not-Wi-Fi-P2P
and unknown say nothing — absence is ordinary, and
silence is the honest word for it.

Nothing is gated on the state: no login is refused
over a peer link, no fetch is throttled by this word,
the circuit is never torn down, the shell never
starts or stops a P2P group on its own say-so, and it
never changes network settings. Reporting only,
honestly: claiming a response the shell does not make
would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1011, 12 checks (10677 total): the
doc, the reads' classification, an unread read reading
unknown and not Wi-Fi P2P, noted only while present,
the flat word, the loop line noting only a present
peer link, the initial read at create after the
network-temporarily-not-metered read and before the
first render (with the UNKNOWN-until-read pin), the
resume re-read with no receiver, both status lines
carrying the state, the pure model / no
network-changing ask, absence never reading as a
fault, and each state on its own word. The step-923
adjacency pin moved with the new read (the
network-Wi-Fi-P2P read now stands between the
network-temporarily-not-metered read and the first
render) and was updated, and section 1011 is chained
at the end of section 1010. Targeted compile of the
pure model + section 1011 ran 12/12 PASS. Whole
verify.sh remains owed from step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Network wifi p2p: not wifi p2p` beside the
network-temporarily-not-metered word — the expected
word on a plain home network, where the link is an
infrastructure access point. On a direct peer-to-peer
link (for example a phone hotspot presenting as P2P,
or a Wi-Fi Direct group), the word should follow
(`wifi p2p`, with the in-world loop line gaining its
NETWORK WIFI P2P note), and clear once the headset
returns to an ordinary link. Confirm Horizon OS
exposes the capability at all — unknown forever, or a
word that never moves, is the platform's answer.

## Landing

Remote b55d8a84d691bf7407c6afda1d2509030dfcae2b,
tree 481e9309082a4f56514770f92ead8d9d857d9396
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local e2a7e85b. UNVERIFIED-ON-DEVICE.

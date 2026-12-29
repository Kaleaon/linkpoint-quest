# M6 step 965 — network downstream-bandwidth state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–964 claimed the system contracts around the
session, through the transport words (VPN 946, ethernet
961, USB 962, Bluetooth 963, Wi-Fi Aware 964).
TRANSPORT_WIFI stays deliberately passed over: Wi-Fi
presence is the normal Quest state, so noting it
in-world would always speak. Beyond transports, the
active network's estimated first-hop downstream
bandwidth was still unclaimed: nothing read
`getLinkDownstreamBandwidthKbps` (surveyed by grep;
the downstream mentions in the shell were unrelated
prose). That estimate is the closest platform word for
why texture and mesh streaming crawl on a link that is
up, validated and on the right transport — the shell
had no word naming a thin pipe. It is distinct from
its neighbours: connectivity (923) is whether a
validated network exists; network congested (949) is
an observed condition, not an estimate; prioritize
bandwidth (959) is a capability word about how the
network treats traffic, not how wide it is; the
transport words name what the link rides, not its
width.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkDownstreamState.kt`). The
activity reads ConnectivityManager once at create
(after the network-Wi-Fi-Aware read, before the first
render) and re-reads on resume beside it:
`activeNetwork`, then `getNetworkCapabilities`, then
`linkDownstreamBandwidthKbps`. No active network or
no capabilities classify unknown — the connectivity
word already says offline. No receiver:
`CONNECTIVITY_ACTION` is deprecated and is not a
bandwidth signal, so an estimate that changes while
resumed is seen at the next resume, like network
Wi-Fi Aware (964). Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method is
confirmed via javap in android-34 beside
`NetworkCapabilities.hasTransport(int)`. A refused
read leaves the last state (or unknown) standing. One
read, no receiver, nothing heavy.

The pure model classifies against the shell's own low
line (`NETWORK_DOWNSTREAM_LOW_KBPS` = 5000 kbps of
estimated first-hop downstream bandwidth, not a
platform constant and not a promise about the grid
path): a positive estimate below it is LOW, at or
above it NOT_LOW, and null or any non-positive figure
is UNKNOWN — a non-positive estimate carries no usable
figure, so it is never read as low, never guessed at,
and never alarmed on.

The figure is a platform estimate of the first hop,
not a measured grid throughput, so it is never shown
as a speed. An adequate estimate is the ordinary
state and silent in-world. A plainly low estimate is
the warning: world streaming is likely to crawl over
it, so the predicate is named IsWarning and the
in-world line speaks only while low
(`— NETWORK LOW DOWNSTREAM`, after the
network-Wi-Fi-Aware word). The flat status always
names the state beside network Wi-Fi Aware:
`Network downstream: low downstream`, `downstream ok`,
or `unknown`.

Nothing is gated: no login refused, no fetch throttled,
no circuit torn down, no reroute asked for, no network
settings changed. Reporting only.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1019, 12 checks (10773 total): the doc,
classification at and below the low line, unread and
non-positive figures reading unknown and not low,
warning only while low, the flat word, the loop line,
the initial read at create after the
network-Wi-Fi-Aware read and before the first render
(with the UNKNOWN-until-read pin), the resume re-read
with no receiver, both status lines, the pure model /
no network-changing ask, adequate never reading as a
fault, and each state on its own word. The step-923
adjacency pin moved with the new read (steps 925-965)
and section 1019 is chained at the end of section 1018.
Targeted compile of the pure model + section 1019 ran
12/12 PASS; the activity read shape was compile-checked
against android.jar. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network downstream: downstream ok` beside the
network-Wi-Fi-Aware word — expected on a healthy Wi-Fi
link. On a Quest whose active network reports a thin
downstream estimate the word should follow
(`low downstream`, with the in-world NETWORK LOW
DOWNSTREAM warning) and clear back on a wider link.
Confirm Horizon OS reports a usable estimate at all —
unknown forever, or a word that never moves, is the
platform's answer.

## Landing

Landed remote 8c04d9b2d1c7c2ddf7a3aed2f20f52d60f8b33b1
(tree d975310a, verified local=remote), patch 200,
head re-read. UNVERIFIED-ON-DEVICE.

# M6 step 966 — network upstream-bandwidth state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 965 claimed the active network's estimated first-hop
downstream bandwidth. Its upstream sibling was still
unread: nothing called `getLinkUpstreamBandwidthKbps`
(surveyed by grep across app, tools and docs; no hits).
Downstream names why the world streams in slowly;
upstream names why the wearer reaches the grid slowly —
voice, pose/LookAt egress, chat and uploads all ride the
thin direction of an asymmetric link, and a healthy
downstream word beside a starved upstream is exactly the
half-picture that misleads. It is distinct from its
neighbours: downstream (965) is the other direction;
network congested (949) is an observed condition, not an
estimate; prioritize bandwidth (959) is a capability word
about how the network treats traffic, not how wide the
outbound pipe is.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkUpstreamState.kt`). The activity
reads ConnectivityManager once at create (after the
network-downstream read, before the first render) and
re-reads on resume beside it: `activeNetwork`, then
`getNetworkCapabilities`, then
`linkUpstreamBandwidthKbps`. No active network or no
capabilities classify unknown — the connectivity word
already says offline. No receiver: `CONNECTIVITY_ACTION`
is deprecated and is not a bandwidth signal, so an
estimate that changes while resumed is seen at the next
resume, like network downstream (965). Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method is
confirmed via javap in android-34 beside
`getLinkDownstreamBandwidthKbps`. A refused read leaves
the last state (or unknown) standing. One read, no
receiver, nothing heavy.

The pure model classifies against the shell's own low
line (`NETWORK_UPSTREAM_LOW_KBPS` = 1000 kbps of
estimated first-hop upstream bandwidth, not a platform
constant and not a promise about the grid path; lower
than the downstream line because what the wearer sends
is far thinner than what the world sends back): a
positive estimate below it is LOW, at or above it
NOT_LOW, and null or any non-positive figure is UNKNOWN
— a non-positive estimate carries no usable figure, so
it is never read as low, never guessed at, and never
alarmed on.

The figure is a platform estimate of the first hop, not
a measured grid throughput, so it is never shown as a
speed. An adequate estimate is the ordinary state and
silent in-world. A plainly low estimate is the warning:
voice and pose egress are likely to stutter over it, so
the predicate is named IsWarning and the in-world line
speaks only while low (`— NETWORK LOW UPSTREAM`, after
the network-downstream word). The flat status always
names the state beside network downstream:
`Network upstream: low upstream`, `upstream ok`, or
`unknown`.

Nothing is gated: no login refused, no send throttled,
no voice muted, no circuit torn down, no reroute asked
for, no network settings changed. Reporting only.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1020, 12 checks (10785 total): the doc,
classification at and below the low line, unread and
non-positive figures reading unknown and not low,
warning only while low, the flat word, the loop line,
the initial read at create after the network-downstream
read and before the first render (with the
UNKNOWN-until-read pin), the resume re-read with no
receiver, both status lines, the pure model / no
network-changing ask, adequate never reading as a fault,
and each state on its own word. The step-923 adjacency
pin moved with the new read (steps 925-966) and section
1020 is chained at the end of section 1019. Targeted
compile of the pure model + section 1020 ran 12/12 PASS;
the activity read shape was compile-checked against
android.jar. Whole verify.sh remains owed from step 931
(box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network upstream: upstream ok` beside the
network-downstream word — expected on a healthy Wi-Fi
link. On a Quest whose active network reports a thin
upstream estimate the word should follow (`low
upstream`, with the in-world NETWORK LOW UPSTREAM
warning) and clear back on a wider link. Confirm Horizon
OS reports a usable estimate at all — unknown forever,
or a word that never moves, is the platform's answer.

## Landing

Landed remote daf66a519dc8e69fb2e6d4d8073bac7d084e7769 (local fd999994), tree 281ce193 verified local=remote, gate OK, patch 200. UNVERIFIED-ON-DEVICE.

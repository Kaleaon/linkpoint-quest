# M6 step 968 — network MTU state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 965–967 claimed the active network's estimated
first-hop bandwidths and radio signal strength. The
link's MTU was still unread: nothing called
`getLinkProperties` or `getMtu` (surveyed by grep across
app, tools and docs; no hits). A tunnelled or
misconfigured link can report a small MTU while signal
and estimates look fine, and the grid's UDP circuit then
fragments or drops the larger packets; a low MTU names
that directly. Distinct from downstream / upstream
(965/966, estimates), signal (967, radio) and network
congested (949, an observed condition).

## Decision

Surface, never gate (pure half in
`quest/network/NetworkMtuState.kt`). The activity reads
ConnectivityManager once at create (after the
network-signal read, before the first render) and
re-reads on resume beside it: `activeNetwork`, then
`getLinkProperties`, then `mtu`. No active network or no
link properties classify unknown. No receiver. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared, so the manifest is untouched. The
methods are confirmed via javap in android-34. A refused
read leaves the last state (or unknown) standing.

The pure model classifies against the shell's own low
line (`NETWORK_MTU_LOW_BYTES` = 1280, not a platform
constant): a plausible MTU below it is LOW, at or above
it NOT_LOW, and null, zero (the platform's unknown), any
figure below 576 and any figure above 9000 are UNKNOWN —
never read as low, never alarmed on.

The figure is never shown as a number. An ordinary MTU
is silent in-world. A plainly low MTU warns
(`— NETWORK LOW MTU`, after the network-signal word),
predicate IsWarning. The flat status always names the
state beside network signal: `Network mtu: low mtu`,
`mtu ok`, or `unknown`.

Nothing is gated: no login refused, no packet size
changed, no reroute asked for, no network settings
changed. Reporting only. Shell-owned, no SEAM
divergence, no wire change.

## Verification

Harness section 1022, 12 checks (10809 total): the doc,
classification at and below the low line, unread / zero /
implausible figures reading unknown and not low, warning
only while low, the flat word, the loop line, the
initial read at create after the network-signal read and
before the first render, the resume re-read with no
receiver, both status lines, the pure model / no
network-changing ask, ordinary never reading as a fault,
and each state on its own word. The step-923 adjacency
pin moved with the new read (steps 925-968) and section
1022 is chained at the end of section 1021. Targeted
compile of the pure model + section 1022 ran 12/12 PASS;
the activity read shape was compile-checked against
android.jar. Whole verify.sh remains owed from step 931
(box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network mtu: mtu ok` beside the network-signal word —
expected on ordinary Wi-Fi (1500). Behind a tunnel that
shrinks the link MTU below 1280 the word should follow
(`low mtu`, with the in-world NETWORK LOW MTU warning).
Confirm Horizon OS reports a usable figure at all —
unknown forever is the platform's answer.

## Landing

Landed remote 97d46b055fc665be20e2c32bcdfcb911e6f62645 (local b3b5fc91), tree 18776c55 verified local=remote, gate OK, patch 200. UNVERIFIED-ON-DEVICE.

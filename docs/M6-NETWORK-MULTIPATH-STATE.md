# M6 step 983 — network multipath state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 982 read whether a default proxy is configured.
Surveying on from there, the active network's
multipath preference was still unread: nothing read
`getMultipathPreference` (surveyed case-insensitively
by grep across app, tools and docs). It matters
beside the default-proxy word: the preference says
whether the platform would use another network for
handover, reliability, or performance, which
explains behaviour a single-network reading would
not show.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkMultipathState.kt`). The
activity reads ConnectivityManager once at create
(after the default-proxy read, before the first
render) and re-reads on resume beside it:
`activeNetwork?.let { cm.getMultipathPreference(it) }`.
`getMultipathPreference` arrived in API 26
(confirmed in android-34's `api-versions.xml`,
`since="26"`), below minSdk 29, so no guard is
needed and no callback or receiver is registered.
No connectivity service, no active network, or a
refused read classifies unknown — never none, since
there is nothing to ask about. Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method
and its constants are confirmed via javap in
android-34 (`int getMultipathPreference(Network)`;
HANDOVER 1, RELIABILITY 2, PERFORMANCE 4). A
refused read leaves the last state (or unknown)
standing.

The pure model classifies the bitmask whole: zero
is NONE, each known combination keeps every bit
(handover+reliability and so on), and any bit
outside the known three — or a negative value —
is UNKNOWN, never guessed at.

No state earns an in-world note: every preference
is an ordinary platform policy, and unknown must
not guess. The flat status always names the state
beside network default proxy: `Network multipath:
none`, `handover`, `reliability`, `performance`,
a `+`-joined combination, or `unknown`.

Nothing is gated: no login refused, no network
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1037, 12 checks (10989 total): the
doc, classification none / each single bit /
combinations, unread and unknown-bits reading
unknown and not none, no state noted, the flat
word, the loop line, the initial read at create
after the default-proxy read and before the first
render, the resume re-read with no receiver, both
status lines, the pure model / platform read, all
states silent in-world, and each state on its own
flat word. The step-923 adjacency pin moved with
the new read (steps 925-983) and section 1037 is
chained at the end of section 1036. Targeted
compile of the pure model + section 1037 ran
12/12 PASS; the activity read shape was
compile-checked against android.jar. Whole
verify.sh remains owed from step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network multipath: none` (or the platform's
preference) beside the default-proxy word, silent
in-world. On a network where the platform prefers
multipath use the word should follow to the
matching combination, still silent. Confirm Horizon
OS reports it at all — unknown forever is the
platform's answer.

## Landing

Landed remote 90f5218cbcad71eba6961cdb967b4186dc5651f6
(tree 0e21917a verified local=remote).

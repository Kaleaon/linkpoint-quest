# M6 step 980 — network bound-network state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 979 read whether the default network is active.
Surveying on from there, whether this process is
bound to a specific network was still unread: nothing
read `boundNetworkForProcess` (surveyed
case-insensitively by grep across app, tools and docs
— property-style reads hide from getX patterns). It
matters beside the default-active word — a process
bound to one network rides that link even when the
default changes, while unbound is the ordinary default
every unbound process lives in, so it explains which
link a login is actually riding.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkBoundNetworkState.kt`). The
activity reads ConnectivityManager once at create
(after the default-active read, before the first
render) and re-reads on resume beside it:
`boundNetworkForProcess != null`. Only presence is
kept — never the Network object or its handle. The
method arrived in API 23 (confirmed in android-34's
`api-versions.xml`, `since="23"`), below the shell's
minSdk 29, so no guard is needed. The platform's own
null Network means unbound and classifies UNBOUND;
no connectivity service or a refused read classifies
unknown. No receiver or listener. Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method is
confirmed via javap in android-34 (`Network
getBoundNetworkForProcess()`). A refused read leaves
the last state (or unknown) standing.

The pure model classifies presence alone: true is
BOUND, false UNBOUND, and null UNKNOWN — never read
as unbound, never alarmed on.

Neither state earns an in-world note: bound is
ordinary when an app or the platform binds the
process and unbound is the ordinary default — neither
is distinctive, neither is a fault on its own, so
predicate IsNoted is never true and the loop line is
always empty. The flat status always names the state
beside network default active: `Network bound:
bound`, `unbound`, or `unknown`.

Nothing is gated: no login refused, the process is
never bound or unbound by the shell, no network
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1034, 12 checks (10953 total): the
doc, classification bound / unbound, unread reading
unknown and not unbound, noted never (both states
ordinary), the flat word, the loop line always empty,
the initial read at create after the default-active
read and before the first render, the resume re-read
with no receiver, both status lines, the pure model /
platform read, unbound never reading as a fault, and
each state on its own flat word. The step-923
adjacency pin moved with the new read (steps 925-980)
and section 1034 is chained at the end of section
1033. Targeted compile of the pure model + section
1034 ran 12/12 PASS; the activity read shape was
compile-checked against android.jar. Whole verify.sh
remains owed from step 931 (box memory pressure) — do
not claim it.

## First Quest run

At the login form the flat status reads
`Network bound: unbound` beside the default-active
word — the ordinary default on an unbound process.
If the platform binds the process to a network the
word should follow to `bound`, still silent in-world.
Confirm Horizon OS reports it at all — unknown
forever is the platform's answer.

## Landing

Landed remote 824dda53a31ad9fa1a3138328e2821643921037e
(tree d5841691 verified local=remote).

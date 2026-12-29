# M6 step 990 — network info state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 989 read the watchlist config hash presence,
naming the remaining ConnectivityManager getters
as the next survey. `getNetworkInfo(Network)` is
unclaimed (surveyed case-insensitively by grep
across app, tools and docs — no hits). It is its
own surface: whether the platform still carries a
legacy `NetworkInfo` for the active network,
beside the active-info and all-info legacy words
steps 987-988 read.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkInfoState.kt`). The
activity reads ConnectivityManager once at create
(after the watchlist read, before the first
render) and re-reads on resume beside it:
`cm.activeNetwork?.let { cm.getNetworkInfo(it) != null }`.
Presence only — the info is reduced to non-null
at the read site and the object itself is never
read, kept or logged. The getter exists since
API 21 and is deprecated since API 29 (confirmed
in android-34's `api-versions.xml`,
`since="21" deprecated="29"`), at minSdk 29, so
no guard; the read site suppresses the
deprecation like the active-info read, and no
callback or receiver is registered. A null info
from the platform classifies ABSENT; no active
network to ask about, no connectivity service or
a refused read classifies UNKNOWN — never absent.
Reading rides the `ACCESS_NETWORK_STATE`
permission step 923 already declared, so the
manifest is untouched. The method is confirmed
via javap in android-34
(`NetworkInfo getNetworkInfo(Network)`). A
refused read leaves the last state (or unknown)
standing.

The pure model classifies presence whole: true
is PRESENT, false is ABSENT, null is UNKNOWN.

No state earns an in-world note: present and
absent are both ordinary platform answers for a
legacy surface. Flat word only, like the
watchlist word. The flat status always names
the state beside watchlist:
`Network info: present`, `absent`, or `unknown`.

Nothing is gated: no login refused, no network
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1044, 12 checks (11073 total): the
doc, classification of present / absent, unread
reading unknown (never absent), no state noted,
the flat word, the loop line always empty, the
initial read at create after the watchlist
read and before the first render, the resume
re-read with no receiver, both status lines, the
pure model / platform read, the noted set, and
each state on its own flat word. The step-923
adjacency pin moved with the new read (steps
925-990) and section 1044 is chained at the end of
section 1043. Targeted compile of the pure model
+ section 1044 ran 12/12 PASS; the activity read
shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box
memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network info: present` (or the platform's
answer) beside the watchlist word, silent
in-world either way. Confirm Horizon OS reports
it at all — unknown forever is the platform's
answer.

## Landing

Landed remote ac49d562cf9d2daa4406a8cdc4946339392e7c1c
(tree fe1c245d verified local=remote).

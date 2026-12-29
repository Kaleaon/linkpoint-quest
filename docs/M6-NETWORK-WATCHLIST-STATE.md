# M6 step 989 — network watchlist state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 988 read the legacy all-networks info count,
naming the remaining ConnectivityManager getters
as the next survey. `getNetworkWatchlistConfigHash`
is unclaimed (surveyed case-insensitively by grep
across app, tools and docs — no hits). It is its
own surface: whether the platform carries a
network-watchlist configuration at all, beside
the connection-shape words the earlier steps read.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkWatchlistState.kt`). The
activity reads ConnectivityManager once at create
(after the all-info read, before the first
render) and re-reads on resume beside it:
`cm.getNetworkWatchlistConfigHash() != null`.
Presence only — the hash is reduced to non-null
at the read site and its bytes are never read,
kept, compared or logged. The getter exists
since API 28 (confirmed in android-34's
`api-versions.xml`, `since="28"`), below minSdk
29, so no guard and no callback or receiver is
registered. A null hash from the platform
classifies ABSENT; no connectivity service or a
refused read classifies UNKNOWN — never absent.
Reading rides the `ACCESS_NETWORK_STATE`
permission step 923 already declared, so the
manifest is untouched. The method is confirmed
via javap in android-34
(`byte[] getNetworkWatchlistConfigHash()`). A
refused read leaves the last state (or unknown)
standing.

The pure model classifies presence whole: true
is PRESENT, false is ABSENT, null is UNKNOWN.

No state earns an in-world note: present is an
ordinary platform watchlist config and absent is
an ordinary no-watchlist setup. Flat word only,
like the all-info word. The flat status always
names the state beside all info:
`Network watchlist: present`, `absent`, or
`unknown`.

Nothing is gated: no login refused, no network
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1043, 12 checks (11061 total): the
doc, classification of present / absent, unread
reading unknown (never absent), no state noted,
the flat word, the loop line always empty, the
initial read at create after the all-info
read and before the first render, the resume
re-read with no receiver, both status lines, the
pure model / platform read, the noted set, and
each state on its own flat word. The step-923
adjacency pin moved with the new read (steps
925-989) and section 1043 is chained at the end of
section 1042. Targeted compile of the pure model
+ section 1043 ran 12/12 PASS; the activity read
shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box
memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network watchlist: present` (or the platform's
answer) beside the all-info word, silent
in-world either way. Confirm Horizon OS reports
it at all — unknown forever is the platform's
answer.

## Landing

Landed remote 0975ef4783109dd5d42ce6076d54b2bc5de2b57c
(tree f91f8670 verified local=remote).

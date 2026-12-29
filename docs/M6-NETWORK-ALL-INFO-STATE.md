# M6 step 988 — network all-info state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 987 read the active network's info presence,
naming the remaining ConnectivityManager getters
as the next survey. `getAllNetworkInfo` is
unclaimed (surveyed case-insensitively by grep
across app, tools and docs — no hits). It is its
own legacy surface beside step 981's modern
all-networks count (`getAllNetworks`): the
platform may answer the legacy NetworkInfo list
and the modern Network list differently, and
this word records only what the legacy list
says, without warning twice.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkAllInfoState.kt`). The
activity reads ConnectivityManager once at create
(after the active-info read, before the first
render) and re-reads on resume beside it:
`cm.allNetworkInfo?.size`. Count only — the array
is reduced to its size at the read site and no
NetworkInfo entry itself (type, subtype, names,
reason, extra info) is ever read or kept. The
getter is deprecated since API 23 (confirmed in
android-34's `api-versions.xml`,
`deprecated="23"`) but still present and answers a
one-shot read, like step 987's getter; the read
site suppresses the deprecation and no callback or
receiver is registered. A null array from the
platform, no connectivity service, or a refused
read classifies UNKNOWN — never zero/none.
Reading rides the `ACCESS_NETWORK_STATE`
permission step 923 already declared, so the
manifest is untouched. The method is confirmed
via javap in android-34
(`NetworkInfo[] getAllNetworkInfo()`). A refused
read leaves the last state (or unknown) standing.

The pure model classifies the count whole: one or
more is SOME, zero is NONE, null or negative is
UNKNOWN.

No state earns an in-world note: some is
ordinary, and none is already warned in-world by
step 981's no-network word while the other
network words cover transitions. Flat word only,
like the active-info word. The flat status always
names the state beside active info:
`Network all info: some`, `none`, or `unknown`.

Nothing is gated: no login refused, no network
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1042, 12 checks (11049 total): the
doc, classification of some / none, unread
reading unknown (never none), no state noted,
the flat word, the loop line always empty, the
initial read at create after the active-info
read and before the first render, the resume
re-read with no receiver, both status lines, the
pure model / platform read, the noted set, and
each state on its own flat word. The step-923
adjacency pin moved with the new read (steps
925-988) and section 1042 is chained at the end of
section 1041. Targeted compile of the pure model
+ section 1042 ran 12/12 PASS; the activity read
shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box
memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network all info: some` (or the platform's
answer) beside the active-info word, silent
in-world either way. Confirm Horizon OS reports
it at all — unknown forever is the platform's
answer.

## Landing

Landed remote fd92a7c699efb8f2700613500a13b5205a0d7487
(tree 215e3914 verified local=remote).

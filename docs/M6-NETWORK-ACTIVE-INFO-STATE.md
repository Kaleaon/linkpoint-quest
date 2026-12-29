# M6 step 987 — network active-info state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 986 read the legacy background-data setting,
naming `getProcessDefaultNetwork` and
`getActiveNetworkInfo` as the next candidates.
Surveying them: `getProcessDefaultNetwork` is a
deprecated alias of step 980's bound network, so
reading it would duplicate that word.
`getActiveNetworkInfo` is its own surface and
nothing read it (surveyed case-insensitively by
grep across app, tools and docs — named only in
step 984's doc).

## Decision

Surface, never gate (pure half in
`quest/network/NetworkActiveInfoState.kt`). The
activity reads ConnectivityManager once at create
(after the background-data read, before the first
render) and re-reads on resume beside it:
`cm.activeNetworkInfo != null`. Presence only —
the NetworkInfo object itself (type, subtype,
names, reason, extra info) is never read. The
getter is deprecated since API 29 (confirmed in
android-34's `api-versions.xml`,
`deprecated="29"`) but still present and answers a
one-shot read, like step 986's setting; the read
site suppresses the deprecation and no callback or
receiver is registered. A null NetworkInfo from
the platform classifies ABSENT; no connectivity
service or a refused read classifies UNKNOWN —
never absent. Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method
is confirmed via javap in android-34
(`NetworkInfo getActiveNetworkInfo()`). A refused
read leaves the last state (or unknown) standing.

The pure model classifies presence whole: true is
PRESENT, false is ABSENT, null is UNKNOWN.

Neither state earns an in-world note: present is
ordinary, and absent can be ordinary during
network transitions while the other network words
already warn. Flat word only, like the
bound-network word. The flat status always names
the state beside background data:
`Network active info: present`, `absent`, or
`unknown`.

Nothing is gated: no login refused, no network
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1041, 12 checks (11037 total): the
doc, classification of present / absent, unread
reading unknown (never absent), no state noted,
the flat word, the loop line always empty, the
initial read at create after the background-data
read and before the first render, the resume
re-read with no receiver, both status lines, the
pure model / platform read, the noted set, and
each state on its own flat word. The step-923
adjacency pin moved with the new read (steps
925-987) and section 1041 is chained at the end of
section 1040. Targeted compile of the pure model
+ section 1041 ran 12/12 PASS; the activity read
shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box
memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network active info: present` (or the platform's
answer) beside the background-data word, silent
in-world either way. Confirm Horizon OS reports
it at all — unknown forever is the platform's
answer.

## Landing

Landed remote 2fdc25ad92fb4708e19092377578a5626bce098e
(tree ccd37db5 verified local=remote).

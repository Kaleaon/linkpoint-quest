# M6 step 991 — network type-valid state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 990 read the per-network info presence,
naming the remaining ConnectivityManager getters
as the next survey. Of those, `getLinkProperties`
and `getNetworkCapabilities` already feed earlier
words, `getProcessDefaultNetwork` was surveyed at
step 987 as a duplicate of the bound-network word,
and `getConnectionOwnerUid` needs socket
addresses to interrogate — not a surface this
shell should invent inputs for. `isNetworkTypeValid`
is unclaimed (surveyed case-insensitively by grep
across app, tools and docs — no hits). It is its
own surface: whether the platform still calls the
Wi-Fi network type valid, beside the legacy
network-info word step 990 read.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkTypeValidState.kt`). The
activity reads once at create (after the
network-info read, before the first render) and
re-reads on resume beside it:
`ConnectivityManager.isNetworkTypeValid(
ConnectivityManager.TYPE_WIFI)` — Wi-Fi is the
type a Quest actually joins on. The getter is
deprecated since API 23 and `TYPE_WIFI` since
API 28 (confirmed in android-34's
`api-versions.xml`), both below minSdk 29, so no
guard; the read site suppresses the deprecation
like the network-info read, and no callback or
receiver is registered. A false from the platform
classifies INVALID; a refused read classifies
UNKNOWN — never invalid. Reading rides the
`ACCESS_NETWORK_STATE` permission step 923
already declared, so the manifest is untouched.
The method is confirmed via javap in android-34
(`boolean isNetworkTypeValid(int)`). A refused
read leaves the last state (or unknown) standing.

The pure model classifies the answer whole: true
is VALID, false is INVALID, null is UNKNOWN.

No state earns an in-world note: valid and
invalid are both ordinary platform answers for a
legacy surface. Flat word only, like the
network-info word. The flat status always names
the state beside network info:
`Network type valid: valid`, `invalid`, or
`unknown`.

Nothing is gated: no login refused, no network
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1045, 12 checks (11085 total): the
doc, classification of valid / invalid, unread
reading unknown (never invalid), no state noted,
the flat word, the loop line always empty, the
initial read at create after the network-info
read and before the first render, the resume
re-read with no receiver, both status lines, the
pure model / platform read, the noted set, and
each state on its own flat word. The step-923
adjacency pin moved with the new read (steps
925-991) and section 1045 is chained at the end of
section 1044. Targeted compile of the pure model
+ section 1045 ran 12/12 PASS; the activity read
shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box
memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network type valid: valid` (or the platform's
answer) beside the network-info word, silent
in-world either way. Confirm Horizon OS reports
it at all — unknown forever is the platform's
answer.

## Landing

Landed remote fa74d2d21e16f5b09b35d2317e69ec841597ce3d
(tree 5357ea21 verified local=remote).

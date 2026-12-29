# M6 step 972 — network default-route state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 971 claimed the HTTP proxy off `LinkProperties`.
Whether the link carries a default route was still
unread: nothing called `getRoutes` (surveyed by grep
across app, tools and docs; no hits). It matters beside
steps 969–971 — a link with DNS, no proxy and an
internet capability but no default route cannot send
login or caps traffic off the local network at all, so
every other word can look fine while nothing connects.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkDefaultRouteState.kt`). The
activity reads ConnectivityManager once at create (after
the HTTP-proxy read, before the first render) and
re-reads on resume beside it: `activeNetwork`, then
`getLinkProperties`, then
`routes.any { it.isDefaultRoute }`. Only the presence
boolean is kept — no route's destination, gateway or
interface is deliberately ever read, shown or logged.
No active network or no link properties classify
unknown. No receiver. Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The methods are
confirmed via javap in android-34. A refused read leaves
the last state (or unknown) standing.

The pure model classifies the boolean alone: true is
PRESENT, false ABSENT, and null UNKNOWN — never read as
absent, never alarmed on.

Absent warns in-world (`— NETWORK NO DEFAULT ROUTE`,
after the HTTP-proxy word), predicate IsWarning.
Present is ordinary and silent. The flat status always
names the state beside network http proxy:
`Network default route: default route present`,
`no default route`, or `unknown`.

Nothing is gated: no login refused, no routes changed.
Reporting only. Shell-owned, no SEAM divergence, no
wire change.

## Verification

Harness section 1026, 12 checks (10857 total): the doc,
classification true / false, unread reading unknown and
not absent, warning only while absent, the flat word,
the loop line, the initial read at create after the
HTTP-proxy read and before the first render, the resume
re-read with no receiver, both status lines, the pure
model / presence-only read (destination and gateway
never read), present never reading as a fault, and each
state on its own word. The step-923 adjacency pin moved
with the new read (steps 925-972) and section 1026 is
chained at the end of section 1025. Targeted compile of
the pure model + section 1026 ran 12/12 PASS; the
activity read shape was compile-checked against
android.jar. Whole verify.sh remains owed from step 931
(box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network default route: default route present` beside
the HTTP-proxy word — ordinary on home Wi-Fi. On a
link with no default route (a local-only network), the
word should follow to absent with the in-world NETWORK
NO DEFAULT ROUTE warning. Confirm Horizon OS reports
it at all — unknown forever is the platform's answer.

## Landing

Landed remote cdebba1bcdb9157f15f5c0651675e729b2dcbdbb
(tree 798063e7 verified local=remote).

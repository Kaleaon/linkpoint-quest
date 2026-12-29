# M6 step 979 — network default-active state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 968–978 read `LinkProperties` field by field (MTU,
DNS, private DNS, HTTP proxy, default route, link
addresses, NAT64 prefix, DHCP server, interface name,
domains, wake-on-LAN). Surveying beyond LinkProperties,
whether the default network itself is active was still
unread: nothing read `isDefaultNetworkActive` (surveyed
case-insensitively by grep across app, tools and docs —
property-style reads hide from getX patterns). It
matters beside the wake-on-LAN word — a default network
that exists but is not active explains a login that
stalls despite a present link, while active is the
ordinary case on a working Wi-Fi link, so it explains
how the link a login is riding is behaving right now.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkDefaultActiveState.kt`). The
activity reads ConnectivityManager once at create
(after the wake-on-LAN read, before the first render)
and re-reads on resume beside it:
`isDefaultNetworkActive`. Only the boolean is kept.
The method arrived in API 21 (confirmed in
android-34's `api-versions.xml`, `since="21"`), below
the shell's minSdk 29, so no guard is needed. No
connectivity service likewise classifies unknown. No
receiver or listener. Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method is
confirmed via javap in android-34 (`boolean
isDefaultNetworkActive()`). A refused read leaves the
last state (or unknown) standing.

The pure model classifies the boolean alone: true
is ACTIVE, false INACTIVE, and null UNKNOWN — never
read as inactive, never alarmed on.

Neither state earns an in-world note: active is an
ordinary working link and inactive can be ordinary
platform power management — neither is distinctive,
neither is a fault on its own, so predicate IsNoted
is never true and the loop line is always empty. The
flat status always names the state beside network
wake on lan: `Network default active: default
active`, `default inactive`, or `unknown`.

Nothing is gated: no login refused, no network
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1033, 12 checks (10941 total): the
doc, classification active / inactive, unread
reading unknown and not inactive, noted never
(both states ordinary), the flat word, the loop
line always empty, the initial read at create after
the wake-on-LAN read and before the first render,
the resume re-read with no receiver, both status
lines, the pure model / platform read, inactive
never reading as a fault, and each state on its
own flat word. The step-923 adjacency pin moved
with the new read (steps 925-979) and section 1033
is chained at the end of section 1032. Targeted
compile of the pure model + section 1033 ran 12/12
PASS; the activity read shape was compile-checked
against android.jar. Whole verify.sh remains owed
from step 931 (box memory pressure) — do not claim
it.

## First Quest run

At the login form the flat status reads
`Network default active: default active` beside the
wake-on-LAN word — ordinary on a Wi-Fi link. If the
platform reports the default network inactive the
word should follow to `default inactive`, still
silent in-world. Confirm Horizon OS reports it at
all — unknown forever is the platform's answer.

## Landing

Landed remote 8428fe920d85cd7a2217d39aee213b3090d8b81e
(tree 6e15567e verified local=remote).

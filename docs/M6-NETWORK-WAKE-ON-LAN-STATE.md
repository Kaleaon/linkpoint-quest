# M6 step 978 — network wake-on-LAN state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 968–977 read `LinkProperties` field by field (MTU,
DNS, private DNS, HTTP proxy, default route, link
addresses, NAT64 prefix, DHCP server, interface name,
domains). Whether the link supports wake-on-LAN was
still unread: nothing read `isWakeOnLanSupported`
(surveyed case-insensitively by grep across app, tools
and docs — property-style reads hide from getX
patterns). It matters beside the domains word — a link
that can wake the headset for network traffic explains
a device that stirs for packets while the wearer
thought it asleep, while unsupported is the ordinary
case on most Wi-Fi links, so it explains how the link
a login is riding behaves while idle.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkWakeOnLanState.kt`). The
activity reads ConnectivityManager once at create
(after the domains read, before the first render)
and re-reads on resume beside it: `activeNetwork`,
then `getLinkProperties`, then
`isWakeOnLanSupported`. Only the boolean is kept.
The method arrived in API 30 (confirmed in
android-34's `api-versions.xml`, `since="30"`) and
the shell's minSdk is 29, so the read is guarded by
`SDK_INT >= 30`; a pre-30 runtime classifies
unknown, never unsupported. No active network or no
link properties likewise classify unknown. No
receiver. Reading rides the `ACCESS_NETWORK_STATE`
permission step 923 already declared, so the
manifest is untouched. The method is confirmed via
javap in android-34 (`boolean
isWakeOnLanSupported()`). A refused read leaves the
last state (or unknown) standing.

The pure model classifies the boolean alone: true
is SUPPORTED, false UNSUPPORTED, and null UNKNOWN —
never read as unsupported, never alarmed on.

Neither state earns an in-world note: supported is
an ordinary capable link and unsupported is
ordinary none — neither is distinctive, neither is
a fault, so predicate IsNoted is never true and
the loop line is always empty. The flat status
always names the state beside network domains:
`Network wake on lan: wake supported`,
`wake unsupported`, or `unknown`.

Nothing is gated: no login refused, no wake
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1032, 12 checks (10929 total): the
doc, classification supported / unsupported, unread
reading unknown and not unsupported, noted never
(both states ordinary), the flat word, the loop
line always empty, the initial read at create after
the domains read and before the first render, the
resume re-read with no receiver, both status lines,
the pure model / API-30 guard on the read,
unsupported never reading as a fault, and each
state on its own flat word. The step-923 adjacency
pin moved with the new read (steps 925-978) and
section 1032 is chained at the end of section 1031.
Targeted compile of the pure model + section 1032
ran 12/12 PASS; the activity read shape was
compile-checked against android.jar. Whole
verify.sh remains owed from step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network wake on lan: wake unsupported` beside the
domains word — ordinary on a Wi-Fi link. On a link
that reports wake support the word should follow
to `wake supported`, still silent in-world.
Confirm Horizon OS reports it at all — unknown
forever is the platform's answer.

## Landing

Landed remote b4662e14ae2cf000dd1c924b651bd7ab1ca1c3e4
(tree 1c8b2664 verified local=remote).

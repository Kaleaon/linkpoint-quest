# M6 step 976 — network interface name state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 968–975 read `LinkProperties` field by field (MTU,
DNS, private DNS, HTTP proxy, default route, link
addresses, NAT64 prefix, DHCP server). Whether the link
names its interface was still unread: nothing read
`interfaceName` (surveyed case-insensitively by grep
across app, tools and docs — property-style reads hide
from getX patterns). It matters beside the DHCP server
word — a named interface says the link is bound to a
real device interface, while its absence points at a
virtual link (VPN, tether or emulator style), so it
explains what kind of link a login is riding when it
behaves oddly.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkInterfaceNameState.kt`). The
activity reads ConnectivityManager once at create
(after the DHCP server read, before the first render)
and re-reads on resume beside it: `activeNetwork`, then
`getLinkProperties`, then `interfaceName != null`.
Only presence is kept — the interface name itself is
deliberately never read, stored, shown or logged.
Presence is non-null alone, as in the prior steps: a
blank name, if the platform ever reported one, still
counts present, since second-guessing the string would
mean reading it. No active network or no link
properties classify unknown. No receiver. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared, so the manifest is untouched. The
method is confirmed via javap in android-34
(`String getInterfaceName()`, nullable). A refused read
leaves the last state (or unknown) standing.

The pure model classifies presence alone: true is
PRESENT, false ABSENT, and null UNKNOWN — never read
as absent, never alarmed on.

Neither state earns an in-world note: present is the
ordinary device-interface default and absent is
ordinary for a virtual link — neither is distinctive,
neither is a fault, so predicate IsNoted is never true
and the loop line is always empty. The flat status
always names the state beside network dhcp server:
`Network interface: interface present`, `no interface`,
or `unknown`.

Nothing is gated: no login refused, no interface
changed. Reporting only. Shell-owned, no SEAM
divergence, no wire change.

## Verification

Harness section 1030, 12 checks (10905 total): the doc,
classification present / absent, unread reading unknown
and not absent, noted never (both states ordinary), the
flat word, the loop line always empty, the initial read
at create after the DHCP server read and before the
first render, the resume re-read with no receiver, both
status lines, the pure model / presence-only read (the
name itself never read), absent never reading as a
fault, and each state on its own flat word. The step-923
adjacency pin moved with the new read (steps 925-976)
and section 1030 is chained at the end of section 1029.
Targeted compile of the pure model + section 1030 ran
12/12 PASS; the activity read shape was compile-checked
against android.jar. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network interface: interface present` beside the DHCP
server word — ordinary on a device interface. On a VPN
or other virtual link the word should follow to
`no interface`, still silent in-world. Confirm Horizon
OS reports it at all — unknown forever is the
platform's answer.

## Landing

Landed remote db1dca26d382517f79d1a19e258969251ddcf9b6
(tree 0500383d verified local=remote).

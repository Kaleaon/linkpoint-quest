# M6 step 975 — network DHCP server state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 968–974 read `LinkProperties` field by field (MTU,
DNS, private DNS, HTTP proxy, default route, link
addresses, NAT64 prefix). Whether the link names a DHCP
server was still unread: nothing read `dhcpServerAddress`
(surveyed case-insensitively by grep across app, tools
and docs — property-style reads hide from getX patterns).
It matters beside the NAT64 word — a named DHCP server
says the IPv4 addressing was assigned dynamically, while
its absence beside a working IPv4 address points at
static addressing, so it explains how the link got its
address when a login behaves oddly.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkDhcpServerState.kt`). The activity
reads ConnectivityManager once at create (after the
NAT64 read, before the first render) and re-reads on
resume beside it: `activeNetwork`, then
`getLinkProperties`, then `dhcpServerAddress != null`.
Only presence is kept — the server address itself is
deliberately never read, stored, shown or logged. No
active network or no link properties classify unknown.
No receiver. Reading rides the `ACCESS_NETWORK_STATE`
permission step 923 already declared, so the manifest is
untouched. The method is confirmed via javap in
android-34 (`Inet4Address getDhcpServerAddress()`,
nullable). A refused read leaves the last state (or
unknown) standing.

The pure model classifies presence alone: true is
PRESENT, false ABSENT, and null UNKNOWN — never read
as absent, never alarmed on.

Unlike NAT64 or private DNS, neither state earns an
in-world note: present is the ordinary home-Wi-Fi
default and absent is ordinary static addressing (or an
IPv6-only link) — neither is distinctive, neither is a
fault, so predicate IsNoted is never true and the loop
line is always empty. The flat status always names the
state beside network nat64:
`Network dhcp server: dhcp server present`,
`no dhcp server`, or `unknown`.

Nothing is gated: no login refused, no addressing
changed. Reporting only. Shell-owned, no SEAM
divergence, no wire change.

## Verification

Harness section 1029, 12 checks (10893 total): the doc,
classification present / absent, unread reading unknown
and not absent, noted never (both states ordinary), the
flat word, the loop line always empty, the initial read
at create after the NAT64 read and before the first
render, the resume re-read with no receiver, both status
lines, the pure model / presence-only read (the address
itself never read), absent never reading as a fault, and
each state on its own flat word. The step-923 adjacency
pin moved with the new read (steps 925-975) and section
1029 is chained at the end of section 1028. Targeted
compile of the pure model + section 1029 ran 12/12 PASS;
the activity read shape was compile-checked against
android.jar. Whole verify.sh remains owed from step 931
(box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network dhcp server: dhcp server present` beside the
NAT64 word — ordinary on home Wi-Fi. On a statically
addressed or IPv6-only network the word should follow
to `no dhcp server`, still silent in-world. Confirm
Horizon OS reports it at all — unknown forever is the
platform's answer.

## Landing

Landed remote c986d2a4f5ee000f9b4a3509ca2553da7d011e21
(tree f6824233 verified local=remote).

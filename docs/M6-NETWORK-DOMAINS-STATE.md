# M6 step 977 — network domains state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 968–976 read `LinkProperties` field by field (MTU,
DNS, private DNS, HTTP proxy, default route, link
addresses, NAT64 prefix, DHCP server, interface name).
Whether the link carries DNS search domains was still
unread: nothing read `domains` (surveyed
case-insensitively by grep across app, tools and docs —
property-style reads hide from getX patterns). It
matters beside the interface name word — search domains
say the network handed out DHCP-provided suffixes for
short-name resolution, while their absence is the
ordinary case on most home links, so it explains how
name resolution on the link a login is riding is set
up when it behaves oddly.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkDomainsState.kt`). The
activity reads ConnectivityManager once at create
(after the interface name read, before the first render)
and re-reads on resume beside it: `activeNetwork`, then
`getLinkProperties`, then `domains != null`.
Only presence is kept — the domains string itself is
deliberately never read, stored, shown or logged.
Presence is non-null alone, as in the prior steps: a
blank string, if the platform ever reported one, still
counts present, since second-guessing the string would
mean reading it. No active network or no link
properties classify unknown. No receiver. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared, so the manifest is untouched. The
method is confirmed via javap in android-34
(`String getDomains()`, nullable). A refused read
leaves the last state (or unknown) standing.

The pure model classifies presence alone: true is
PRESENT, false ABSENT, and null UNKNOWN — never read
as absent, never alarmed on.

Neither state earns an in-world note: present is
ordinary DHCP-provided search domains and absent is
ordinary none — neither is distinctive,
neither is a fault, so predicate IsNoted is never true
and the loop line is always empty. The flat status
always names the state beside network interface:
`Network domains: domains present`, `no domains`,
or `unknown`.

Nothing is gated: no login refused, no domains
changed. Reporting only. Shell-owned, no SEAM
divergence, no wire change.

## Verification

Harness section 1031, 12 checks (10917 total): the doc,
classification present / absent, unread reading unknown
and not absent, noted never (both states ordinary), the
flat word, the loop line always empty, the initial read
at create after the interface name read and before the
first render, the resume re-read with no receiver, both
status lines, the pure model / presence-only read (the
domains string itself never read), absent never reading
as a fault, and each state on its own flat word. The
step-923 adjacency pin moved with the new read (steps
925-977) and section 1031 is chained at the end of
section 1030.
Targeted compile of the pure model + section 1031 ran
12/12 PASS; the activity read shape was compile-checked
against android.jar. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network domains: no domains` beside the interface
word — ordinary on a home link with no search suffixes.
On a network that hands out DHCP search domains the
word should follow to `domains present`, still silent
in-world. Confirm Horizon OS reports it at all —
unknown forever is the platform's answer.

## Landing

Landed remote 0bd91fe710150907365a3f315bf89bba8e08ed76
(tree 03e87a01 verified local=remote).

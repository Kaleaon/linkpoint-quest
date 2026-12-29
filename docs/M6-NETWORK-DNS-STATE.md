# M6 step 969 — network DNS state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 968 claimed the link MTU off `LinkProperties`. Its DNS
server list was still unread: nothing called `getDnsServers`
(surveyed by grep across app, tools and docs; no hits). A
network with no DNS servers can carry traffic yet never
resolve the grid's hostnames, so login fails for a reason
signal, bandwidth estimates and MTU all miss; an empty list
names it directly. Distinct from captive portal (947, a
sign-in wall) and network internet (953, a capability).

## Decision

Surface, never gate (pure half in
`quest/network/NetworkDnsState.kt`). The activity reads
ConnectivityManager once at create (after the network-MTU
read, before the first render) and re-reads on resume
beside it: `activeNetwork`, then `getLinkProperties`, then
`dnsServers?.size`. Only the count is read — no address is
kept, shown or logged. No active network or no link
properties classify unknown. No receiver. Reading rides
the `ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method is
confirmed via javap in android-34. A refused read leaves
the last state (or unknown) standing.

The pure model classifies by count alone: zero is NO_DNS,
one or more HAS_DNS, and null or a negative count UNKNOWN —
never read as no-DNS, never alarmed on.

The count is never shown as a number. Ordinary DNS is
silent in-world. An empty list warns (`— NETWORK NO DNS`,
after the network-MTU word), predicate IsWarning. The flat
status always names the state beside network mtu:
`Network dns: no dns`, `dns ok`, or `unknown`.

Nothing is gated: no login refused, no DNS settings
changed, no resolver substituted. Reporting only.
Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1023, 12 checks (10821 total): the doc,
classification at zero / one / many, unread / negative
counts reading unknown and not no-DNS, warning only while
empty, the flat word, the loop line, the initial read at
create after the network-MTU read and before the first
render, the resume re-read with no receiver, both status
lines, the pure model / count-only read, ordinary never
reading as a fault, and each state on its own word. The
step-923 adjacency pin moved with the new read (steps
925-969) and section 1023 is chained at the end of section
1022. Targeted compile of the pure model + section 1023
ran 12/12 PASS; the activity read shape was
compile-checked against android.jar. Whole verify.sh
remains owed from step 931 (box memory pressure) — do not
claim it.

## First Quest run

At the login form the flat status reads
`Network dns: dns ok` beside the network-MTU word —
expected on ordinary Wi-Fi. On a network handing out no
DNS servers the word should follow (`no dns`, with the
in-world NETWORK NO DNS warning). Confirm Horizon OS
populates the list at all — unknown forever is the
platform's answer.

## Landing

Landed remote b0993ffb843e4b60074d7f55f09c8a795f68fd52
(tree d08a35a1 verified local=remote).

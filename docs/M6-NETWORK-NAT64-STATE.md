# M6 step 974 — network NAT64 state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 968–973 read `LinkProperties` field by field (MTU,
DNS, private DNS, HTTP proxy, default route, link
addresses). Whether the link advertises a NAT64 prefix
was still unread: nothing called `getNat64Prefix`
(surveyed by grep across app, tools and docs; the only
NAT64 mentions were this VM's egress translation in the
Gradle notes). It matters beside the link-address word
— on an IPv6-only network the NAT64 prefix is how
IPv4-only grid endpoints stay reachable at all, so its
presence explains a working login on a link with no
IPv4 address.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkNat64State.kt`). The activity
reads ConnectivityManager once at create (after the
link-address read, before the first render) and
re-reads on resume beside it: `activeNetwork`, then
`getLinkProperties`, then `nat64Prefix != null`. Only
presence is kept — the prefix itself is deliberately
never read, shown or logged. No active network or no
link properties classify unknown. No receiver. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared, so the manifest is untouched. The
method is confirmed via javap in android-34. A refused
read leaves the last state (or unknown) standing.

The pure model classifies presence alone: true is
PRESENT, false ABSENT, and null UNKNOWN — never read
as absent, never alarmed on.

Present earns a positive in-world note
(`— NETWORK NAT64`, after the link-address word),
predicate IsNoted, mirroring the private-DNS step.
Absent is ordinary on IPv4 networks and silent —
absence is not a fault. The flat status always names
the state beside network link address:
`Network nat64: nat64 prefix present`,
`no nat64 prefix`, or `unknown`.

Nothing is gated: no login refused, no addressing
changed. Reporting only. Shell-owned, no SEAM
divergence, no wire change.

## Verification

Harness section 1028, 12 checks (10881 total): the doc,
classification present / absent, unread reading unknown
and not absent, noted only while present, the flat
word, the loop line, the initial read at create after
the link-address read and before the first render, the
resume re-read with no receiver, both status lines,
the pure model / presence-only read (the prefix itself
never read), absent never reading as a fault, and each
state on its own word. The step-923 adjacency pin moved
with the new read (steps 925-974) and section 1028 is
chained at the end of section 1027. Targeted compile of
the pure model + section 1028 ran 12/12 PASS; the
activity read shape was compile-checked against
android.jar. Whole verify.sh remains owed from step 931
(box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network nat64: no nat64 prefix` beside the
link-address word — ordinary on home Wi-Fi. On an
IPv6-only network with NAT64, the word should follow
to present with the in-world NETWORK NAT64 note.
Confirm Horizon OS reports it at all — unknown forever
is the platform's answer.

## Landing

Landed remote 9db22883058af8a3837073b9ddea2d4960f30627
(tree 52ad5b0a verified local=remote).

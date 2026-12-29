# M6 step 970 — network private-DNS state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 969 claimed the DNS server count off `LinkProperties`.
Whether private DNS (DNS-over-TLS) is actually active on the
link was still unread: nothing called `isPrivateDnsActive`
(surveyed by grep across app, tools and docs; no hits). It
matters beside step 969 — a strict private-DNS hostname that
fails validation can leave resolution broken while the
server list looks fine, and an active encrypted resolver is
worth naming when login name lookups misbehave.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkPrivateDnsState.kt`). The activity
reads ConnectivityManager once at create (after the
network-DNS read, before the first render) and re-reads on
resume beside it: `activeNetwork`, then
`getLinkProperties`, then `isPrivateDnsActive`. Only the
boolean is read — `getPrivateDnsServerName` is deliberately
never called, so no resolver hostname is kept, shown or
logged. No active network or no link properties classify
unknown. No receiver. Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method is
confirmed via javap in android-34. A refused read leaves
the last state (or unknown) standing.

The pure model classifies the boolean alone: true is
ACTIVE, false NOT_ACTIVE, and null UNKNOWN — never read as
inactive, never alarmed on.

Active is a positive note in-world (`— NETWORK PRIVATE
DNS`, after the network-DNS word), predicate IsNoted.
Inactive is ordinary and silent: off, opportunistic
fallback, and strict failure are indistinguishable from
this one boolean, so inactive never warns and never claims
a fault. The flat status always names the state beside
network dns: `Network private dns: private dns active`,
`private dns off`, or `unknown`.

Nothing is gated: no login refused, no DNS settings
changed, no resolver substituted. Reporting only.
Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1024, 12 checks (10833 total): the doc,
classification true / false, unread reading unknown and
not inactive, noted only while active, the flat word, the
loop line, the initial read at create after the network-DNS
read and before the first render, the resume re-read with
no receiver, both status lines, the pure model /
boolean-only read (server name never read), inactive never
reading as a fault, and each state on its own word. The
step-923 adjacency pin moved with the new read (steps
925-970) and section 1024 is chained at the end of section
1023. Targeted compile of the pure model + section 1024
ran 12/12 PASS; the activity read shape was
compile-checked against android.jar. Whole verify.sh
remains owed from step 931 (box memory pressure) — do not
claim it.

## First Quest run

At the login form the flat status reads
`Network private dns: private dns off` (or `active`)
beside the network-DNS word — either is ordinary on
Wi-Fi. With private DNS set to a strict hostname in
system settings and validation succeeding, the word
should follow to active with the in-world NETWORK
PRIVATE DNS note. Confirm Horizon OS reports it at
all — unknown forever is the platform's answer.

## Landing

Landed remote c4d13da8fe4deef812f16f9edd40a7a402242e34
(tree 7a9a3da5 verified local=remote).

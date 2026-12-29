# M6 step 973 — network link-address state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 972 claimed the default route off `LinkProperties`.
Whether the link carries any address at all was still
unread: nothing called `getLinkAddresses` (surveyed by
grep across app, tools and docs; no hits). It matters
beside steps 969–972 — a link with DNS, a default route
and an internet capability but no assigned address
cannot send login or caps traffic at all, so every
other word can look fine while nothing connects.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkLinkAddressState.kt`). The
activity reads ConnectivityManager once at create
(after the default-route read, before the first render)
and re-reads on resume beside it: `activeNetwork`, then
`getLinkProperties`, then `linkAddresses.size`. Only
the count is kept — no address itself is deliberately
ever read, shown or logged. No active network or no
link properties classify unknown. No receiver. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared, so the manifest is untouched. The
method is confirmed via javap in android-34. A refused
read leaves the last state (or unknown) standing.

The pure model classifies the count alone: positive
is HAS_ADDRESS, zero NO_ADDRESS, and null or negative
UNKNOWN — never read as missing, never alarmed on.

No address warns in-world (`— NETWORK NO ADDRESS`,
after the default-route word), predicate IsWarning.
Having one is ordinary and silent. The flat status
always names the state beside network default route:
`Network link address: address assigned`,
`no address assigned`, or `unknown`.

Nothing is gated: no login refused, no addressing
changed. Reporting only. Shell-owned, no SEAM
divergence, no wire change.

## Verification

Harness section 1027, 12 checks (10869 total): the doc,
classification positive / zero, unread and negative
reading unknown and not missing, warning only while
missing, the flat word, the loop line, the initial
read at create after the default-route read and before
the first render, the resume re-read with no receiver,
both status lines, the pure model / count-only read
(addresses themselves never read), assigned never
reading as a fault, and each state on its own word.
The step-923 adjacency pin moved with the new read
(steps 925-973) and section 1027 is chained at the end
of section 1026. Targeted compile of the pure model +
section 1027 ran 12/12 PASS; the activity read shape
was compile-checked against android.jar. Whole
verify.sh remains owed from step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network link address: address assigned` beside the
default-route word — ordinary on home Wi-Fi. On a link
with no address assigned (provisioning still running),
the word should follow to no address assigned with the
in-world NETWORK NO ADDRESS warning. Confirm Horizon
OS reports it at all — unknown forever is the
platform's answer.

## Landing

Landed remote c6a527eca41ebf435d9d0c95340a5b0070f30f98
(tree 1ebbf05a6777356f5159b1f5ce4ba6d25ce478ed verified
local=remote).

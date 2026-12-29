# M6 step 981 — network all-networks state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 980 read whether this process is bound to a
network. Surveying on from there, whether the device
has any network at all was still unread: nothing read
`allNetworks` (surveyed case-insensitively by grep
across app, tools and docs — property-style reads hide
from getX patterns). It matters beside the bound word:
zero networks means no login or caps traffic can leave
the headset at all, whatever the active/bound words say.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkAllNetworksState.kt`). The
activity reads ConnectivityManager once at create
(after the bound-network read, before the first
render) and re-reads on resume beside it:
`allNetworks.size`. Only the count is kept — never
any Network object or handle; the array is reduced
to its size at the read site and never kept.
`getAllNetworks` arrived in API 21 and was deprecated
in API 31 in favour of callbacks (confirmed in
android-34's `api-versions.xml`, `since="21"
deprecated="31"`); it is still present in android-34
and still answers a one-shot count, which is all this
read needs — no callback or receiver is registered,
and if a future platform removes it the refused read
classifies unknown. No connectivity service or a
refused read also classifies unknown. Reading rides
the `ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method is
confirmed via javap in android-34 (`Network[]
getAllNetworks()`). A refused read leaves the last
state (or unknown) standing.

The pure model classifies the count alone: positive
is HAS_NETWORK, zero NO_NETWORK, and null or negative
UNKNOWN — never read as none, never alarmed on.

Only no network at all earns an in-world note, as a
warning (` — NETWORK NONE`): a headset with zero
networks cannot reach the grid. Having a network is
ordinary and silent, and unknown must not guess. The
flat status always names the state beside network
bound: `Network all: has network`, `no network`, or
`unknown`.

Nothing is gated: no login refused, no network
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1035, 12 checks (10965 total): the
doc, classification has / none, unread and negative
reading unknown and not none, warning only on none,
the flat word, the loop line, the initial read at
create after the bound-network read and before the
first render, the resume re-read with no receiver,
both status lines, the pure model / platform read,
none warning while has-network stays silent, and
each state on its own flat word. The step-923
adjacency pin moved with the new read (steps 925-981)
and section 1035 is chained at the end of section
1034. Targeted compile of the pure model + section
1035 ran 12/12 PASS; the activity read shape was
compile-checked against android.jar. Whole verify.sh
remains owed from step 931 (box memory pressure) — do
not claim it.

## First Quest run

At the login form the flat status reads
`Network all: has network` beside the bound word on
a connected headset, silent in-world. With Wi-Fi off
and no other link the word should follow to
`no network` and the in-world line should warn
`NETWORK NONE`. Confirm Horizon OS reports it at
all — unknown forever is the platform's answer.

## Landing

Landed remote 249a3ba7b1e9769bba326f50c1164b45e152febd
(tree 519dfc4e verified local=remote).

# M6 step 985 — network preference state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 983 read the active network's multipath
preference and step 984 corrected the data-saver
constants, naming `getNetworkPreference` as a
survey candidate. Surveying it: nothing read it
(surveyed case-insensitively by grep across app,
tools and docs — named only in step 984's doc).
It matters beside the multipath word: the
preference names the network type the platform
prefers, which explains routing a single-network
reading would not show.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkPreferenceState.kt`). The
activity reads ConnectivityManager once at create
(after the multipath read, before the first
render) and re-reads on resume beside it:
`cm.networkPreference`. The getter is deprecated
since API 21 (confirmed in android-34's
`api-versions.xml`, `deprecated="21"`) but still
present and answers a one-shot read, like step
981's allNetworks; the read site suppresses the
deprecation and no callback or receiver is
registered. No connectivity service or a refused
read classifies unknown. Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method
and its constants are confirmed via javap in
android-34 (`int getNetworkPreference()`;
DEFAULT_NETWORK_PREFERENCE 1, TYPE_MOBILE 0,
TYPE_WIFI 1, TYPE_MOBILE_MMS 2, TYPE_MOBILE_SUPL 3,
TYPE_MOBILE_DUN 4, TYPE_MOBILE_HIPRI 5,
TYPE_WIMAX 6, TYPE_BLUETOOTH 7, TYPE_DUMMY 8,
TYPE_ETHERNET 9, TYPE_VPN 17). A refused read
leaves the last state (or unknown) standing.

The pure model classifies the type whole: each
known type keeps its own state, and any value
outside the known table — or a negative value —
is UNKNOWN, never guessed at.

No state earns an in-world note: every preference
is an ordinary platform policy, and unknown must
not guess. The flat status always names the state
beside network multipath: `Network preference:
wifi` (the default), another type word, or
`unknown`.

Nothing is gated: no login refused, no network
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1039, 12 checks (11013 total): the
doc, classification of the common types and the
full type table, unread and unknown-type reading
unknown, no state noted, the flat word, the loop
line, the initial read at create after the
multipath read and before the first render, the
resume re-read with no receiver, both status
lines, the pure model / platform read, all
states silent in-world, and each state on its own
flat word. The step-923 adjacency pin moved with
the new read (steps 925-985) and section 1039 is
chained at the end of section 1038. Targeted
compile of the pure model + section 1039 ran
12/12 PASS; the activity read shape was
compile-checked against android.jar. Whole
verify.sh remains owed from step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network preference: wifi` (or the platform's
preference) beside the multipath word, silent
in-world. On a headset preferring another type
the word should follow to that type, still
silent. Confirm Horizon OS reports it at all —
unknown forever is the platform's answer.

## Landing

Landed remote aa52edb5992c48a3b88d17e2e98f1e0cbf9f7ec0
(tree 08ca39fd verified local=remote).

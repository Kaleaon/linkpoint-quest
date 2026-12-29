# M6 step 1000 — captioning enabled state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 999 closed the `AccessibilityManager` surface
with `isRequestFromAccessibilityTool` (the remaining
getters are the service-list getters, unread by
design) and named `CaptioningManager` as a next
candidate. It is unclaimed (surveyed
case-insensitively by grep across app, tools and
docs — no hits). Verified with javap against
android-34 and in `api-versions.xml`:
`CaptioningManager` since API 19 and
`isEnabled()Z` since API 19, below minSdk 29, so
the read needs no guard. It is its own word:
whether captioning is enabled for the wearer,
which a viewer shell should be able to name
honestly beside the tool request word.

## Decision

Surface, never gate (pure half in
`quest/accessibility/CaptioningEnabledState.kt`).
The activity reads once at create (after the tool
request read, before the first render) and
re-reads on resume beside it: `isEnabled()` on
the captioning service
(`Context.CAPTIONING_SERVICE`). No listener or
receiver is registered. True classifies ENABLED,
false DISABLED; a refused read or missing service
classifies UNKNOWN — never disabled. Reading
needs no permission, so the manifest is
untouched. The caption style, locale and font
scale are never read.

No state earns an in-world note: either answer is
an ordinary platform answer. Flat word only, like
the tool request word. The flat status always
names the state beside the tool request:
`Captioning: enabled`, `disabled`, or `unknown`.

Nothing is gated: no login refused, no captioning
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1054, 12 checks (11193 total): the
doc, classification enabled / disabled, unread
reading unknown, no state noted, the flat word,
the loop line always empty, the initial read at
create after the tool request read and before the
first render, the resume re-read with no listener,
both status lines, the pure model / platform read,
the noted set, and each state on its own flat
word. The step-923 adjacency pin moved with the
new read (steps 925-1000) and section 1054 is
chained at the end of section 1053.
Targeted compile of the pure model + section 1054
ran 12/12 PASS; the activity read shape was
compile-checked against android.jar. Whole verify.sh
remains owed from step 931 (box memory pressure) —
do not claim it.

## First Quest run

At the login form the flat status reads
`Captioning: disabled` (or the platform's answer)
beside the tool request word, silent in-world
either way. Confirm Horizon OS reports it at all
— unknown forever is the platform's answer.

## Landing

Local 54eb80d4 landed remote
720088dcf42cd3d1286e7dad95cdeed971b0c759,
tree 68a348d6 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.

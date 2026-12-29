# M6 step 996 — accessibility audio description requested state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 995 continued the `AccessibilityManager` surface
with `getRecommendedTimeoutMillis` and named the
remaining getters, `isAudioDescriptionRequested`
among them, as a next candidate. Whether audio
description is requested is unclaimed (surveyed
case-insensitively by grep across app, tools and
docs — no hits). It is its own word: whether the
user has requested audio description, which a
viewer shell should be able to name honestly beside
the recommended timeout word.

## Decision

Surface, never gate (pure half in
`quest/accessibility/AccessibilityAudioDescriptionRequestedState.kt`).
The activity reads once at create (after the
recommended timeout read, before the first render)
and re-reads on resume beside it:
`isAudioDescriptionRequested()` on the accessibility
service. The method dates to API 33 (confirmed in
android-34's `api-versions.xml`), above minSdk 29,
so the read is guarded with
`Build.VERSION.SDK_INT >= 33`; below that it reads
null. No listener or receiver is registered. A true
answer classifies REQUESTED; false, NOT_REQUESTED;
a refused read, missing service, or a platform
below API 33 classifies UNKNOWN — never not
requested. Reading needs no permission, so the
manifest is untouched, and which accessibility
services run is never read. The method is confirmed
via javap in android-34
(`boolean isAudioDescriptionRequested()`). A refused
read leaves the last state (or unknown) standing.

The pure model classifies the answer whole: true
is REQUESTED, false is NOT_REQUESTED, null is
UNKNOWN.

No state earns an in-world note: requested and not
requested are both ordinary platform answers.
Flat word only, like the recommended timeout word.
The flat status always names the state beside the
recommended timeout: `Audio description: requested`,
`not requested`, or `unknown`.

Nothing is gated: no login refused, no
accessibility behaviour changed. Reporting only.
Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1050, 12 checks (11145 total): the
doc, classification of requested / not requested,
unread reading unknown (never not requested), no
state noted, the flat word, the loop line always
empty, the initial read at create after the
recommended timeout read and before the first
render, the resume re-read with no listener, both
status lines, the pure model / platform read with
its API 33 guard, the noted set, and each state on
its own flat word. The step-923 adjacency pin moved
with the new read (steps 925-996) and section 1050
is chained at the end of section 1049. Targeted
compile of the pure model + section 1050 ran 12/12
PASS; the activity read shape was compile-checked
against android.jar. Whole verify.sh remains owed
from step 931 (box memory pressure) — do not claim
it.

## First Quest run

At the login form the flat status reads
`Audio description: not requested` (or the
platform's answer) beside the recommended timeout
word, silent in-world either way. Confirm Horizon
OS reports it at all — unknown forever is the
platform's answer.

## Landing

Landed remote 789afd73ad903d996b0dd8bd3d8be75d7af840d6
(tree 89364749 verified local=remote).

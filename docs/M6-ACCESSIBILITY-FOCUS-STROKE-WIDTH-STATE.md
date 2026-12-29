# M6 step 997 — accessibility focus stroke width state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 996 continued the `AccessibilityManager` surface
with `isAudioDescriptionRequested` and named the
remaining getters, `getAccessibilityFocusStrokeWidth`
among them, as a next candidate. The focus stroke
width is unclaimed (surveyed case-insensitively by
grep across app, tools and docs — no hits). It is
its own word: the width of the stroke the platform
draws around the accessibility focus, which a viewer
shell should be able to name honestly beside the
audio description word. This run also finished the
step 995 + 996 landing the GitHub rate limit had
held: main patched to 00f0c6b6 (995), then 789afd73
(996), then the docs follow-up 649ebf4e.

## Decision

Surface, never gate (pure half in
`quest/accessibility/AccessibilityFocusStrokeWidthState.kt`).
The activity reads once at create (after the audio
description read, before the first render) and
re-reads on resume beside it:
`getAccessibilityFocusStrokeWidth()` on the
accessibility service. The method dates to API 31
(confirmed in android-34's `api-versions.xml`),
above minSdk 29, so the read is guarded with
`Build.VERSION.SDK_INT >= 31`; below that it reads
null. No listener or receiver is registered. A
positive width classifies REPORTED, the figure
itself never shown; a refused read, missing
service, a platform below API 31, or a
non-positive width classifies UNKNOWN — never a
width of zero. Reading needs no permission, so the
manifest is untouched, and which accessibility
services run is never read. The method is confirmed
in android-34's `api-versions.xml`
(`getAccessibilityFocusStrokeWidth()I` since 31).
A refused read leaves the last state (or unknown)
standing.

The pure model classifies the answer whole: a
positive width is REPORTED, anything else UNKNOWN.

No state earns an in-world note: a reported width
is an ordinary platform answer. Flat word only,
like the audio description word. The flat status
always names the state beside the audio
description: `Focus stroke: reported` or `unknown`.

Nothing is gated: no login refused, no
accessibility behaviour changed. Reporting only.
Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1051, 12 checks (11157 total): the
doc, classification of a positive width, zero /
negative / unread reading unknown (never zero), no
state noted, the flat word, the loop line always
empty, the initial read at create after the audio
description read and before the first render, the
resume re-read with no listener, both status lines,
the pure model / platform read with its API 31
guard, the noted set, and each state on its own
flat word. The step-923 adjacency pin moved with
the new read (steps 925-997) and section 1051 is
chained at the end of section 1050. Targeted
compile of the pure model + section 1051 ran 12/12
PASS; the activity read shape was compile-checked
against android.jar. Whole verify.sh remains owed
from step 931 (box memory pressure) — do not claim
it.

## First Quest run

At the login form the flat status reads
`Focus stroke: reported` (or the platform's
answer) beside the audio description word, silent
in-world either way. Confirm Horizon OS reports it
at all — unknown forever is the platform's answer.

## Landing

Landed remote 9765a77b3e69196769719a3a6ae182a2a544b36a
(tree 7cac1fd3 verified local=remote).

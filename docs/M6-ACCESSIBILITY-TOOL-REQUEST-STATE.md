# M6 step 999 — accessibility tool request state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 998 continued the `AccessibilityManager` surface
with `getAccessibilityFocusColor` and named
`isRequestFromAccessibilityTool` as a next candidate.
It is unclaimed (surveyed case-insensitively by grep
across app, tools and docs — no hits). Verified with
javap against android-34 and in `api-versions.xml`:
`isRequestFromAccessibilityTool()Z` since API 34,
above minSdk 29, so the read needs a guard. It is its
own word: whether the current request originates from
an accessibility tool, which a viewer shell should be
able to name honestly beside the focus color word.
The remaining AccessibilityManager getters are the
service-list getters, which stay unread by design —
which services run is never read.

## Decision

Surface, never gate (pure half in
`quest/accessibility/AccessibilityToolRequestState.kt`).
The activity reads once at create (after the focus
color read, before the first render) and re-reads
on resume beside it:
`isRequestFromAccessibilityTool()` on the
accessibility service, guarded with
`Build.VERSION.SDK_INT >= 34`; below that it reads
null. No listener or receiver is registered. True
classifies FROM_TOOL, false NOT_FROM_TOOL; a refused
read, missing service, or a platform below API 34
classifies UNKNOWN — never not-from-tool. Reading
needs no permission, so the manifest is untouched.

No state earns an in-world note: either answer is an
ordinary platform answer. Flat word only, like the
focus color word. The flat status always names the
state beside the focus color:
`Accessibility tool request: from tool`,
`not from tool`, or `unknown`.

Nothing is gated: no login refused, no
accessibility behaviour changed. Reporting only.
Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1053, 12 checks (11181 total): the
doc, classification from-tool / not-from-tool,
unread reading unknown, no state noted, the flat
word, the loop line always empty, the initial read
at create after the focus color read and before the
first render, the resume re-read with no listener,
both status lines, the pure model / platform read
with its API 34 guard, the noted set, and each state
on its own flat word. The step-923 adjacency pin
moved with the new read (steps 925-999) and section
1053 is chained at the end of section 1052.
Targeted compile of the pure model + section 1053
ran 12/12 PASS; the activity read shape was
compile-checked against android.jar. Whole verify.sh
remains owed from step 931 (box memory pressure) —
do not claim it.

## First Quest run

At the login form the flat status reads
`Accessibility tool request: not from tool` (or the
platform's answer) beside the focus color word,
silent in-world either way. Confirm Horizon OS
reports it at all — unknown forever is the
platform's answer.

## Landing

Local a30ce05d landed remote
daa086645276c326629476b2ca37ef15f9823b6c,
tree b484099b verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.

# M6 step 993 — accessibility touch exploration state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 992 opened the `AccessibilityManager` surface
with `isEnabled` and named the remaining getters,
`isTouchExplorationEnabled` first, as the next
candidate. Touch exploration is unclaimed (surveyed
case-insensitively by grep across app, tools and
docs — no hits). It is its own word: whether the
platform reports touch exploration enabled for the
wearer — exploring by touch with spoken feedback —
which a viewer shell should be able to name honestly
beside the accessibility enabled word.

## Decision

Surface, never gate (pure half in
`quest/accessibility/AccessibilityTouchExplorationState.kt`).
The activity reads once at create (after the
accessibility enabled read, before the first render)
and re-reads on resume beside it:
`(getSystemService(Context.ACCESSIBILITY_SERVICE)
as? AccessibilityManager)?.isTouchExplorationEnabled`.
`isTouchExplorationEnabled` dates to API 14
(confirmed in android-34's `api-versions.xml`),
below minSdk 29, so no guard, and no listener or
receiver is registered. A false from the platform
classifies DISABLED; a refused read or a missing
service classifies UNKNOWN — never disabled.
Reading needs no permission, so the manifest is
untouched, and which accessibility services run
is never read. The method is confirmed via javap
in android-34 (`boolean isTouchExplorationEnabled()`).
A refused read leaves the last state (or unknown)
standing.

The pure model classifies the answer whole: true
is ENABLED, false is DISABLED, null is UNKNOWN.

No state earns an in-world note: enabled and
disabled are both ordinary wearer choices. Flat
word only, like the accessibility enabled word. The
flat status always names the state beside
accessibility enabled: `Touch exploration: enabled`,
`disabled`, or `unknown`.

Nothing is gated: no login refused, no
accessibility behaviour changed. Reporting only.
Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1047, 12 checks (11109 total): the
doc, classification of enabled / disabled, unread
reading unknown (never disabled), no state noted,
the flat word, the loop line always empty, the
initial read at create after the accessibility
enabled read and before the first render, the
resume re-read with no listener, both status
lines, the pure model / platform read, the noted
set, and each state on its own flat word. The
step-923 adjacency pin moved with the new read
(steps 925-993) and section 1047 is chained at the
end of section 1046. Targeted compile of the pure
model + section 1047 ran 12/12 PASS; the activity
read shape was compile-checked against
android.jar. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Touch exploration: disabled` (or the platform's
answer) beside the accessibility enabled word,
silent in-world either way. Confirm Horizon OS
reports it at all — unknown forever is the
platform's answer.

## Landing

Landed remote 761deb260d56716ab07403c43a314ed6fdc1ad26
(tree 8323d718 verified local=remote).
